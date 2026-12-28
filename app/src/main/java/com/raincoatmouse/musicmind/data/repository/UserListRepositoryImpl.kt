package com.raincoatmouse.musicmind.data.repository

import com.raincoatmouse.musicmind.core.database.UserListDao
import com.raincoatmouse.musicmind.core.database.UserListEntity
import com.raincoatmouse.musicmind.core.database.UserListItemEntity
import com.raincoatmouse.musicmind.domain.model.UserList
import com.raincoatmouse.musicmind.domain.repository.UserListRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class UserListRepositoryImpl(
    private val userListDao: UserListDao,
) : UserListRepository {
    override fun observeLists(): Flow<List<UserList>> =
        userListDao.observeListsWithCount().map { list ->
            list.map {
                UserList(
                    id = it.id,
                    name = it.name,
                    description = it.description,
                    isDefault = it.isDefault,
                    createdAt = it.createdAt,
                    updatedAt = it.updatedAt,
                    itemCount = it.itemCount,
                )
            }
        }

    override fun observeAlbumIdsInList(listId: Long): Flow<List<String>> = userListDao.observeAlbumIdsInList(listId)

    override suspend fun ensureDefaultSavedList(): UserList {
        val existing = userListDao.getDefaultList()
        if (existing != null) {
            return UserList(
                id = existing.id,
                name = existing.name,
                description = existing.description,
                isDefault = true,
                createdAt = existing.createdAt,
                updatedAt = existing.updatedAt,
                itemCount = userListDao.countItemsInList(existing.id),
            )
        }
        val now = System.currentTimeMillis()
        val id =
            userListDao.insertList(
                UserListEntity(
                    name = "Saved",
                    description = "Albums you want to keep close.",
                    isDefault = true,
                    createdAt = now,
                    updatedAt = now,
                ),
            )
        return UserList(
            id = id,
            name = "Saved",
            description = "Albums you want to keep close.",
            isDefault = true,
            createdAt = now,
            updatedAt = now,
            itemCount = 0,
        )
    }

    override suspend fun createList(
        name: String,
        description: String,
    ): Long {
        val now = System.currentTimeMillis()
        return userListDao.insertList(
            UserListEntity(
                name = name.trim(),
                description = description.trim(),
                isDefault = false,
                createdAt = now,
                updatedAt = now,
            ),
        )
    }

    override suspend fun renameList(
        listId: Long,
        newName: String,
    ) {
        userListDao.renameList(listId, newName.trim(), System.currentTimeMillis())
    }

    override suspend fun deleteList(listId: Long) {
        userListDao.deleteCustomList(listId)
    }

    override suspend fun addAlbumToList(
        listId: Long,
        albumId: String,
        personalNote: String?,
    ) {
        val nextPosition = userListDao.countItemsInList(listId)
        userListDao.upsertItem(
            UserListItemEntity(
                listId = listId,
                albumId = albumId,
                position = nextPosition,
                addedAt = System.currentTimeMillis(),
                personalNote = personalNote,
            ),
        )
    }

    override suspend fun removeAlbumFromList(
        listId: Long,
        albumId: String,
    ) {
        userListDao.removeItem(listId, albumId)
    }

    override fun observeListAlbumIdsMap(): Flow<Map<Long, List<String>>> =
        userListDao.observeAllItems().map { items ->
            items.groupBy({ it.listId }, { it.albumId })
        }

    override fun observeListIdsContainingAlbum(albumId: String): Flow<List<Long>> = userListDao.observeListIdsForAlbum(albumId)
}
