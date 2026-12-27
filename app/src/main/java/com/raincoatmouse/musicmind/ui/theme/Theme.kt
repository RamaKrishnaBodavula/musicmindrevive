package com.raincoatmouse.musicmind.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import com.raincoatmouse.musicmind.domain.model.ThemeMode

private val VinylDarkColorScheme = darkColorScheme(
    primary = VinylPrimary,
    onPrimary = VinylOnPrimary,
    primaryContainer = VinylPrimaryContainer,
    onPrimaryContainer = VinylOnPrimaryContainer,
    secondary = VinylOnSurfaceVariant,
    background = VinylBackground,
    onBackground = VinylOnBackground,
    surface = VinylSurface,
    onSurface = VinylOnSurface,
    surfaceVariant = VinylSurfaceVariant,
    onSurfaceVariant = VinylOnSurfaceVariant,
    outline = VinylOutline,
    outlineVariant = VinylOutlineVariant,
    error = VinylError,
    onError = VinylOnError,
)

private val EditorialLightColorScheme = lightColorScheme(
    primary = PaperPrimary,
    onPrimary = PaperOnPrimary,
    primaryContainer = PaperPrimaryContainer,
    onPrimaryContainer = PaperOnPrimaryContainer,
    secondary = PaperOnSurfaceVariant,
    background = PaperBackground,
    onBackground = PaperOnBackground,
    surface = PaperSurface,
    onSurface = PaperOnSurface,
    surfaceVariant = PaperSurfaceVariant,
    onSurfaceVariant = PaperOnSurfaceVariant,
    outline = PaperOutline,
    outlineVariant = PaperOutlineVariant,
    error = PaperError,
    onError = PaperOnError,
)

object MusicMindTheme {
    val spacing: MusicMindSpacing
        @Composable
        @ReadOnlyComposable
        get() = LocalMusicMindSpacing.current

    val radius: MusicMindRadius
        @Composable
        @ReadOnlyComposable
        get() = LocalMusicMindRadius.current

    val touch: MusicMindTouch
        @Composable
        @ReadOnlyComposable
        get() = LocalMusicMindTouch.current
}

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

    CompositionLocalProvider(
        LocalMusicMindSpacing provides MusicMindSpacing(),
        LocalMusicMindRadius provides MusicMindRadius(),
        LocalMusicMindTouch provides MusicMindTouch(),
    ) {
        MaterialTheme(
            colorScheme = if (useDark) VinylDarkColorScheme else EditorialLightColorScheme,
            typography = MusicMindTypography,
            content = content,
        )
    }
}
