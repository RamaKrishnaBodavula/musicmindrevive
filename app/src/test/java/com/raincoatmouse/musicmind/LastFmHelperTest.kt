package com.raincoatmouse.musicmind

import com.raincoatmouse.musicmind.core.network.cleanLastFmSummary
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LastFmHelperTest {
    @Test
    fun `cleanLastFmSummary strips html tags and Read more footer`() {
        val raw =
            "Kid A is the fourth studio album by <b>Radiohead</b>. " +
                "<a href=\"https://www.last.fm/music/Radiohead/Kid+A\">Read more on Last.fm</a>."
        assertEquals(
            "Kid A is the fourth studio album by Radiohead.",
            cleanLastFmSummary(raw),
        )
    }

    @Test
    fun `cleanLastFmSummary decodes common html entities and collapses whitespace`() {
        val raw = "Rock &amp; roll&#39;s   &quot;classic&quot;\n  era."
        assertEquals(
            "Rock & roll's \"classic\" era.",
            cleanLastFmSummary(raw),
        )
    }

    @Test
    fun `cleanLastFmSummary returns null for blank or footer-only input`() {
        assertNull(cleanLastFmSummary(null))
        assertNull(cleanLastFmSummary("   "))
        assertNull(cleanLastFmSummary("<a href=\"https://www.last.fm\">Read more on Last.fm</a>"))
    }
}
