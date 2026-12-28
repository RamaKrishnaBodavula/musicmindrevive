package com.raincoatmouse.musicmind.ui.livingcovers

/**
 * Curated atmosphere scenes for Living Covers.
 * Only explicitly tagged catalog albums receive a scene; untagged or local albums
 * receive Palette-extracted colors only (never guessed).
 */
enum class CoverScene(
    val tag: String,
) {
    GRAIN("grain"),
    NIGHT("night"),
    SNOW("snow"),
    WATER("water"),
    LIGHT("light"),
    PAINT("paint"),
    ROAD("road"),
    CLOUDS("clouds"),
    RAIN("rain"),
    SUNSET("sunset"),
    CITY("city"),
    FOREST("forest"),
    FIRE("fire"),
    PAPER("paper"),
    MONO("mono"),
    ;

    companion object {
        fun fromTag(raw: String?): CoverScene? {
            if (raw.isNullOrBlank()) return null
            val normalized = raw.trim().lowercase()
            return entries.firstOrNull { it.tag == normalized }
        }
    }
}
