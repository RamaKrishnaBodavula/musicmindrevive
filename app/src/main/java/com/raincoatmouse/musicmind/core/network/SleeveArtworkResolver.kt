package com.raincoatmouse.musicmind.core.network

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

data class SleeveArtwork(
    val frontUrl: String? = null,
    val backUrl: String? = null,
)

/**
 * Resolves vinyl/CD front and back sleeve scans from MusicBrainz + Cover Art Archive
 * for the currently playing album. Falls back gracefully if no back scan exists.
 */
object SleeveArtworkResolver {
    private val cache = mutableMapOf<String, SleeveArtwork>()

    suspend fun resolve(
        artist: String,
        album: String,
    ): SleeveArtwork =
        withContext(Dispatchers.IO) {
            val key = "${artist.trim().lowercase()}|${album.trim().lowercase()}"
            cache[key]?.let { return@withContext it }

            val result =
                runCatching {
                    val query = URLEncoder.encode("releasegroup:\"$album\" AND artist:\"$artist\"", "UTF-8")
                    val mbConn =
                        (
                            URL(
                                "https://musicbrainz.org/ws/2/release-group/?fmt=json&limit=1&query=$query",
                            ).openConnection() as HttpURLConnection
                        )
                            .apply {
                                connectTimeout = 5_000
                                readTimeout = 6_000
                                setRequestProperty("User-Agent", "MusicMind/0.9.0 (https://github.com/RamaKrishnaBodavula/musicmindrevive)")
                            }
                    val body = mbConn.inputStream.bufferedReader().use { it.readText() }
                    mbConn.disconnect()

                    val rgArr = JSONObject(body).optJSONArray("release-groups") ?: return@runCatching SleeveArtwork()
                    if (rgArr.length() == 0) return@runCatching SleeveArtwork()
                    val rgId = rgArr.getJSONObject(0).optString("id").takeIf { it.isNotBlank() } ?: return@runCatching SleeveArtwork()

                    val frontCandidate = "https://coverartarchive.org/release-group/$rgId/front-500"
                    val backCandidate = "https://coverartarchive.org/release-group/$rgId/back-500"
                    val frontOk = exists(frontCandidate)
                    val backOk = exists(backCandidate)

                    SleeveArtwork(
                        frontUrl = if (frontOk) frontCandidate else null,
                        backUrl = if (backOk) backCandidate else null,
                    )
                }.getOrDefault(SleeveArtwork())

            cache[key] = result
            result
        }

    private fun exists(urlStr: String): Boolean =
        runCatching {
            val conn =
                (URL(urlStr).openConnection() as HttpURLConnection).apply {
                    requestMethod = "HEAD"
                    instanceFollowRedirects = true
                    connectTimeout = 4_000
                    readTimeout = 4_000
                }
            val code = conn.responseCode
            conn.disconnect()
            code in 200..299
        }.getOrDefault(false)
}
