package com.raincoatmouse.musicmind.feature.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.raincoatmouse.musicmind.domain.model.ThemeMode
import com.raincoatmouse.musicmind.domain.model.UserPreferences
import com.raincoatmouse.musicmind.ui.components.EditorialDivider
import com.raincoatmouse.musicmind.ui.components.GlassPanel
import com.raincoatmouse.musicmind.ui.theme.MusicMindTheme

@Composable
fun SettingsScreen(
    preferences: UserPreferences,
    onThemeModeChange: (ThemeMode) -> Unit,
    onPreferredStreamingChange: (com.raincoatmouse.musicmind.domain.model.StreamingPlatform) -> Unit,
    onDynamicTintChange: (Boolean) -> Unit,
    onVinylCrackleChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = MusicMindTheme.spacing
    val touch = MusicMindTheme.touch

    Column(
        modifier =
            modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = spacing.lg)
                .padding(top = spacing.lg, bottom = spacing.xl),
        verticalArrangement = Arrangement.spacedBy(spacing.md),
    ) {
        Text(
            text = "Settings",
            style = MaterialTheme.typography.displaySmall,
            color = MaterialTheme.colorScheme.onBackground,
        )

        GlassPanel(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(spacing.md),
                verticalArrangement = Arrangement.spacedBy(spacing.sm),
            ) {
                Text(
                    text = "Appearance",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(spacing.xs),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    FilterChip(
                        selected = preferences.themeMode == ThemeMode.DARK_VINYL,
                        onClick = { onThemeModeChange(ThemeMode.DARK_VINYL) },
                        label = { Text("Obsidian") },
                        modifier = Modifier.heightIn(min = touch.min),
                    )
                    FilterChip(
                        selected = preferences.themeMode == ThemeMode.LIGHT_EDITORIAL,
                        onClick = { onThemeModeChange(ThemeMode.LIGHT_EDITORIAL) },
                        label = { Text("Gallery Light") },
                        modifier = Modifier.heightIn(min = touch.min),
                    )
                    FilterChip(
                        selected = preferences.themeMode == ThemeMode.SYSTEM,
                        onClick = { onThemeModeChange(ThemeMode.SYSTEM) },
                        label = { Text("System") },
                        modifier = Modifier.heightIn(min = touch.min),
                    )
                }
            }
        }

        GlassPanel(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(horizontal = spacing.md)) {
                SettingsToggleRow(
                    title = "Atmospheric blur",
                    subtitle = "Soft color wash from album art.",
                    checked = preferences.dynamicArtworkTintEnabled,
                    onCheckedChange = onDynamicTintChange,
                )
                EditorialDivider()
                SettingsToggleRow(
                    title = "Vinyl crackle",
                    subtitle = "Warm surface texture in the local player.",
                    checked = preferences.vinylCrackleEnabled,
                    onCheckedChange = onVinylCrackleChange,
                )
            }
        }

        GlassPanel(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(spacing.md),
                verticalArrangement = Arrangement.spacedBy(spacing.sm),
            ) {
                Text(
                    text = "Streaming redirect",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                @OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
                androidx.compose.foundation.layout.FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(spacing.xs),
                    verticalArrangement = Arrangement.spacedBy(spacing.xs),
                ) {
                    listOf(
                        com.raincoatmouse.musicmind.domain.model.StreamingPlatform.ASK,
                        com.raincoatmouse.musicmind.domain.model.StreamingPlatform.SPOTIFY,
                        com.raincoatmouse.musicmind.domain.model.StreamingPlatform.APPLE_MUSIC,
                        com.raincoatmouse.musicmind.domain.model.StreamingPlatform.YOUTUBE_MUSIC,
                        com.raincoatmouse.musicmind.domain.model.StreamingPlatform.TIDAL,
                    ).forEach { platform ->
                        FilterChip(
                            selected = preferences.preferredStreamingPlatform == platform,
                            onClick = { onPreferredStreamingChange(platform) },
                            label = {
                                Text(com.raincoatmouse.musicmind.core.network.StreamingLinkResolver.displayName(platform))
                            },
                            modifier = Modifier.heightIn(min = touch.min),
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(spacing.xs))
        Text(
            text = "Music Mind · v${com.raincoatmouse.musicmind.BuildConfig.VERSION_NAME}",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = spacing.xxs),
        )
    }
}

@Composable
private fun SettingsToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    val spacing = MusicMindTheme.spacing
    val touch = MusicMindTheme.touch

    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(min = touch.listRowMin)
                .clickable { onCheckedChange(!checked) }
                .padding(vertical = spacing.sm),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            modifier =
                Modifier
                    .weight(1f)
                    .padding(end = spacing.md),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
        )
    }
}
