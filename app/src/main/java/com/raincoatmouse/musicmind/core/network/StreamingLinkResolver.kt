package com.raincoatmouse.musicmind.core.network

import com.raincoatmouse.musicmind.domain.model.StreamingLink
import com.raincoatmouse.musicmind.domain.model.StreamingPlatform
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

/**
 * Resolves direct album streaming links (Spotify from curated seed catalog,
 * Apple Music from iTunes Search API) and falls back cleanly to RFC-3986
 * encoded search URLs so streaming redirects always work reliably.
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

    /**
     * Merges verified direct album URLs with properly encoded search fallbacks.
     * Note: Spotify's `/search/<query>` uses a path segment, which must encode
     * spaces as `%20` (not `+`).
     */
    fun buildLinks(
        albumTitle: String,
        artistName: String,
        directSpotifyUrl: String? = null,
        directAppleMusicUrl: String? = null,
    ): List<StreamingLink> {
        val rawQuery = "$albumTitle $artistName".trim()
        val pathQuery = encodePathSegment(rawQuery)
        val paramQuery = URLEncoder.encode(rawQuery, StandardCharsets.UTF_8.name())

        val spotifyUrl =
            directSpotifyUrl?.takeIf { it.isNotBlank() && it.contains("open.spotify.com/") }
                ?: "https://open.spotify.com/search/$pathQuery"
        val appleMusicUrl =
            directAppleMusicUrl?.takeIf { it.isNotBlank() && it.contains("music.apple.com/") }
                ?: "https://music.apple.com/search?term=$paramQuery"

        return listOf(
            StreamingLink(StreamingPlatform.SPOTIFY, spotifyUrl),
            StreamingLink(StreamingPlatform.APPLE_MUSIC, appleMusicUrl),
            StreamingLink(StreamingPlatform.YOUTUBE_MUSIC, "https://music.youtube.com/search?q=$paramQuery"),
            StreamingLink(StreamingPlatform.TIDAL, "https://tidal.com/search?q=$paramQuery"),
        )
    }

    fun fallbackSearchLinks(
        albumTitle: String,
        artistName: String,
    ): List<StreamingLink> = buildLinks(albumTitle = albumTitle, artistName = artistName)

    /**
     * Picks a matching Apple Music album URL only when both artist and album title
     * closely match, preventing wrong-artist/single redirects.
     */
    fun findMatchingAppleMusicAlbumUrl(
        results: List<ITunesResultDto>,
        albumTitle: String,
        artistName: String,
    ): String? {
        val normTitle = normalizeForMatch(albumTitle)
        val normArtist = normalizeForMatch(artistName)
        if (normTitle.isBlank() || normArtist.isBlank()) return null

        val match =
            results.firstOrNull { dto ->
                val url = dto.collectionViewUrl ?: return@firstOrNull false
                val resTitle = normalizeForMatch(dto.collectionName.orEmpty())
                val resArtist = normalizeForMatch(dto.artistName.orEmpty())
                val artistMatches = resArtist.contains(normArtist) || normArtist.contains(resArtist)
                val titleMatches = resTitle.contains(normTitle) || normTitle.contains(resTitle)
                url.contains("music.apple.com/") && artistMatches && titleMatches
            }
        return match?.collectionViewUrl
    }

    fun isDirectAlbumUrl(url: String): Boolean = url.contains("/album/") && !url.contains("/search")

    fun displayName(platform: StreamingPlatform): String =
        when (platform) {
            StreamingPlatform.SPOTIFY -> "Spotify"
            StreamingPlatform.APPLE_MUSIC -> "Apple Music"
            StreamingPlatform.YOUTUBE_MUSIC -> "YouTube Music"
            StreamingPlatform.TIDAL -> "Tidal"
            StreamingPlatform.BANDCAMP -> "Bandcamp"
            StreamingPlatform.ASK -> "Always ask"
        }

    private fun encodePathSegment(raw: String): String =
        URLEncoder.encode(raw, StandardCharsets.UTF_8.name())
            .replace("+", "%20")

    private fun normalizeForMatch(raw: String): String =
        raw.lowercase()
            .replace(Regex("[^a-z0-9]+"), " ")
            .trim()
}
