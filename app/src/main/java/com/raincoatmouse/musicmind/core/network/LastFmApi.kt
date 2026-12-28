package com.raincoatmouse.musicmind.core.network

import kotlinx.serialization.Serializable
import retrofit2.http.GET
import retrofit2.http.Query

/**
 * Optional Last.fm API integration (https://ws.audioscrobbler.com/2.0/).
 * Enabled automatically when `LASTFM_API_KEY` is supplied via `local.properties`
 * (`lastfm.api.key=...`) or CI environment secret. Skipped silently when blank.
 */
interface LastFmApi {
    @GET("2.0/?method=album.getinfo&format=json&autocorrect=1")
    suspend fun getAlbumInfo(
        @Query("artist") artist: String,
        @Query("album") album: String,
        @Query("api_key") apiKey: String,
    ): LastFmAlbumInfoResponse

    @GET("2.0/?method=artist.getinfo&format=json&autocorrect=1")
    suspend fun getArtistInfo(
        @Query("artist") artist: String,
        @Query("api_key") apiKey: String,
    ): LastFmArtistInfoResponse
}

@Serializable
data class LastFmAlbumInfoResponse(
    val album: LastFmAlbum? = null,
)

@Serializable
data class LastFmAlbum(
    val name: String? = null,
    val artist: String? = null,
    val tags: LastFmTagsWrapper? = null,
    val wiki: LastFmWiki? = null,
)

@Serializable
data class LastFmArtistInfoResponse(
    val artist: LastFmArtist? = null,
)

@Serializable
data class LastFmArtist(
    val name: String? = null,
    val similar: LastFmSimilarWrapper? = null,
    val tags: LastFmTagsWrapper? = null,
    val bio: LastFmWiki? = null,
)

@Serializable
data class LastFmSimilarWrapper(
    val artist: List<LastFmSimilarArtist> = emptyList(),
)

@Serializable
data class LastFmSimilarArtist(
    val name: String = "",
)

@Serializable
data class LastFmTagsWrapper(
    val tag: List<LastFmTag> = emptyList(),
)

@Serializable
data class LastFmTag(
    val name: String = "",
)

@Serializable
data class LastFmWiki(
    val summary: String? = null,
    val content: String? = null,
)

/**
 * Cleans Last.fm wiki/bio summaries by stripping the trailing "Read more on Last.fm"
 * anchor tag, inline HTML tags, and excessive whitespace.
 */
fun cleanLastFmSummary(raw: String?): String? {
    if (raw.isNullOrBlank()) return null
    val withoutFooter = raw.replace(Regex("""<a\b[^>]*>.*?Read more on Last\.fm.*?</a>\.?""", RegexOption.IGNORE_CASE), "")
    val withoutTags = withoutFooter.replace(Regex("""<[^>]+>"""), "")
    val normalized =
        withoutTags
            .replace("&amp;", "&")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .replace(Regex("""\s+"""), " ")
            .trim()
    return normalized.takeIf { it.isNotBlank() }
}
