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
import com.raincoatmouse.musicmind.ui.theme.MusicMindTheme

@Composable
fun SettingsScreen(
    preferences: UserPreferences,
    onThemeModeChange: (ThemeMode) -> Unit,
    onDynamicTintChange: (Boolean) -> Unit,
    onVinylCrackleChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = MusicMindTheme.spacing
    val touch = MusicMindTheme.touch

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = spacing.lg)
            .padding(top = spacing.md, bottom = spacing.xl),
    ) {
        Text(
            text = "Settings",
            style = MaterialTheme.typography.displaySmall,
            color = MaterialTheme.colorScheme.onBackground,
        )

        Spacer(modifier = Modifier.height(spacing.xl))
        Text(
            text = "Appearance",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Spacer(modifier = Modifier.height(spacing.sm))
        Row(
            horizontalArrangement = Arrangement.spacedBy(spacing.xs),
            modifier = Modifier.fillMaxWidth(),
        ) {
            FilterChip(
                selected = preferences.themeMode == ThemeMode.DARK_VINYL,
                onClick = { onThemeModeChange(ThemeMode.DARK_VINYL) },
                label = { Text("Vinyl Dark") },
                modifier = Modifier.heightIn(min = touch.min),
            )
            FilterChip(
                selected = preferences.themeMode == ThemeMode.LIGHT_EDITORIAL,
                onClick = { onThemeModeChange(ThemeMode.LIGHT_EDITORIAL) },
                label = { Text("Editorial") },
                modifier = Modifier.heightIn(min = touch.min),
            )
            FilterChip(
                selected = preferences.themeMode == ThemeMode.SYSTEM,
                onClick = { onThemeModeChange(ThemeMode.SYSTEM) },
                label = { Text("System") },
                modifier = Modifier.heightIn(min = touch.min),
            )
        }

        Spacer(modifier = Modifier.height(spacing.lg))
        EditorialDivider()
        Spacer(modifier = Modifier.height(spacing.lg))

        Text(
            text = "Experience",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Spacer(modifier = Modifier.height(spacing.xs))

        SettingsToggleRow(
            title = "Artwork tinting",
            subtitle = "Subtly tint backgrounds from cover art.",
            checked = preferences.dynamicArtworkTintEnabled,
            onCheckedChange = onDynamicTintChange,
        )
        EditorialDivider()
        SettingsToggleRow(
            title = "Vinyl crackle",
            subtitle = "Ambient needle texture in the local player.",
            checked = preferences.vinylCrackleEnabled,
            onCheckedChange = onVinylCrackleChange,
        )

        Spacer(modifier = Modifier.height(spacing.lg))
        EditorialDivider()
        Spacer(modifier = Modifier.height(spacing.lg))

        Text(
            text = "About Music Mind",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Spacer(modifier = Modifier.height(spacing.xs))
        Text(
            text = "Human-first album discovery. Version 0.1.0",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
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
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = touch.listRowMin)
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = spacing.sm),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = spacing.md),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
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
