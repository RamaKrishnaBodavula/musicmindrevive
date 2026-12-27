package com.raincoatmouse.musicmind.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import com.raincoatmouse.musicmind.domain.model.ThemeMode

private val VinylDarkColorScheme = darkColorScheme(
    primary = VinylAmber,
    onPrimary = VinylOnAmber,
    secondary = VinylOnSurfaceVariant,
    background = VinylBackground,
    onBackground = VinylOnBackground,
    surface = VinylSurface,
    onSurface = VinylOnBackground,
    surfaceVariant = VinylSurfaceVariant,
    onSurfaceVariant = VinylOnSurfaceVariant,
    outline = VinylOutline,
)

private val EditorialLightColorScheme = lightColorScheme(
    primary = PaperAccent,
    onPrimary = PaperOnAccent,
    secondary = PaperInkMuted,
    background = PaperBackground,
    onBackground = PaperInk,
    surface = PaperSurface,
    onSurface = PaperInk,
    surfaceVariant = PaperSurfaceVariant,
    onSurfaceVariant = PaperInkMuted,
    outline = PaperOutline,
)

@Composable
fun MusicMindTheme(
    themeMode: ThemeMode = ThemeMode.DARK_VINYL,
    content: @Composable () -> Unit,
) {
    val useDark = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.DARK_VINYL -> true
        ThemeMode.LIGHT_EDITORIAL -> false
    }

    MaterialTheme(
        colorScheme = if (useDark) VinylDarkColorScheme else EditorialLightColorScheme,
        typography = MusicMindTypography,
        content = content,
    )
}
