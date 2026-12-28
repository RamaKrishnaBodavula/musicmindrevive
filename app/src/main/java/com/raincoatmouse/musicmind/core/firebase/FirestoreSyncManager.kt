package com.raincoatmouse.musicmind.core.firebase

import android.content.Context
import com.google.firebase.FirebaseApp
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.QuerySnapshot
import com.google.firebase.firestore.WriteBatch
import com.raincoatmouse.musicmind.core.database.UserListDao
import com.raincoatmouse.musicmind.core.database.UserListEntity
import com.raincoatmouse.musicmind.core.database.UserListItemEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

data class SyncState(
    val isSyncing: Boolean = false,
    val lastSyncedAt: Long? = null,
    val statusMessage: String? = null,
    val errorMessage: String? = null,
)

/**
 * Spark-safe, offline-first Cloud Firestore sync for user lists.
 * Room stays the single source of truth; sync merges remote & local lists by unioning
 * album IDs so changes from either device are preserved without losing data.
 */
class FirestoreSyncManager(
    context: Context,
    private val userListDao: UserListDao,
) {
    private val isConfigured: Boolean =
        runCatching { FirebaseApp.getApps(context).isNotEmpty() }.getOrDefault(false)

    private val firestore: FirebaseFirestore? =
        if (isConfigured) runCatching { FirebaseFirestore.getInstance() }.getOrNull() else null

    private val _syncState = MutableStateFlow(SyncState())
    val syncState: StateFlow<SyncState> = _syncState.asStateFlow()

    suspend fun syncLists(userId: String) {
        val db = firestore ?: return
        if (userId.isBlank() || _syncState.value.isSyncing) return

        _syncState.update { it.copy(isSyncing = true, errorMessage = null, statusMessage = null) }

        val result =
            withContext(Dispatchers.IO) {
                runCatching {
                    val collection = db.collection("users").document(userId).collection("lists")
                    val snapshot = awaitSnapshot(collection.get())

                    val localLists = userListDao.getAllLists().toMutableList()
                    val localItemsByList = userListDao.getAllItems().groupBy { it.listId }

                    val remoteDocs =
                        snapshot.documents.mapNotNull { doc ->
                            val name = doc.getString("name")?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                            RemoteList(
                                docId = doc.id,
                                name = name,
                                description = doc.getString("description").orEmpty(),
                                isDefault = doc.getBoolean("isDefault") ?: (doc.id == DEFAULT_DOC_ID),
                                createdAt = doc.getLong("createdAt") ?: System.currentTimeMillis(),
                                updatedAt = doc.getLong("updatedAt") ?: System.currentTimeMillis(),
                                albumIds =
                                    (doc.get("albumIds") as? List<*>)
                                        ?.filterIsInstance<String>()
                                        ?.distinct()
                                        .orEmpty(),
                            )
                        }

                    val now = System.currentTimeMillis()
                    // 1. Merge remote lists into local Room DB (union albumIds)
                    for (remote in remoteDocs) {
                        val localMatch =
                            if (remote.isDefault) {
                                localLists.firstOrNull { it.isDefault }
                            } else {
                                localLists.firstOrNull { !it.isDefault && it.name.equals(remote.name, ignoreCase = true) }
                            }

                        val targetListId =
                            if (localMatch != null) {
                                localMatch.id
                            } else {
                                val inserted =
                                    userListDao.insertList(
                                        UserListEntity(
                                            name = remote.name,
                                            description = remote.description,
                                            isDefault = remote.isDefault,
                                            createdAt = remote.createdAt,
                                            updatedAt = remote.updatedAt,
                                        ),
                                    )
                                localLists.add(
                                    UserListEntity(
                                        id = inserted,
                                        name = remote.name,
                                        description = remote.description,
                                        isDefault = remote.isDefault,
                                        createdAt = remote.createdAt,
                                        updatedAt = remote.updatedAt,
                                    ),
                                )
                                inserted
                            }

                        val existingIds = localItemsByList[targetListId].orEmpty().map { it.albumId }.toSet()
                        var nextPos = existingIds.size
                        for (albumId in remote.albumIds) {
                            if (albumId !in existingIds) {
                                userListDao.upsertItem(
                                    UserListItemEntity(
                                        listId = targetListId,
                                        albumId = albumId,
                                        position = nextPos++,
                                        addedAt = now,
                                        personalNote = null,
                                    ),
                                )
                            }
                        }
                    }

                    // 2. Push merged local state back in one WriteBatch
                    val mergedLists = userListDao.getAllLists()
                    val mergedItemsByList = userListDao.getAllItems().groupBy { it.listId }
                    val batch: WriteBatch = db.batch()
                    for (list in mergedLists) {
                        val docId = docIdFor(list)
                        val albumIds = mergedItemsByList[list.id].orEmpty().map { it.albumId }.distinct()
                        val payload =
                            mapOf(
                                "name" to list.name,
                                "description" to list.description,
                                "isDefault" to list.isDefault,
                                "createdAt" to list.createdAt,
                                "updatedAt" to list.updatedAt,
                                "albumIds" to albumIds,
                            )
                        batch.set(collection.document(docId), payload)
                    }
                    awaitVoid(batch.commit())
                    mergedLists.size
                }
            }

        result
            .onSuccess { count ->
                _syncState.value =
                    SyncState(
                        isSyncing = false,
                        lastSyncedAt = System.currentTimeMillis(),
                        statusMessage = "Synced $count ${if (count == 1) "list" else "lists"}.",
                    )
            }
            .onFailure { error ->
                _syncState.update {
                    it.copy(
                        isSyncing = false,
                        errorMessage = error.localizedMessage ?: "Cloud sync failed.",
                    )
                }
            }
    }

    private fun docIdFor(list: UserListEntity): String {
        if (list.isDefault) return DEFAULT_DOC_ID
        val slug =
            list.name
                .trim()
                .lowercase()
                .replace(Regex("[^a-z0-9]+"), "_")
                .trim('_')
                .ifBlank { "list" }
                .take(40)
        return "${slug}_${list.createdAt}"
    }

    private suspend fun awaitSnapshot(task: com.google.android.gms.tasks.Task<QuerySnapshot>): QuerySnapshot =
        suspendCancellableCoroutine { cont ->
            task.addOnSuccessListener { cont.resume(it) }
                .addOnFailureListener { cont.resumeWithException(it) }
        }

    private suspend fun awaitVoid(task: com.google.android.gms.tasks.Task<Void>) {
        suspendCancellableCoroutine { cont ->
            task.addOnSuccessListener { cont.resume(Unit) }
                .addOnFailureListener { cont.resumeWithException(it) }
        }
    }

    private data class RemoteList(
        val docId: String,
        val name: String,
        val description: String,
        val isDefault: Boolean,
        val createdAt: Long,
        val updatedAt: Long,
        val albumIds: List<String>,
    )

    companion object {
        private const val DEFAULT_DOC_ID = "default_saved"
    }
}
