package com.raincoatmouse.musicmind.domain.model

enum class EraFilter(val label: String) {
    ANY("Any era"),
    PRE_1980("Before 1980"),
    EIGHTIES_NINETIES("1980–1999"),
    TWO_THOUSANDS("2000–2009"),
    TWENTY_TENS_PLUS("2010+"),
    ;

    fun matches(year: Int): Boolean =
        when (this) {
            ANY -> true
            PRE_1980 -> year < 1980
            EIGHTIES_NINETIES -> year in 1980..1999
            TWO_THOUSANDS -> year in 2000..2009
            TWENTY_TENS_PLUS -> year >= 2010
        }
}

/**
 * Quiet, deterministic crate builder: selects albums from the curated catalog
 * matching the listener's chosen mood tag, era, and target crate size.
 */
object CrateBuilder {
    fun availableTags(
        catalog: List<SeedAlbum>,
        maxTags: Int = 10,
    ): List<String> =
        catalog
            .flatMap { it.tags }
            .groupingBy { it.lowercase() }
            .eachCount()
            .entries
            .sortedByDescending { it.value }
            .take(maxTags)
            .map { it.key }

    fun matchingAlbums(
        catalog: List<SeedAlbum>,
        tag: String?,
        era: EraFilter,
    ): List<SeedAlbum> =
        catalog.filter { album ->
            val eraOk = era.matches(album.year)
            val tagOk = tag.isNullOrBlank() || album.tags.any { it.equals(tag, ignoreCase = true) }
            eraOk && tagOk
        }

    fun buildCrate(
        catalog: List<SeedAlbum>,
        tag: String?,
        era: EraFilter,
        size: Int,
    ): List<SeedAlbum> {
        val matches = matchingAlbums(catalog, tag, era)
        if (matches.size >= size) return matches.shuffled().take(size)
        return matches.shuffled()
    }

    fun suggestName(
        tag: String?,
        era: EraFilter,
    ): String {
        val tagPart =
            tag?.replace("-", " ")
                ?.replaceFirstChar { it.uppercase() }
        val eraPart = if (era == EraFilter.ANY) null else era.label
        return listOfNotNull(tagPart, eraPart)
            .joinToString(" · ")
            .ifBlank { "Curated Mix" }
    }
}
