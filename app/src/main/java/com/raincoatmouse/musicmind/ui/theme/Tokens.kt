package com.raincoatmouse.musicmind.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Centralized 4dp/8dp spatial scale, corner radii, and touch-target ergonomics.
 * Avoid hardcoded dp literals inside feature screens.
 */
@Immutable
data class MusicMindSpacing(
    val xxs: Dp = 4.dp,
    val xs: Dp = 8.dp,
    val sm: Dp = 12.dp,
    val md: Dp = 16.dp,
    val lg: Dp = 20.dp,
    val xl: Dp = 24.dp,
    val xxl: Dp = 32.dp,
)

@Immutable
data class MusicMindRadius(
    val control: Dp = 14.dp,
    val card: Dp = 16.dp,
    val coverHero: Dp = 20.dp,
    val pill: Dp = 999.dp,
)

@Immutable
data class MusicMindTouch(
    val min: Dp = 48.dp,
    val listRowMin: Dp = 56.dp,
    val primaryButtonHeight: Dp = 50.dp,
    val gap: Dp = 8.dp,
)

val LocalMusicMindSpacing = staticCompositionLocalOf { MusicMindSpacing() }
val LocalMusicMindRadius = staticCompositionLocalOf { MusicMindRadius() }
val LocalMusicMindTouch = staticCompositionLocalOf { MusicMindTouch() }
