package com.raincoatmouse.musicmind.core.network

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class MusicBrainzReleaseGroupResponse(
    val id: String,
    val title: String,
    @SerialName("first-release-date") val firstReleaseDate: String? = null,
    @SerialName("artist-credit") val artistCredit: List<MusicBrainzArtistCreditDto> = emptyList(),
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
