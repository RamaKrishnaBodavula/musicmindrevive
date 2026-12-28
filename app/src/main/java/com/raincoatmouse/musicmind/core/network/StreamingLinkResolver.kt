package com.raincoatmouse.musicmind.core.network

import com.raincoatmouse.musicmind.domain.model.StreamingLink
import com.raincoatmouse.musicmind.domain.model.StreamingPlatform
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

/**
 * Resolves direct streaming links via Odesli/Songlink when a canonical URL is known,
 * and falls back cleanly to deterministic search URLs so streaming redirects always work.
 */
object StreamingLinkResolver {
    fun mapOdesliLinks(response: OdesliResponse): List<StreamingLink> {
        val mapping =
            listOf(
                "spotify" to StreamingPlatform.SPOTIFY,
                "appleMusic" to StreamingPlatform.APPLE_MUSIC,
                "youtubeMusic" to StreamingPlatform.YOUTUBE_MUSIC,
                "tidal" to StreamingPlatform.TIDAL,
                "bandcamp" to StreamingPlatform.BANDCAMP,
            )
        return mapping.mapNotNull { (key, platform) ->
            response.linksByPlatform[key]?.url?.let { url ->
                StreamingLink(platform = platform, url = url)
            }
        }
    }

    fun fallbackSearchLinks(
        albumTitle: String,
        artistName: String,
    ): List<StreamingLink> {
        val query = URLEncoder.encode("$albumTitle $artistName".trim(), StandardCharsets.UTF_8.name())
        return listOf(
            StreamingLink(StreamingPlatform.SPOTIFY, "https://open.spotify.com/search/$query"),
            StreamingLink(StreamingPlatform.APPLE_MUSIC, "https://music.apple.com/search?term=$query"),
            StreamingLink(StreamingPlatform.YOUTUBE_MUSIC, "https://music.youtube.com/search?q=$query"),
            StreamingLink(StreamingPlatform.TIDAL, "https://tidal.com/search?q=$query"),
        )
    }

    fun displayName(platform: StreamingPlatform): String =
        when (platform) {
            StreamingPlatform.SPOTIFY -> "Spotify"
            StreamingPlatform.APPLE_MUSIC -> "Apple Music"
            StreamingPlatform.YOUTUBE_MUSIC -> "YouTube Music"
            StreamingPlatform.TIDAL -> "Tidal"
            StreamingPlatform.BANDCAMP -> "Bandcamp"
            StreamingPlatform.ASK -> "Always ask"
        }
}
