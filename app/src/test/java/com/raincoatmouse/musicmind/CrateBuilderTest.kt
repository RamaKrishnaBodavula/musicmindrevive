package com.raincoatmouse.musicmind

import com.raincoatmouse.musicmind.domain.model.CrateBuilder
import com.raincoatmouse.musicmind.domain.model.EraFilter
import com.raincoatmouse.musicmind.domain.model.SeedAlbum
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CrateBuilderTest {
    private val sampleCatalog =
        listOf(
            SeedAlbum("1", "Kind of Blue", "Miles Davis", 1959, listOf("jazz", "late-night")),
            SeedAlbum("2", "Loveless", "My Bloody Valentine", 1991, listOf("shoegaze", "lush")),
            SeedAlbum("3", "Souvlaki", "Slowdive", 1993, listOf("shoegaze", "late-night")),
            SeedAlbum("4", "Blonde", "Frank Ocean", 2016, listOf("rnb", "late-night")),
        )

    @Test
    fun filtersByTagAndEra() {
        val result = CrateBuilder.matchingAlbums(sampleCatalog, tag = "late-night", era = EraFilter.EIGHTIES_NINETIES)
        assertEquals(1, result.size)
        assertEquals("Souvlaki", result.first().title)
    }

    @Test
    fun respectsCrateSizeLimit() {
        val crate = CrateBuilder.buildCrate(sampleCatalog, tag = "late-night", era = EraFilter.ANY, size = 2)
        assertEquals(2, crate.size)
        assertTrue(crate.all { "late-night" in it.tags })
    }

    @Test
    fun suggestsReadableName() {
        assertEquals("Late night · 1980–1999", CrateBuilder.suggestName("late-night", EraFilter.EIGHTIES_NINETIES))
        assertEquals("Curated Mix", CrateBuilder.suggestName(null, EraFilter.ANY))
    }
}
