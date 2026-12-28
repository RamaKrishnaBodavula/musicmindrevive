package com.raincoatmouse.musicmind.core.network

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

data class SleeveArtwork(
    val frontUrl: String? = null,
    val backUrl: String? = null,
)

/**
 * Resolves vinyl/CD front and back sleeve scans from MusicBrainz + Cover Art Archive.
 *
 * Cover Art Archive serves back-cover scans at the individual `/release/{id}` level
 * (physical vinyl/CD pressings) rather than `/release-group/{id}`. This resolver:
 * 1. Searches MusicBrainz release-groups with brief retry on HTTP 503 search shedding.
 * 2. Lists releases for the matched release-group and checks the first few official
 *    pressings' Cover Art Archive manifests for `front` and `back` images.
 */
object SleeveArtworkResolver {
    private const val USER_AGENT = "MusicMind/0.10.0 (https://github.com/RamaKrishnaBodavula/musicmindrevive)"
    private val cache = mutableMapOf<String, SleeveArtwork>()

    suspend fun resolve(
        artist: String,
        album: String,
    ): SleeveArtwork =
        withContext(Dispatchers.IO) {
            val key = "${artist.trim().lowercase()}|${album.trim().lowercase()}"
            cache[key]?.let { return@withContext it }

            var frontUrl: String? = null
            var backUrl: String? = null
            var hadTransientError = false

            val rgId = searchReleaseGroupId(artist, album) { hadTransientError = true }
            if (rgId != null) {
                // Fast check: grab release-group front cover if available
                val rgJson = fetchJson("https://coverartarchive.org/release-group/$rgId")
                if (rgJson != null) {
                    val (rgFront, rgBack) = extractFrontAndBack(rgJson)
                    frontUrl = frontUrl ?: rgFront
                    backUrl = backUrl ?: rgBack
                }

                // Back covers almost always live on individual physical releases
                if (backUrl == null) {
                    val releaseIds = fetchCandidateReleaseIds(rgId) { hadTransientError = true }
                    for (relId in releaseIds.take(4)) {
                        val relJson = fetchJson("https://coverartarchive.org/release/$relId") ?: continue
                        val (relFront, relBack) = extractFrontAndBack(relJson)
                        if (frontUrl == null) frontUrl = relFront
                        if (backUrl == null && relBack != null) {
                            backUrl = relBack
                            break
                        }
                    }
                }
            }

            val result = SleeveArtwork(frontUrl = frontUrl, backUrl = backUrl)
            // Only cache definitive results so a transient MB 503 doesn't stick all session
            if (!hadTransientError || backUrl != null || frontUrl != null) {
                cache[key] = result
            }
            result
        }

    private suspend fun searchReleaseGroupId(
        artist: String,
        album: String,
        onTransientError: () -> Unit,
    ): String? {
        val query = URLEncoder.encode("releasegroup:\"$album\" AND artist:\"$artist\"", "UTF-8")
        val url = "https://musicbrainz.org/ws/2/release-group/?fmt=json&limit=3&query=$query"
        val json = fetchMusicBrainzJsonWithRetry(url, onTransientError) ?: return null
        val arr = json.optJSONArray("release-groups") ?: return null
        if (arr.length() == 0) return null
        return arr.getJSONObject(0).optString("id").takeIf { it.isNotBlank() }
    }

    private suspend fun fetchCandidateReleaseIds(
        releaseGroupId: String,
        onTransientError: () -> Unit,
    ): List<String> {
        val url = "https://musicbrainz.org/ws/2/release-group/$releaseGroupId?fmt=json&inc=releases"
        val json = fetchMusicBrainzJsonWithRetry(url, onTransientError) ?: return emptyList()
        val releases = json.optJSONArray("releases") ?: return emptyList()

        val official = mutableListOf<String>()
        val other = mutableListOf<String>()
        for (i in 0 until releases.length()) {
            val item = releases.optJSONObject(i) ?: continue
            val id = item.optString("id").takeIf { it.isNotBlank() } ?: continue
            val status = item.optString("status")
            if (status.equals("Official", ignoreCase = true)) {
                official.add(id)
            } else {
                other.add(id)
            }
        }
        return official + other
    }

    private suspend fun fetchMusicBrainzJsonWithRetry(
        urlStr: String,
        onTransientError: () -> Unit,
    ): JSONObject? {
        repeat(3) { attempt ->
            val conn =
                runCatching {
                    (URL(urlStr).openConnection() as HttpURLConnection).apply {
                        connectTimeout = 5_000
                        readTimeout = 6_000
                        setRequestProperty("User-Agent", USER_AGENT)
                    }
                }.getOrNull() ?: run {
                    onTransientError()
                    return null
                }

            try {
                val code = conn.responseCode
                when {
                    code in 200..299 -> {
                        val body = conn.inputStream.bufferedReader().use { it.readText() }
                        return runCatching { JSONObject(body) }.getOrNull()
                    }
                    code == 503 || code == 429 -> {
                        onTransientError()
                        val retryAfterSec = conn.getHeaderField("Retry-After")?.toLongOrNull() ?: 1L
                        if (attempt < 2) {
                            delay((retryAfterSec.coerceIn(1L, 3L)) * 1_000L)
                        }
                    }
                    else -> return null
                }
            } catch (_: Exception) {
                onTransientError()
                if (attempt < 2) delay(750L)
            } finally {
                conn.disconnect()
            }
        }
        return null
    }

    private fun fetchJson(urlStr: String): JSONObject? =
        runCatching {
            val conn =
                (URL(urlStr).openConnection() as HttpURLConnection).apply {
                    instanceFollowRedirects = true
                    connectTimeout = 5_000
                    readTimeout = 6_000
                    setRequestProperty("User-Agent", USER_AGENT)
                }
            try {
                if (conn.responseCode !in 200..299) return@runCatching null
                val body = conn.inputStream.bufferedReader().use { it.readText() }
                JSONObject(body)
            } finally {
                conn.disconnect()
            }
        }.getOrNull()

    private fun extractFrontAndBack(caaJson: JSONObject): Pair<String?, String?> {
        val images: JSONArray = caaJson.optJSONArray("images") ?: return null to null
        var front: String? = null
        var back: String? = null
        for (i in 0 until images.length()) {
            val img = images.optJSONObject(i) ?: continue
            val isFront = img.optBoolean("front", false) || hasType(img, "Front")
            val isBack = img.optBoolean("back", false) || hasType(img, "Back")
            val thumbs = img.optJSONObject("thumbnails")
            val preferredUrl =
                thumbs?.optString("500")?.takeIf { it.isNotBlank() }
                    ?: thumbs?.optString("large")?.takeIf { it.isNotBlank() }
                    ?: img.optString("image").takeIf { it.isNotBlank() }
                    ?: continue
            if (isFront && front == null) front = preferredUrl.replace("http://", "https://")
            if (isBack && back == null) back = preferredUrl.replace("http://", "https://")
            if (front != null && back != null) break
        }
        return front to back
    }

    private fun hasType(
        img: JSONObject,
        target: String,
    ): Boolean {
        val types = img.optJSONArray("types") ?: return false
        for (i in 0 until types.length()) {
            if (types.optString(i).equals(target, ignoreCase = true)) return true
        }
        return false
    }
}
