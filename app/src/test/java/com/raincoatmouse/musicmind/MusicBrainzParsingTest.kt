package com.raincoatmouse.musicmind

import com.raincoatmouse.musicmind.core.network.CoverArtUrls
import com.raincoatmouse.musicmind.core.network.MusicBrainzReleaseResponse
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Test

class MusicBrainzParsingTest {
    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun parsesReleaseTracksAndCredits() {
        val sampleJson =
            """
            {
              "id": "rel-1",
              "title": "Kind of Blue",
              "media": [
                {
                  "position": 1,
                  "tracks": [
                    { "id": "t-1", "position": 1, "title": "So What", "length": 562000 }
                  ]
                }
              ],
              "relations": [
                {
                  "type": "producer",
                  "artist": { "id": "a-1", "name": "Irving Townsend" }
                }
              ]
            }
            """.trimIndent()

        val release = json.decodeFromString<MusicBrainzReleaseResponse>(sampleJson)

        assertEquals("Kind of Blue", release.title)
        assertEquals(1, release.media.first().tracks.size)
        assertEquals("So What", release.media.first().tracks.first().title)
        assertEquals("Irving Townsend", release.relations.first().artist?.name)
        assertEquals(
            "https://coverartarchive.org/release-group/abc/front-500",
            CoverArtUrls.releaseGroupFront500("abc"),
        )
    }
}
