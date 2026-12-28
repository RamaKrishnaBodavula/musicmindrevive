package com.raincoatmouse.musicmind

import com.raincoatmouse.musicmind.domain.model.SeedCatalog
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SeedCatalogParsingTest {
    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun parsesSeedCatalogJsonCorrectly() {
        val sampleJson =
            """
            {
              "version": 1,
              "updatedAt": "2026-12-27",
              "albums": [
                {
                  "id": "8e8a594f-f585-38c7-a809-8499f77e1b2d",
                  "title": "Kind of Blue",
                  "artist": "Miles Davis",
                  "year": 1959,
                  "tags": ["jazz", "modal-jazz"],
                  "curatorNote": "Unrushed and spacious."
                }
              ]
            }
            """.trimIndent()

        val catalog = json.decodeFromString<SeedCatalog>(sampleJson)

        assertEquals(1, catalog.version)
        assertEquals(1, catalog.albums.size)
        assertEquals("Kind of Blue", catalog.albums.first().title)
        assertTrue(catalog.albums.first().tags.contains("jazz"))
    }
}
