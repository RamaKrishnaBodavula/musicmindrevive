package com.raincoatmouse.musicmind

import com.raincoatmouse.musicmind.core.network.ITunesResultDto
import com.raincoatmouse.musicmind.core.network.StreamingLinkResolver
import com.raincoatmouse.musicmind.domain.model.StreamingPlatform
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class StreamingLinkResolverTest {
    @Test
    fun `buildLinks prefers direct Spotify and Apple Music album URLs`() {
        val spotify = "https://open.spotify.com/album/7eyQXxuf2nGj9d2367Gi5f"
        val apple = "https://music.apple.com/us/album/in-rainbows/1109714933?uo=4"
        val links =
            StreamingLinkResolver.buildLinks(
                albumTitle = "In Rainbows",
                artistName = "Radiohead",
                directSpotifyUrl = spotify,
                directAppleMusicUrl = apple,
            )
        assertEquals(spotify, links.first { it.platform == StreamingPlatform.SPOTIFY }.url)
        assertEquals(apple, links.first { it.platform == StreamingPlatform.APPLE_MUSIC }.url)
        assertTrue(StreamingLinkResolver.isDirectAlbumUrl(spotify))
        assertTrue(StreamingLinkResolver.isDirectAlbumUrl(apple))
    }

    @Test
    fun `fallback Spotify search encodes spaces as percent20 instead of plus`() {
        val links = StreamingLinkResolver.fallbackSearchLinks("Kid A", "Radiohead")
        val spotifyUrl = links.first { it.platform == StreamingPlatform.SPOTIFY }.url
        assertEquals("https://open.spotify.com/search/Kid%20A%20Radiohead", spotifyUrl)
        assertFalse(spotifyUrl.contains("+"))
        assertFalse(StreamingLinkResolver.isDirectAlbumUrl(spotifyUrl))
    }

    @Test
    fun `findMatchingAppleMusicAlbumUrl requires both artist and album title match`() {
        val results =
            listOf(
                ITunesResultDto(
                    collectionName = "Ocean (feat. Jacquees) - Single",
                    artistName = "TK Kravitz",
                    collectionViewUrl = "https://music.apple.com/us/album/ocean-single/1341983089?uo=4",
                ),
                ITunesResultDto(
                    collectionName = "Heaven Or Las Vegas (Remastered)",
                    artistName = "Cocteau Twins",
                    collectionViewUrl = "https://music.apple.com/us/album/heaven-or-las-vegas-remastered/258198881?uo=4",
                ),
            )
        assertNull(
            StreamingLinkResolver.findMatchingAppleMusicAlbumUrl(
                results = results,
                albumTitle = "Blonde",
                artistName = "Frank Ocean",
            ),
        )
        assertEquals(
            "https://music.apple.com/us/album/heaven-or-las-vegas-remastered/258198881?uo=4",
            StreamingLinkResolver.findMatchingAppleMusicAlbumUrl(
                results = results,
                albumTitle = "Heaven or Las Vegas",
                artistName = "Cocteau Twins",
            ),
        )
    }
}
