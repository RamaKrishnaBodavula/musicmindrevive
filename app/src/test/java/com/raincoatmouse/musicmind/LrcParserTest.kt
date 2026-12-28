package com.raincoatmouse.musicmind

import com.raincoatmouse.musicmind.core.common.LrcParser
import org.junit.Assert.assertEquals
import org.junit.Test

class LrcParserTest {
    @Test
    fun parsesTimestampsAndFindsActiveLine() {
        val raw =
            """
            [00:10.50] First line
            [00:25.00] Second line
            [01:02.125] Third line
            """.trimIndent()

        val lines = LrcParser.parse(raw)
        assertEquals(3, lines.size)
        assertEquals(10_500L, lines[0].timestampMs)
        assertEquals("First line", lines[0].text)
        assertEquals(62_125L, lines[2].timestampMs)

        assertEquals(-1, LrcParser.activeLineIndex(lines, 5_000L))
        assertEquals(0, LrcParser.activeLineIndex(lines, 11_000L))
        assertEquals(1, LrcParser.activeLineIndex(lines, 30_000L))
        assertEquals(2, LrcParser.activeLineIndex(lines, 70_000L))
    }
}
