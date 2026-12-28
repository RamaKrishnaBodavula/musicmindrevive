package com.raincoatmouse.musicmind.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import com.raincoatmouse.musicmind.domain.model.ThemeMode

private val ObsidianDarkColorScheme =
    darkColorScheme(
        primary = ObsidianPrimary,
        onPrimary = ObsidianOnPrimary,
        primaryContainer = ObsidianPrimaryContainer,
        onPrimaryContainer = ObsidianOnPrimaryContainer,
        secondary = ObsidianOnSurfaceVariant,
        background = ObsidianBackground,
        onBackground = ObsidianOnBackground,
        surface = ObsidianSurface,
        onSurface = ObsidianOnSurface,
        surfaceVariant = ObsidianSurfaceVariant,
        onSurfaceVariant = ObsidianOnSurfaceVariant,
        outline = ObsidianOutline,
        outlineVariant = ObsidianOutlineVariant,
        error = ObsidianError,
        onError = ObsidianOnError,
    )

private val GalleryLightColorScheme =
    lightColorScheme(
        primary = GalleryPrimary,
        onPrimary = GalleryOnPrimary,
        primaryContainer = GalleryPrimaryContainer,
        onPrimaryContainer = GalleryOnPrimaryContainer,
        secondary = GalleryOnSurfaceVariant,
        background = GalleryBackground,
        onBackground = GalleryOnBackground,
        surface = GallerySurface,
        onSurface = GalleryOnSurface,
        surfaceVariant = GallerySurfaceVariant,
        onSurfaceVariant = GalleryOnSurfaceVariant,
        outline = GalleryOutline,
        outlineVariant = GalleryOutlineVariant,
        error = GalleryError,
        onError = GalleryOnError,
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
    val useDark =
        when (themeMode) {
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
            colorScheme = if (useDark) ObsidianDarkColorScheme else GalleryLightColorScheme,
            typography = MusicMindTypography,
            content = content,
        )
    }
}
