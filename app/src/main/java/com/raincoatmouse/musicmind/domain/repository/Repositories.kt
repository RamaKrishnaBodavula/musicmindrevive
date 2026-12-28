package com.raincoatmouse.musicmind.domain.repository

import com.raincoatmouse.musicmind.domain.model.Album
import com.raincoatmouse.musicmind.domain.model.Lyrics
import com.raincoatmouse.musicmind.domain.model.SeedAlbum
import com.raincoatmouse.musicmind.domain.model.Track
import com.raincoatmouse.musicmind.domain.model.UserList
import kotlinx.coroutines.flow.Flow

interface SeedCatalogRepository {
    suspend fun refreshCatalog(): Result<List<SeedAlbum>>

    fun observeSeedAlbums(): Flow<List<SeedAlbum>>
}

interface SpotlightRepository {
    fun observeTodaySpotlight(dateKey: String): Flow<Album?>

    suspend fun ensureDailySpotlight(dateKey: String): Result<Album?>

    suspend fun skipCurrentSpotlight(
        dateKey: String,
        currentAlbumId: String,
    ): Result<Album?>
}

interface AlbumRepository {
    suspend fun getAlbumDetail(
        albumId: String,
        forceRefresh: Boolean = false,
    ): Result<Album>

    suspend fun getLyrics(
        track: Track,
        artistName: String,
        albumTitle: String,
    ): Result<Lyrics>

    suspend fun resolveStreamingLinks(album: Album): List<com.raincoatmouse.musicmind.domain.model.StreamingLink>
}

interface UserListRepository {
    fun observeLists(): Flow<List<UserList>>

    fun observeAlbumIdsInList(listId: Long): Flow<List<String>>

    suspend fun ensureDefaultSavedList(): UserList

    suspend fun createList(
        name: String,
        description: String = "",
    ): Long

    suspend fun renameList(
        listId: Long,
        newName: String,
    )

    suspend fun deleteList(listId: Long)

    suspend fun addAlbumToList(
        listId: Long,
        albumId: String,
        personalNote: String? = null,
    )

    suspend fun removeAlbumFromList(
        listId: Long,
        albumId: String,
    )

    fun observeListAlbumIdsMap(): Flow<Map<Long, List<String>>>

    fun observeListIdsContainingAlbum(albumId: String): Flow<List<Long>>
}
