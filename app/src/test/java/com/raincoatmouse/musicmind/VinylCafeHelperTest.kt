package com.raincoatmouse.musicmind

import com.raincoatmouse.musicmind.core.firebase.CafePlayback
import com.raincoatmouse.musicmind.core.firebase.VinylCafeHelpers
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class VinylCafeHelperTest {
    @Test
    fun `generateRoomCode produces 6 readable uppercase chars without confusing characters`() {
        val code = VinylCafeHelpers.generateRoomCode(Random(42))
        assertEquals(6, code.length)
        assertTrue(code.all { it in "ABCDEFGHJKLMNPQRSTUVWXYZ23456789" })
    }

    @Test
    fun `normalizeRoomCode strips separators and uppercases`() {
        assertEquals("K9F4X2", VinylCafeHelpers.normalizeRoomCode(" k9f-4x2 "))
        assertEquals("AB12CD", VinylCafeHelpers.normalizeRoomCode("ab12cd99"))
    }

    @Test
    fun `tracksMatch accepts same song within duration tolerance`() {
        val remote =
            CafePlayback(
                trackTitle = "Everything In Its Right Place",
                trackArtist = "Radiohead",
                durationMs = 251_000L,
            )
        assertTrue(
            VinylCafeHelpers.tracksMatch(
                localTitle = "everything in its right place",
                localArtist = "radiohead",
                localDurationMs = 252_500L,
                roomPlayback = remote,
            ),
        )
        assertFalse(
            VinylCafeHelpers.tracksMatch(
                localTitle = "Everything In Its Right Place",
                localArtist = "Radiohead",
                localDurationMs = 260_000L,
                roomPlayback = remote,
            ),
        )
        assertFalse(
            VinylCafeHelpers.tracksMatch(
                localTitle = "Kid A",
                localArtist = "Radiohead",
                localDurationMs = 251_000L,
                roomPlayback = remote,
            ),
        )
    }

    @Test
    fun `isRoomStale flags rooms older than 24h and keeps active rooms`() {
        val now = 10_000_000_000L
        assertFalse(VinylCafeHelpers.isRoomStale(lastActivityMs = now - 60_000L, nowMs = now))
        assertTrue(VinylCafeHelpers.isRoomStale(lastActivityMs = now - VinylCafeHelpers.ROOM_TTL_MS, nowMs = now))
        assertTrue(VinylCafeHelpers.isRoomStale(lastActivityMs = now - VinylCafeHelpers.ROOM_TTL_MS - 1_000L, nowMs = now))
        assertTrue(VinylCafeHelpers.isRoomStale(lastActivityMs = 0L, nowMs = now))
    }
}
