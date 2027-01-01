package com.raincoatmouse.musicmind

import com.raincoatmouse.musicmind.core.network.OdesliPlatformLink
import com.raincoatmouse.musicmind.core.network.OdesliResponse
import com.raincoatmouse.musicmind.core.network.StreamingLinkResolver
import com.raincoatmouse.musicmind.domain.model.StreamingPlatform
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class StreamingLinksTest {
    @Test
    fun mapsOdesliLinksInExpectedOrder() {
        val response =
            OdesliResponse(
                linksByPlatform =
                    mapOf(
                        "appleMusic" to OdesliPlatformLink("https://music.apple.com/album/123"),
                        "spotify" to OdesliPlatformLink("https://open.spotify.com/album/abc"),
                    ),
            )
        val links = StreamingLinkResolver.mapOdesliLinks(response)

        assertEquals(2, links.size)
        assertEquals(StreamingPlatform.SPOTIFY, links[0].platform)
        assertEquals(StreamingPlatform.APPLE_MUSIC, links[1].platform)
    }

    @Test
    fun generatesFallbackSearchUrls() {
        val links = StreamingLinkResolver.fallbackSearchLinks("Kind of Blue", "Miles Davis")

        assertEquals(4, links.size)
        assertTrue(links.first().url.contains("open.spotify.com/search/"))
        assertTrue(links.first().url.contains("Kind%20of%20Blue"))
    }
}
