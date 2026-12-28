package com.raincoatmouse.musicmind.ui.livingcovers

import android.graphics.Bitmap
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.toArgb
import androidx.palette.graphics.Palette

/**
 * Contrast-checked color palette extracted from an album cover bitmap.
 * Both [onSurface] and [onSurfaceMuted] are guaranteed to achieve at least
 * 4.5:1 WCAG contrast against [base] (including pale/light covers).
 */
data class LivingPalette(
    val base: Color,
    val glowPrimary: Color,
    val glowSecondary: Color,
    val accent: Color,
    val onSurface: Color,
    val onSurfaceMuted: Color,
    val scrimColor: Color,
    val isLight: Boolean,
) {
    companion object {
        private const val MIN_TEXT_CONTRAST = 4.5
        private val cache = mutableMapOf<String, LivingPalette>()

        fun defaultFor(isDark: Boolean): LivingPalette =
            if (isDark) {
                LivingPalette(
                    base = Color(0xFF0A0A0C),
                    glowPrimary = Color(0xFF1F3B5B),
                    glowSecondary = Color(0xFF3E2D52),
                    accent = Color(0xFF8AB4F8),
                    onSurface = Color(0xFFF5F5F7),
                    onSurfaceMuted = Color(0xFFC2C6D1),
                    scrimColor = Color(0xFF0A0A0C),
                    isLight = false,
                )
            } else {
                LivingPalette(
                    base = Color(0xFFF5F4F1),
                    glowPrimary = Color(0xFFD8DEE9),
                    glowSecondary = Color(0xFFE5DDD3),
                    accent = Color(0xFF2D4356),
                    onSurface = Color(0xFF141518),
                    onSurfaceMuted = Color(0xFF434852),
                    scrimColor = Color(0xFFF5F4F1),
                    isLight = true,
                )
            }

        fun extract(
            cacheKey: String?,
            bitmap: Bitmap?,
            fallbackIsDark: Boolean,
        ): LivingPalette {
            if (bitmap == null) return defaultFor(fallbackIsDark)
            if (cacheKey != null) {
                cache[cacheKey]?.let { return it }
            }

            val p = runCatching { Palette.from(bitmap).maximumColorCount(16).generate() }.getOrNull()
            val fallbackBase = if (fallbackIsDark) 0xFF10151C.toInt() else 0xFFEAECEF.toInt()

            val dominant = Color(p?.getDominantColor(fallbackBase) ?: fallbackBase)
            val vibrant = Color(p?.getVibrantColor(p.getMutedColor(dominant.toArgb())) ?: dominant.toArgb())
            val muted = Color(p?.getMutedColor(p.getLightMutedColor(dominant.toArgb())) ?: dominant.toArgb())
            val darkMuted = Color(p?.getDarkMutedColor(p.getDarkVibrantColor(0xFF10151C.toInt())) ?: 0xFF10151C.toInt())

            val base =
                if (fallbackIsDark) {
                    lerp(darkMuted, Color(0xFF090B0E), 0.45f)
                } else {
                    lerp(muted, Color(0xFFF4F5F7), 0.55f)
                }

            val isLight = calculateLuminance(base) > 0.42
            val onSurface = ensureContrast(base = base, preferred = if (isLight) Color(0xFF121316) else Color(0xFFF5F7FA))
            val onSurfaceMuted =
                ensureContrast(
                    base = base,
                    preferred = if (isLight) Color(0xFF3E4450) else Color(0xFFC0C7D4),
                )

            val built =
                LivingPalette(
                    base = base,
                    glowPrimary = vibrant,
                    glowSecondary = muted,
                    accent = ensureContrast(base = base, preferred = lerp(vibrant, onSurface, 0.35f)),
                    onSurface = onSurface,
                    onSurfaceMuted = onSurfaceMuted,
                    scrimColor = base,
                    isLight = isLight,
                )

            if (cacheKey != null) {
                cache[cacheKey] = built
            }
            return built
        }

        fun calculateLuminance(color: Color): Double {
            fun linear(c: Float): Double {
                val v = c.toDouble().coerceIn(0.0, 1.0)
                return if (v <= 0.03928) v / 12.92 else Math.pow((v + 0.055) / 1.055, 2.4)
            }
            return 0.2126 * linear(color.red) + 0.7152 * linear(color.green) + 0.0722 * linear(color.blue)
        }

        fun calculateContrast(
            fg: Color,
            bg: Color,
        ): Double {
            val l1 = calculateLuminance(fg)
            val l2 = calculateLuminance(bg)
            return (maxOf(l1, l2) + 0.05) / (minOf(l1, l2) + 0.05)
        }

        /**
         * Nudge [preferred] toward pure black or white until WCAG contrast against [base]
         * reaches at least [minRatio] (default 4.5:1).
         */
        fun ensureContrast(
            base: Color,
            preferred: Color,
            minRatio: Double = MIN_TEXT_CONTRAST,
        ): Color {
            if (calculateContrast(preferred, base) >= minRatio) {
                return preferred
            }
            val darkTarget = Color(0xFF0B0C0E)
            val lightTarget = Color(0xFFFAFAFC)
            val target =
                if (calculateContrast(darkTarget, base) >= calculateContrast(lightTarget, base)) {
                    darkTarget
                } else {
                    lightTarget
                }

            var step = 0.1f
            while (step <= 1.0f) {
                val candidate = lerp(preferred, target, step)
                if (calculateContrast(candidate, base) >= minRatio) {
                    return candidate
                }
                step += 0.1f
            }
            return target
        }
    }
}
