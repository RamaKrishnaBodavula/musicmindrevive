package com.raincoatmouse.musicmind.domain.model

import kotlinx.serialization.Serializable

enum class ThemeMode {
    SYSTEM,
    DARK_VINYL,
    LIGHT_EDITORIAL,
}

enum class StreamingPlatform {
    SPOTIFY,
    APPLE_MUSIC,
    YOUTUBE_MUSIC,
    TIDAL,
    BANDCAMP,
    ASK,
}

enum class SpotlightStatus {
    ACTIVE,
    SKIPPED,
    SAVED,
}

@Serializable
data class SeedCatalog(
    val version: Int,
    val updatedAt: String,
    val albums: List<SeedAlbum>,
)

@Serializable
data class SeedAlbum(
    val id: String,
    val title: String,
    val artist: String,
    val year: Int,
    val tags: List<String> = emptyList(),
    val curatorNote: String? = null,
    val streamingUrl: String? = null,
)

data class Album(
    val id: String,
    val title: String,
    val artistId: String? = null,
    val artistName: String,
    val releaseYear: Int?,
    val coverUrl: String? = null,
    val about: String? = null,
    val genres: List<String> = emptyList(),
    val curatorNote: String? = null,
    val tracks: List<Track> = emptyList(),
    val credits: List<Credit> = emptyList(),
    val streamingLinks: List<StreamingLink> = emptyList(),
)

data class Artist(
    val id: String,
    val name: String,
    val bio: String? = null,
    val imageUrl: String? = null,
    val genres: List<String> = emptyList(),
    val similarArtists: List<String> = emptyList(),
)

data class Track(
    val id: String,
    val albumId: String,
    val number: Int,
    val title: String,
    val durationMs: Long? = null,
    val hasLyrics: Boolean = false,
)

data class Credit(
    val role: String,
    val personName: String,
    val artistId: String? = null,
)

data class Lyrics(
    val trackId: String,
    val plainLyrics: String? = null,
    val syncedLyrics: String? = null,
    val source: String = "LRCLIB",
)

data class StreamingLink(
    val platform: StreamingPlatform,
    val url: String,
)

data class SpotlightEntry(
    val dateKey: String,
    val albumId: String,
    val status: SpotlightStatus,
)

data class UserList(
    val id: Long,
    val name: String,
    val description: String = "",
    val isDefault: Boolean = false,
    val createdAt: Long,
    val updatedAt: Long,
    val itemCount: Int = 0,
)

data class UserPreferences(
    val themeMode: ThemeMode = ThemeMode.DARK_VINYL,
    val preferredStreamingPlatform: StreamingPlatform = StreamingPlatform.ASK,
    val dynamicArtworkTintEnabled: Boolean = true,
    val vinylCrackleEnabled: Boolean = false,
    val lastSpotlightDate: String? = null,
)
