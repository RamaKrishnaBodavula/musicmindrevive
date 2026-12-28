package com.raincoatmouse.musicmind.core.database

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "seed_albums")
data class SeedAlbumEntity(
    @PrimaryKey val id: String,
    val title: String,
    val artist: String,
    val year: Int,
    @ColumnInfo(name = "tags_csv") val tagsCsv: String,
    @ColumnInfo(name = "curator_note") val curatorNote: String?,
    val story: String? = null,
    @ColumnInfo(name = "listen_for") val listenFor: String? = null,
    @ColumnInfo(name = "best_moment") val bestMoment: String? = null,
    @ColumnInfo(name = "recorded_at") val recordedAt: String? = null,
    @ColumnInfo(name = "streaming_url") val streamingUrl: String?,
    @ColumnInfo(name = "cover_url") val coverUrl: String? = null,
    val scene: String? = null,
)

@Entity(tableName = "albums")
data class AlbumEntity(
    @PrimaryKey val id: String,
    val title: String,
    @ColumnInfo(name = "artist_id") val artistId: String?,
    @ColumnInfo(name = "artist_name") val artistName: String,
    @ColumnInfo(name = "release_year") val releaseYear: Int?,
    @ColumnInfo(name = "cover_url") val coverUrl: String?,
    val about: String?,
    @ColumnInfo(name = "genres_csv") val genresCsv: String,
    @ColumnInfo(name = "curator_note") val curatorNote: String?,
    val story: String? = null,
    @ColumnInfo(name = "listen_for") val listenFor: String? = null,
    @ColumnInfo(name = "best_moment") val bestMoment: String? = null,
    @ColumnInfo(name = "recorded_at") val recordedAt: String? = null,
    val scene: String? = null,
    @ColumnInfo(name = "last_fetched_at") val lastFetchedAt: Long,
)

@Entity(
    tableName = "tracks",
    foreignKeys = [
        ForeignKey(
            entity = AlbumEntity::class,
            parentColumns = ["id"],
            childColumns = ["album_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("album_id")],
)
data class TrackEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "album_id") val albumId: String,
    val number: Int,
    val title: String,
    @ColumnInfo(name = "duration_ms") val durationMs: Long?,
    @ColumnInfo(name = "has_lyrics") val hasLyrics: Boolean,
)

@Entity(
    tableName = "credits",
    foreignKeys = [
        ForeignKey(
            entity = AlbumEntity::class,
            parentColumns = ["id"],
            childColumns = ["album_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("album_id")],
)
data class CreditEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "album_id") val albumId: String,
    val role: String,
    @ColumnInfo(name = "person_name") val personName: String,
    @ColumnInfo(name = "artist_id") val artistId: String?,
)

@Entity(tableName = "lyrics")
data class LyricsEntity(
    @PrimaryKey @ColumnInfo(name = "track_id") val trackId: String,
    @ColumnInfo(name = "plain_lyrics") val plainLyrics: String?,
    @ColumnInfo(name = "synced_lyrics") val syncedLyrics: String?,
    val source: String,
)

@Entity(
    tableName = "spotlight_history",
    primaryKeys = ["date_key", "album_id"],
)
data class SpotlightHistoryEntity(
    @ColumnInfo(name = "date_key") val dateKey: String,
    @ColumnInfo(name = "album_id") val albumId: String,
    val status: String,
    @ColumnInfo(name = "updated_at") val updatedAt: Long,
)

@Entity(tableName = "user_lists")
data class UserListEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val description: String,
    @ColumnInfo(name = "is_default") val isDefault: Boolean,
    @ColumnInfo(name = "created_at") val createdAt: Long,
    @ColumnInfo(name = "updated_at") val updatedAt: Long,
)

@Entity(
    tableName = "user_list_items",
    primaryKeys = ["list_id", "album_id"],
    foreignKeys = [
        ForeignKey(
            entity = UserListEntity::class,
            parentColumns = ["id"],
            childColumns = ["list_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("list_id")],
)
data class UserListItemEntity(
    @ColumnInfo(name = "list_id") val listId: Long,
    @ColumnInfo(name = "album_id") val albumId: String,
    val position: Int,
    @ColumnInfo(name = "added_at") val addedAt: Long,
    @ColumnInfo(name = "personal_note") val personalNote: String?,
)
