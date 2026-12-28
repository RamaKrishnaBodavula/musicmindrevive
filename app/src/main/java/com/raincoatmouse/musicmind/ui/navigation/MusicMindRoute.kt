package com.raincoatmouse.musicmind.ui.navigation

import kotlinx.serialization.Serializable

sealed interface MusicMindRoute {
    @Serializable
    data object Spotlight : MusicMindRoute

    @Serializable
    data object Explore : MusicMindRoute

    @Serializable
    data object Lists : MusicMindRoute

    @Serializable
    data object Settings : MusicMindRoute

    @Serializable
    data class AlbumDetail(val albumId: String) : MusicMindRoute

    @Serializable
    data class ArtistDetail(val artistName: String, val artistId: String? = null) : MusicMindRoute

    @Serializable
    data class ListDetail(val listId: Long) : MusicMindRoute
}
