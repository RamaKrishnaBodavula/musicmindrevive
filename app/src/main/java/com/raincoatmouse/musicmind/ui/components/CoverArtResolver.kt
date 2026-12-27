package com.raincoatmouse.musicmind.ui.components

import androidx.annotation.DrawableRes
import com.raincoatmouse.musicmind.R

/**
 * Deterministic fallback mapper to bundled photographic covers until live Cover Art Archive
 * URLs are fetched via Coil. Ensures the app feels visually rich from the very first frame.
 */
@DrawableRes
fun localCoverResForAlbum(albumId: String, tags: List<String> = emptyList()): Int {
    val lowered = tags.map { it.lowercase() }
    return when {
        lowered.any { it.contains("jazz") || it.contains("soul") || it.contains("funk") } ->
            R.drawable.cover_midnight_jazz
        lowered.any { it.contains("folk") || it.contains("acoustic") || it.contains("intimate") } ->
            R.drawable.cover_coastal_folk
        lowered.any { it.contains("rock") || it.contains("indie") || it.contains("dream") || it.contains("ambient") || it.contains("alternative") } ->
            R.drawable.cover_warm_indie
        else -> {
            when (kotlin.math.abs(albumId.hashCode()) % 3) {
                0 -> R.drawable.cover_midnight_jazz
                1 -> R.drawable.cover_warm_indie
                else -> R.drawable.cover_coastal_folk
            }
        }
    }
}
