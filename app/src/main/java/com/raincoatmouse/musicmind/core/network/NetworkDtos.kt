package com.raincoatmouse.musicmind.core.network

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class MusicBrainzReleaseGroupSearchResponse(
    @SerialName("release-groups") val releaseGroups: List<MusicBrainzReleaseGroupResponse> = emptyList(),
)

@Serializable
data class MusicBrainzReleaseGroupResponse(
    val id: String,
    val title: String,
    @SerialName("first-release-date") val firstReleaseDate: String? = null,
    @SerialName("artist-credit") val artistCredit: List<MusicBrainzArtistCreditDto> = emptyList(),
    val releases: List<MusicBrainzReleaseRefDto> = emptyList(),
    val tags: List<MusicBrainzTagDto> = emptyList(),
)

@Serializable
data class MusicBrainzReleaseRefDto(
    val id: String,
    val title: String? = null,
    val status: String? = null,
)

@Serializable
data class MusicBrainzTagDto(
    val name: String,
    val count: Int = 0,
)

@Serializable
data class MusicBrainzReleaseResponse(
    val id: String,
    val title: String,
    val date: String? = null,
    val media: List<MusicBrainzMediaDto> = emptyList(),
    val relations: List<MusicBrainzRelationDto> = emptyList(),
)

@Serializable
data class MusicBrainzMediaDto(
    val position: Int = 1,
    val tracks: List<MusicBrainzTrackDto> = emptyList(),
)

@Serializable
data class MusicBrainzTrackDto(
    val id: String,
    val number: String? = null,
    val position: Int = 1,
    val title: String,
    val length: Long? = null,
)

@Serializable
data class MusicBrainzRelationDto(
    val type: String,
    val artist: MusicBrainzArtistRefDto? = null,
)

@Serializable
data class MusicBrainzArtistCreditDto(
    val name: String,
    val artist: MusicBrainzArtistRefDto? = null,
)

@Serializable
data class MusicBrainzArtistRefDto(
    val id: String,
    val name: String,
)

@Serializable
data class LrcLibResponse(
    val id: Long? = null,
    val trackName: String? = null,
    val artistName: String? = null,
    val plainLyrics: String? = null,
    val syncedLyrics: String? = null,
)

@Serializable
data class ITunesSearchResponse(
    val resultCount: Int = 0,
    val results: List<ITunesResultDto> = emptyList(),
)

@Serializable
data class ITunesResultDto(
    val wrapperType: String? = null,
    val kind: String? = null,
    val collectionId: Long? = null,
    val collectionName: String? = null,
    val artistName: String? = null,
    val collectionViewUrl: String? = null,
    val trackId: Long? = null,
    val trackName: String? = null,
    val trackNumber: Int? = null,
    val discNumber: Int? = null,
    val trackTimeMillis: Long? = null,
)

object CoverArtUrls {
    fun releaseGroupFront500(releaseGroupMbid: String): String = "https://coverartarchive.org/release-group/$releaseGroupMbid/front-500"
}
