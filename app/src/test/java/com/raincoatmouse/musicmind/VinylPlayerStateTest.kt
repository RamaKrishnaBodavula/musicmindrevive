package com.raincoatmouse.musicmind

import com.raincoatmouse.musicmind.domain.model.VinylPlayerState
import com.raincoatmouse.musicmind.feature.player.formatTimestamp
import org.junit.Assert.assertEquals
import org.junit.Test

class VinylPlayerStateTest {

    @Test
    fun progressClampsSafely() {
        assertEquals(0f, VinylPlayerState(positionMs = 1000L, durationMs = 0L).progress, 0.001f)
        assertEquals(0.5f, VinylPlayerState(positionMs = 30_000L, durationMs = 60_000L).progress, 0.001f)
        assertEquals(1f, VinylPlayerState(positionMs = 90_000L, durationMs = 60_000L).progress, 0.001f)
    }

    @Test
    fun formatsTimestampsCleanly() {
        assertEquals("00:00", formatTimestamp(-500L))
        assertEquals("02:14", formatTimestamp(134_000L))
        assertEquals("09:22", formatTimestamp(562_000L))
    }
}
