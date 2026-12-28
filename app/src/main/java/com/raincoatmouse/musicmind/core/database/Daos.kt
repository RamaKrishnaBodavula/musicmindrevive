package com.raincoatmouse.musicmind.core.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface SeedAlbumDao {
    @Query("SELECT * FROM seed_albums ORDER BY year ASC")
    fun observeAll(): Flow<List<SeedAlbumEntity>>

    @Query("SELECT * FROM seed_albums")
    suspend fun getAll(): List<SeedAlbumEntity>

    @Query("SELECT * FROM seed_albums WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): SeedAlbumEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<SeedAlbumEntity>)
}

@Dao
interface SpotlightDao {
    @Query(
        """
        SELECT * FROM spotlight_history
        WHERE date_key = :dateKey AND status = 'ACTIVE'
        ORDER BY updated_at DESC
        LIMIT 1
        """,
    )
    fun observeActiveForDate(dateKey: String): Flow<SpotlightHistoryEntity?>

    @Query("SELECT album_id FROM spotlight_history WHERE date_key = :dateKey")
    suspend fun getSeenAlbumIdsForDate(dateKey: String): List<String>

    @Query("SELECT * FROM spotlight_history WHERE date_key = :dateKey AND status = 'ACTIVE' LIMIT 1")
    suspend fun getActiveForDate(dateKey: String): SpotlightHistoryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entry: SpotlightHistoryEntity)

    @Query(
        """
        UPDATE spotlight_history
        SET status = :status, updated_at = :updatedAt
        WHERE date_key = :dateKey AND album_id = :albumId
        """,
    )
    suspend fun updateStatus(
        dateKey: String,
        albumId: String,
        status: String,
        updatedAt: Long,
    )
}

@Dao
interface UserListDao {
    @Query(
        """
        SELECT l.*, COUNT(i.album_id) AS item_count
        FROM user_lists l
        LEFT JOIN user_list_items i ON l.id = i.list_id
        GROUP BY l.id
        ORDER BY l.is_default DESC, l.updated_at DESC
        """,
    )
    fun observeListsWithCount(): Flow<List<UserListWithCount>>

    @Query("SELECT * FROM user_lists WHERE is_default = 1 LIMIT 1")
    suspend fun getDefaultList(): UserListEntity?

    @Query("SELECT album_id FROM user_list_items WHERE list_id = :listId ORDER BY position ASC, added_at DESC")
    fun observeAlbumIdsInList(listId: Long): Flow<List<String>>

    @Query("SELECT COUNT(*) FROM user_list_items WHERE list_id = :listId")
    suspend fun countItemsInList(listId: Long): Int

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertList(list: UserListEntity): Long

    @Query("UPDATE user_lists SET name = :name, updated_at = :updatedAt WHERE id = :listId")
    suspend fun renameList(
        listId: Long,
        name: String,
        updatedAt: Long,
    )

    @Query("DELETE FROM user_lists WHERE id = :listId AND is_default = 0")
    suspend fun deleteCustomList(listId: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertItem(item: UserListItemEntity)

    @Query("DELETE FROM user_list_items WHERE list_id = :listId AND album_id = :albumId")
    suspend fun removeItem(
        listId: Long,
        albumId: String,
    )

    @Query("SELECT * FROM user_list_items ORDER BY position ASC, added_at DESC")
    fun observeAllItems(): Flow<List<UserListItemEntity>>

    @Query("SELECT * FROM user_lists ORDER BY is_default DESC, updated_at DESC")
    suspend fun getAllLists(): List<UserListEntity>

    @Query("SELECT * FROM user_list_items ORDER BY position ASC, added_at DESC")
    suspend fun getAllItems(): List<UserListItemEntity>

    @Query("SELECT list_id FROM user_list_items WHERE album_id = :albumId")
    fun observeListIdsForAlbum(albumId: String): Flow<List<Long>>
}

data class UserListWithCount(
    val id: Long,
    val name: String,
    val description: String,
    @androidx.room.ColumnInfo(name = "is_default") val isDefault: Boolean,
    @androidx.room.ColumnInfo(name = "created_at") val createdAt: Long,
    @androidx.room.ColumnInfo(name = "updated_at") val updatedAt: Long,
    @androidx.room.ColumnInfo(name = "item_count") val itemCount: Int,
)

@Dao
interface AlbumCacheDao {
    @Query("SELECT * FROM albums WHERE id = :albumId LIMIT 1")
    suspend fun getAlbum(albumId: String): AlbumEntity?

    @Query("SELECT * FROM tracks WHERE album_id = :albumId ORDER BY number ASC")
    suspend fun getTracks(albumId: String): List<TrackEntity>

    @Query("SELECT * FROM credits WHERE album_id = :albumId ORDER BY role ASC")
    suspend fun getCredits(albumId: String): List<CreditEntity>

    @Query("SELECT * FROM lyrics WHERE track_id = :trackId LIMIT 1")
    suspend fun getLyrics(trackId: String): LyricsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAlbum(album: AlbumEntity)

    @Query("DELETE FROM tracks WHERE album_id = :albumId")
    suspend fun deleteTracksForAlbum(albumId: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTracks(tracks: List<TrackEntity>)

    @Query("DELETE FROM credits WHERE album_id = :albumId")
    suspend fun deleteCreditsForAlbum(albumId: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCredits(credits: List<CreditEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLyrics(lyrics: LyricsEntity)
}
