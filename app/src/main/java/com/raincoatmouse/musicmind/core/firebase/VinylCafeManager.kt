package com.raincoatmouse.musicmind.core.firebase

import android.content.Context
import com.google.firebase.FirebaseApp
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.DatabaseReference
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener
import com.raincoatmouse.musicmind.domain.model.LocalTrack
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlin.math.abs
import kotlin.random.Random

data class CafeMember(
    val uid: String = "",
    val displayName: String = "Guest",
    val matched: Boolean = false,
    val joinedAt: Long = 0L,
)

data class CafeMessage(
    val id: String = "",
    val text: String = "",
    val from: String = "Guest",
    val senderUid: String = "",
    val ts: Long = 0L,
)

data class CafeReaction(
    val id: String = "",
    val type: String = "♥",
    val from: String = "Guest",
    val ts: Long = 0L,
)

data class CafePlayback(
    val trackTitle: String = "",
    val trackArtist: String = "",
    val durationMs: Long = 0L,
    val isPlaying: Boolean = false,
    val positionMs: Long = 0L,
    val updatedAt: Long = 0L,
    val updatedBy: String = "",
)

data class CafeRoomState(
    val isConfigured: Boolean = false,
    val isInRoom: Boolean = false,
    val isBusy: Boolean = false,
    val roomCode: String? = null,
    val roomName: String = "",
    val members: List<CafeMember> = emptyList(),
    val playback: CafePlayback? = null,
    val latestReaction: CafeReaction? = null,
    val messages: List<CafeMessage> = emptyList(),
    val unreadCount: Int = 0,
    val errorMessage: String? = null,
) {
    val latestMessage: CafeMessage? get() = messages.lastOrNull()
}

/**
 * Pure helpers kept top-level for JVM unit testing.
 */
object VinylCafeHelpers {
    private const val CODE_ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
    const val ROOM_CODE_LENGTH = 6
    const val DURATION_MATCH_TOLERANCE_MS = 2_000L
    const val ROOM_TTL_MS = 24L * 60L * 60L * 1_000L
    val REACTIONS = listOf("❤️", "🎵", "✨", "☕")

    fun isRoomStale(
        lastActivityMs: Long,
        nowMs: Long,
        ttlMs: Long = ROOM_TTL_MS,
    ): Boolean = lastActivityMs <= 0L || (nowMs - lastActivityMs) >= ttlMs

    fun generateRoomCode(rng: Random = Random.Default): String =
        buildString(ROOM_CODE_LENGTH) {
            repeat(ROOM_CODE_LENGTH) {
                append(CODE_ALPHABET[rng.nextInt(CODE_ALPHABET.length)])
            }
        }

    fun normalizeRoomCode(raw: String): String = raw.trim().uppercase().filter { it.isLetterOrDigit() }.take(ROOM_CODE_LENGTH)

    fun tracksMatch(
        localTitle: String,
        localArtist: String,
        localDurationMs: Long,
        roomPlayback: CafePlayback?,
    ): Boolean {
        if (roomPlayback == null || roomPlayback.trackTitle.isBlank()) return false
        val titleOk = localTitle.trim().equals(roomPlayback.trackTitle.trim(), ignoreCase = true)
        val artistOk =
            roomPlayback.trackArtist.isBlank() ||
                localArtist.trim().equals(roomPlayback.trackArtist.trim(), ignoreCase = true)
        val durationOk =
            roomPlayback.durationMs <= 0L || localDurationMs <= 0L ||
                abs(localDurationMs - roomPlayback.durationMs) <= DURATION_MATCH_TOLERANCE_MS
        return titleOk && artistOk && durationOk
    }
}

/**
 * Spark-safe Firebase Realtime Database controller for Vinyl Cafe listening rooms.
 * Open turntable: anyone in the room can play/pause/seek, send subtle floating reactions,
 * and chat without interrupting the spinning record.
 */
class VinylCafeManager(
    context: Context,
) {
    private val isConfigured: Boolean =
        runCatching { FirebaseApp.getApps(context).isNotEmpty() }.getOrDefault(false)

    private val database: FirebaseDatabase? =
        if (isConfigured) runCatching { FirebaseDatabase.getInstance() }.getOrNull() else null

    private val _roomState = MutableStateFlow(CafeRoomState(isConfigured = isConfigured))
    val roomState: StateFlow<CafeRoomState> = _roomState.asStateFlow()

    private val _remotePlaybackEvents = MutableSharedFlow<CafePlayback>(extraBufferCapacity = 8)
    val remotePlaybackEvents: SharedFlow<CafePlayback> = _remotePlaybackEvents.asSharedFlow()

    private var activeRoomRef: DatabaseReference? = null
    private var activeListener: ValueEventListener? = null
    private var activeUid: String = ""
    private var activeDisplayName: String = "Guest"
    private var latestLocalTrack: LocalTrack? = null
    private var lastHandledPlaybackTs: Long = 0L
    private var lastSeenMessageCount: Int = 0
    private var isChatOpen: Boolean = false

    private fun isLocallyMatched(playback: CafePlayback?): Boolean {
        val local = latestLocalTrack ?: return false
        return VinylCafeHelpers.tracksMatch(local.title, local.artist, local.durationMs, playback)
    }

    fun setChatOpen(open: Boolean) {
        isChatOpen = open
        if (open) {
            lastSeenMessageCount = _roomState.value.messages.size
            _roomState.update { it.copy(unreadCount = 0) }
        }
    }

    fun clearError() {
        _roomState.update { it.copy(errorMessage = null) }
    }

    fun createRoom(
        roomName: String,
        uid: String,
        displayName: String,
        currentTrack: LocalTrack?,
        isPlaying: Boolean,
        positionMs: Long,
    ) {
        val db = database ?: return
        if (uid.isBlank()) {
            _roomState.update { it.copy(errorMessage = "Sign in (or continue as guest) in Settings first.") }
            return
        }
        leaveRoom()

        val code = VinylCafeHelpers.generateRoomCode()
        val label = roomName.trim().ifBlank { "Vinyl Cafe" }.take(32)
        val cleanName = displayName.trim().ifBlank { "Guest" }.take(24)
        activeUid = uid
        activeDisplayName = cleanName
        latestLocalTrack = currentTrack
        val now = System.currentTimeMillis()
        lastHandledPlaybackTs = now

        _roomState.update { it.copy(isBusy = true, errorMessage = null) }
        val roomRef = db.getReference("rooms").child(code)
        val initialPayload =
            mapOf(
                "meta" to
                    mapOf(
                        "code" to code,
                        "name" to label,
                        "hostUid" to uid,
                        "createdAt" to now,
                    ),
                "playback" to
                    mapOf(
                        "trackTitle" to currentTrack?.title.orEmpty(),
                        "trackArtist" to currentTrack?.artist.orEmpty(),
                        "durationMs" to (currentTrack?.durationMs ?: 0L),
                        "isPlaying" to isPlaying,
                        "positionMs" to positionMs,
                        "updatedAt" to now,
                        "updatedBy" to uid,
                    ),
                "members" to
                    mapOf(
                        uid to
                            mapOf(
                                "displayName" to cleanName,
                                "matched" to (currentTrack != null),
                                "joinedAt" to now,
                            ),
                    ),
            )

        roomRef.setValue(initialPayload)
            .addOnSuccessListener {
                roomRef.child("members").child(uid).onDisconnect().removeValue()
                attachRoomListener(roomRef, code, label)
                pruneStaleRooms(db = db, keepCode = code, nowMs = now)
            }
            .addOnFailureListener { error ->
                _roomState.update {
                    it.copy(
                        isBusy = false,
                        errorMessage = error.localizedMessage ?: "Couldn't create room.",
                    )
                }
            }
    }

    /**
     * Spark-safe background sweep: deletes rooms inactive for >= 24 hours.
     * Errors are silently ignored so room creation is never blocked.
     */
    private fun pruneStaleRooms(
        db: FirebaseDatabase,
        keepCode: String,
        nowMs: Long,
    ) {
        val roomsRef = db.getReference("rooms")
        roomsRef.get().addOnSuccessListener { snapshot ->
            for (room in snapshot.children) {
                val roomCode = room.key ?: continue
                if (roomCode == keepCode) continue
                val lastPlayback = room.child("playback/updatedAt").getValue(Long::class.java) ?: 0L
                val createdAt = room.child("meta/createdAt").getValue(Long::class.java) ?: 0L
                val lastActivity = maxOf(lastPlayback, createdAt)
                if (VinylCafeHelpers.isRoomStale(lastActivityMs = lastActivity, nowMs = nowMs)) {
                    roomsRef.child(roomCode).removeValue()
                }
            }
        }
    }

    fun joinRoom(
        rawCode: String,
        uid: String,
        displayName: String,
        currentTrack: LocalTrack?,
    ) {
        val db = database ?: return
        if (uid.isBlank()) {
            _roomState.update { it.copy(errorMessage = "Sign in (or continue as guest) in Settings first.") }
            return
        }
        val code = VinylCafeHelpers.normalizeRoomCode(rawCode)
        if (code.length < 4) {
            _roomState.update { it.copy(errorMessage = "Enter a valid 6-character room code.") }
            return
        }
        leaveRoom()

        val cleanName = displayName.trim().ifBlank { "Guest" }.take(24)
        activeUid = uid
        activeDisplayName = cleanName
        latestLocalTrack = currentTrack
        _roomState.update { it.copy(isBusy = true, errorMessage = null) }

        val roomRef = db.getReference("rooms").child(code)
        roomRef.get()
            .addOnSuccessListener { snapshot ->
                if (!snapshot.exists()) {
                    _roomState.update {
                        it.copy(isBusy = false, errorMessage = "Room $code not found.")
                    }
                    return@addOnSuccessListener
                }
                val roomName = snapshot.child("meta/name").getValue(String::class.java).orEmpty().ifBlank { "Vinyl Cafe" }
                val playback = parsePlayback(snapshot.child("playback"))
                val matched =
                    currentTrack != null &&
                        VinylCafeHelpers.tracksMatch(currentTrack.title, currentTrack.artist, currentTrack.durationMs, playback)
                val memberPayload =
                    mapOf(
                        "displayName" to cleanName,
                        "matched" to matched,
                        "joinedAt" to System.currentTimeMillis(),
                    )
                roomRef.child("members").child(uid).setValue(memberPayload)
                    .addOnSuccessListener {
                        roomRef.child("members").child(uid).onDisconnect().removeValue()
                        attachRoomListener(roomRef, code, roomName)
                    }
                    .addOnFailureListener { error ->
                        _roomState.update {
                            it.copy(isBusy = false, errorMessage = error.localizedMessage ?: "Couldn't join room.")
                        }
                    }
            }
            .addOnFailureListener { error ->
                _roomState.update {
                    it.copy(isBusy = false, errorMessage = error.localizedMessage ?: "Couldn't reach room.")
                }
            }
    }

    fun leaveRoom() {
        val ref = activeRoomRef
        val listener = activeListener
        val uidToRemove = activeUid
        activeRoomRef = null
        activeListener = null
        latestLocalTrack = null
        lastHandledPlaybackTs = 0L
        lastSeenMessageCount = 0
        isChatOpen = false
        if (ref != null && listener != null) {
            ref.removeEventListener(listener)
        }
        if (ref != null && uidToRemove.isNotBlank()) {
            ref.child("members").child(uidToRemove).removeValue()
        }
        _roomState.value = CafeRoomState(isConfigured = isConfigured)
    }

    fun updateLocalTrack(track: LocalTrack?) {
        latestLocalTrack = track
        val ref = activeRoomRef ?: return
        if (activeUid.isBlank()) return
        val matched = isLocallyMatched(_roomState.value.playback)
        ref.child("members").child(activeUid).child("matched").setValue(matched)
    }

    fun publishPlayback(
        isPlaying: Boolean,
        positionMs: Long,
        track: LocalTrack?,
    ) {
        val ref = activeRoomRef ?: return
        if (activeUid.isBlank()) return
        if (track != null) {
            latestLocalTrack = track
        }
        val roomPlayback = _roomState.value.playback
        // Strictly ignore controls from listeners who aren't matched to the room's active song
        if (!isLocallyMatched(roomPlayback)) return

        val now = System.currentTimeMillis()
        lastHandledPlaybackTs = now
        val payload =
            mapOf(
                "trackTitle" to roomPlayback?.trackTitle.orEmpty(),
                "trackArtist" to roomPlayback?.trackArtist.orEmpty(),
                "durationMs" to (roomPlayback?.durationMs ?: 0L),
                "isPlaying" to isPlaying,
                "positionMs" to positionMs.coerceAtLeast(0L),
                "updatedAt" to now,
                "updatedBy" to activeUid,
            )
        ref.child("playback").setValue(payload)
    }

    /**
     * Intentionally changes the room's active song to the caller's currently loaded track.
     * Normal play/pause/seek remains locked when unmatched so no one hijacks the room by accident.
     */
    fun switchRoomTrack(
        track: LocalTrack,
        isPlaying: Boolean,
        positionMs: Long,
    ) {
        val ref = activeRoomRef ?: return
        if (activeUid.isBlank()) return
        latestLocalTrack = track
        val now = System.currentTimeMillis()
        lastHandledPlaybackTs = now
        val payload =
            mapOf(
                "trackTitle" to track.title,
                "trackArtist" to track.artist,
                "durationMs" to track.durationMs,
                "isPlaying" to isPlaying,
                "positionMs" to positionMs.coerceAtLeast(0L),
                "updatedAt" to now,
                "updatedBy" to activeUid,
            )
        ref.child("playback").setValue(payload)
        ref.child("members").child(activeUid).child("matched").setValue(true)
    }

    fun sendReaction(type: String) {
        val ref = activeRoomRef ?: return
        val reactionRef = ref.child("reactions").push()
        val id = reactionRef.key ?: return
        reactionRef.setValue(
            mapOf(
                "type" to type,
                "from" to activeDisplayName,
                "ts" to System.currentTimeMillis(),
            ),
        )
        _roomState.update {
            it.copy(latestReaction = CafeReaction(id = id, type = type, from = activeDisplayName, ts = System.currentTimeMillis()))
        }
    }

    fun sendMessage(text: String) {
        val ref = activeRoomRef ?: return
        val trimmed = text.trim().take(240)
        if (trimmed.isBlank()) return
        val msgRef = ref.child("messages").push()
        msgRef.setValue(
            mapOf(
                "text" to trimmed,
                "from" to activeDisplayName,
                "senderUid" to activeUid,
                "ts" to System.currentTimeMillis(),
            ),
        )
    }

    private fun attachRoomListener(
        roomRef: DatabaseReference,
        code: String,
        fallbackName: String,
    ) {
        activeRoomRef = roomRef
        val listener =
            object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    if (!snapshot.exists() || activeRoomRef == null) return
                    val roomName = snapshot.child("meta/name").getValue(String::class.java).orEmpty().ifBlank { fallbackName }
                    val playback = parsePlayback(snapshot.child("playback"))

                    val members =
                        snapshot.child("members").children.mapNotNull { m ->
                            val uid = m.key ?: return@mapNotNull null
                            CafeMember(
                                uid = uid,
                                displayName = m.child("displayName").getValue(String::class.java).orEmpty().ifBlank { "Guest" },
                                matched = m.child("matched").getValue(Boolean::class.java) ?: false,
                                joinedAt = m.child("joinedAt").getValue(Long::class.java) ?: 0L,
                            )
                        }.sortedBy { it.joinedAt }

                    // Re-register automatically if onDisconnect removed us while backgrounded
                    val amMatched = isLocallyMatched(playback)
                    if (activeUid.isNotBlank() && members.none { it.uid == activeUid }) {
                        val memberRef = roomRef.child("members").child(activeUid)
                        memberRef.setValue(
                            mapOf(
                                "displayName" to activeDisplayName,
                                "matched" to amMatched,
                                "joinedAt" to System.currentTimeMillis(),
                            ),
                        )
                        memberRef.onDisconnect().removeValue()
                    }

                    val messages =
                        snapshot.child("messages").children.mapNotNull { m ->
                            val id = m.key ?: return@mapNotNull null
                            val text = m.child("text").getValue(String::class.java) ?: return@mapNotNull null
                            CafeMessage(
                                id = id,
                                text = text,
                                from = m.child("from").getValue(String::class.java).orEmpty().ifBlank { "Guest" },
                                senderUid = m.child("senderUid").getValue(String::class.java).orEmpty(),
                                ts = m.child("ts").getValue(Long::class.java) ?: 0L,
                            )
                        }.sortedBy { it.ts }.takeLast(50)

                    val latestReaction =
                        snapshot.child("reactions").children
                            .mapNotNull { r ->
                                val id = r.key ?: return@mapNotNull null
                                CafeReaction(
                                    id = id,
                                    type = r.child("type").getValue(String::class.java) ?: return@mapNotNull null,
                                    from = r.child("from").getValue(String::class.java).orEmpty(),
                                    ts = r.child("ts").getValue(Long::class.java) ?: 0L,
                                )
                            }
                            .maxByOrNull { it.ts }

                    val unread =
                        if (isChatOpen) {
                            lastSeenMessageCount = messages.size
                            0
                        } else {
                            (messages.size - lastSeenMessageCount).coerceAtLeast(0)
                        }

                    _roomState.value =
                        CafeRoomState(
                            isConfigured = true,
                            isInRoom = true,
                            isBusy = false,
                            roomCode = code,
                            roomName = roomName,
                            members = members,
                            playback = playback,
                            latestReaction = latestReaction,
                            messages = messages,
                            unreadCount = unread,
                        )

                    if (
                        amMatched &&
                        playback != null &&
                        playback.updatedBy != activeUid &&
                        playback.updatedAt > lastHandledPlaybackTs
                    ) {
                        lastHandledPlaybackTs = playback.updatedAt
                        _remotePlaybackEvents.tryEmit(playback)
                    }
                }

                override fun onCancelled(error: DatabaseError) {
                    _roomState.update {
                        it.copy(isBusy = false, errorMessage = error.message)
                    }
                }
            }
        activeListener = listener
        roomRef.addValueEventListener(listener)
    }

    private fun parsePlayback(node: DataSnapshot): CafePlayback? {
        if (!node.exists()) return null
        return CafePlayback(
            trackTitle = node.child("trackTitle").getValue(String::class.java).orEmpty(),
            trackArtist = node.child("trackArtist").getValue(String::class.java).orEmpty(),
            durationMs = node.child("durationMs").getValue(Long::class.java) ?: 0L,
            isPlaying = node.child("isPlaying").getValue(Boolean::class.java) ?: false,
            positionMs = node.child("positionMs").getValue(Long::class.java) ?: 0L,
            updatedAt = node.child("updatedAt").getValue(Long::class.java) ?: 0L,
            updatedBy = node.child("updatedBy").getValue(String::class.java).orEmpty(),
        )
    }
}
