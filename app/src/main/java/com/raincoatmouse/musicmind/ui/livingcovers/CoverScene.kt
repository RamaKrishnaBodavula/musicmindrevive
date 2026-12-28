package com.raincoatmouse.musicmind.ui.livingcovers

/**
 * Curated atmosphere scenes for Living Covers.
 * Only explicitly tagged catalog albums receive a scene; untagged or local albums
 * receive Palette-extracted colors only (never guessed).
 */
enum class CoverScene(
    val tag: String,
) {
    NIGHT("night"),
    SNOW("snow"),
    WATER("water"),
    LIGHT("light"),
    PAINT("paint"),
    ROAD("road"),
    GRAIN("grain"),
    ;

    companion object {
        fun fromTag(raw: String?): CoverScene? {
            if (raw.isNullOrBlank()) return null
            val normalized = raw.trim().lowercase()
            return entries.firstOrNull { it.tag == normalized }
        }
    }
}
