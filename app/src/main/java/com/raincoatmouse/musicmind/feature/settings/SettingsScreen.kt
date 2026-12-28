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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.raincoatmouse.musicmind.core.firebase.AuthState
import com.raincoatmouse.musicmind.core.firebase.SyncState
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
    authState: AuthState = AuthState(),
    syncState: SyncState = SyncState(),
    onSignInAnonymously: () -> Unit = {},
    onSignInWithEmail: (String, String) -> Unit = { _, _ -> },
    onCreateAccountWithEmail: (String, String) -> Unit = { _, _ -> },
    onSignOut: () -> Unit = {},
    onClearAuthError: () -> Unit = {},
    onSyncLists: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val spacing = MusicMindTheme.spacing
    val touch = MusicMindTheme.touch
    val chipColors =
        FilterChipDefaults.filterChipColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
            labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
            selectedContainerColor = MaterialTheme.colorScheme.primary,
            selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
        )
    val chipBorder =
        FilterChipDefaults.filterChipBorder(
            enabled = true,
            selected = false,
            borderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
            selectedBorderColor = MaterialTheme.colorScheme.primary,
        )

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
                        colors = chipColors,
                        border = chipBorder,
                        modifier = Modifier.heightIn(min = touch.min),
                    )
                    FilterChip(
                        selected = preferences.themeMode == ThemeMode.LIGHT_EDITORIAL,
                        onClick = { onThemeModeChange(ThemeMode.LIGHT_EDITORIAL) },
                        label = { Text("Gallery Light") },
                        colors = chipColors,
                        border = chipBorder,
                        modifier = Modifier.heightIn(min = touch.min),
                    )
                    FilterChip(
                        selected = preferences.themeMode == ThemeMode.SYSTEM,
                        onClick = { onThemeModeChange(ThemeMode.SYSTEM) },
                        label = { Text("System") },
                        colors = chipColors,
                        border = chipBorder,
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
                            colors = chipColors,
                            border = chipBorder,
                            modifier = Modifier.heightIn(min = touch.min),
                        )
                    }
                }
            }
        }

        AccountCard(
            authState = authState,
            syncState = syncState,
            onSignInAnonymously = onSignInAnonymously,
            onSignInWithEmail = onSignInWithEmail,
            onCreateAccountWithEmail = onCreateAccountWithEmail,
            onSignOut = onSignOut,
            onClearError = onClearAuthError,
            onSyncLists = onSyncLists,
        )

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
private fun AccountCard(
    authState: AuthState,
    syncState: SyncState,
    onSignInAnonymously: () -> Unit,
    onSignInWithEmail: (String, String) -> Unit,
    onCreateAccountWithEmail: (String, String) -> Unit,
    onSignOut: () -> Unit,
    onClearError: () -> Unit,
    onSyncLists: () -> Unit,
) {
    val spacing = MusicMindTheme.spacing
    val touch = MusicMindTheme.touch
    var showEmailForm by remember { mutableStateOf(false) }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }

    GlassPanel(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(spacing.md),
            verticalArrangement = Arrangement.spacedBy(spacing.sm),
        ) {
            Text(
                text = "Account",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            when {
                !authState.isConfigured -> {
                    Text(
                        text = "Cloud sign-in is not configured in this build.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                authState.isSignedIn -> {
                    Text(
                        text =
                            if (authState.isAnonymous) {
                                "Signed in as guest (${authState.userId?.take(8).orEmpty()})"
                            } else {
                                authState.email ?: "Signed in"
                            },
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text =
                            when {
                                syncState.isSyncing -> "Syncing your lists..."
                                !syncState.statusMessage.isNullOrBlank() -> syncState.statusMessage
                                else -> "Ready to back up your custom lists to the cloud."
                            },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (!syncState.errorMessage.isNullOrBlank()) {
                        Text(
                            text = syncState.errorMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(spacing.xs),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Button(
                            onClick = onSyncLists,
                            enabled = !syncState.isSyncing && !authState.isBusy,
                            modifier = Modifier.heightIn(min = touch.min),
                        ) {
                            Text(if (syncState.isSyncing) "Syncing..." else "Sync lists now")
                        }
                        OutlinedButton(
                            onClick = onSignOut,
                            enabled = !authState.isBusy && !syncState.isSyncing,
                            modifier = Modifier.heightIn(min = touch.min),
                        ) {
                            Text("Sign out")
                        }
                    }
                }

                else -> {
                    Text(
                        text = "Optional — sign in later for cloud sync and Vinyl Cafe rooms.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (showEmailForm) {
                        OutlinedTextField(
                            value = email,
                            onValueChange = {
                                email = it
                                onClearError()
                            },
                            label = { Text("Email") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        OutlinedTextField(
                            value = password,
                            onValueChange = {
                                password = it
                                onClearError()
                            },
                            label = { Text("Password (min 6 chars)") },
                            singleLine = true,
                            visualTransformation = PasswordVisualTransformation(),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(spacing.xs),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Button(
                                onClick = { onSignInWithEmail(email, password) },
                                enabled = !authState.isBusy,
                                modifier = Modifier.heightIn(min = touch.min),
                            ) {
                                Text("Sign in")
                            }
                            OutlinedButton(
                                onClick = { onCreateAccountWithEmail(email, password) },
                                enabled = !authState.isBusy,
                                modifier = Modifier.heightIn(min = touch.min),
                            ) {
                                Text("Create")
                            }
                            TextButton(
                                onClick = {
                                    showEmailForm = false
                                    onClearError()
                                },
                                modifier = Modifier.heightIn(min = touch.min),
                            ) {
                                Text("Cancel")
                            }
                        }
                    } else {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(spacing.xs),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Button(
                                onClick = onSignInAnonymously,
                                enabled = !authState.isBusy,
                                modifier = Modifier.heightIn(min = touch.min),
                            ) {
                                if (authState.isBusy) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp,
                                        color = MaterialTheme.colorScheme.onPrimary,
                                    )
                                } else {
                                    Text("Continue as guest")
                                }
                            }
                            OutlinedButton(
                                onClick = { showEmailForm = true },
                                enabled = !authState.isBusy,
                                modifier = Modifier.heightIn(min = touch.min),
                            ) {
                                Text("Email sign-in")
                            }
                        }
                    }

                    if (!authState.errorMessage.isNullOrBlank()) {
                        Text(
                            text = authState.errorMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            }
        }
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
            colors =
                SwitchDefaults.colors(
                    checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                    checkedTrackColor = MaterialTheme.colorScheme.primary,
                    uncheckedThumbColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    uncheckedTrackColor = MaterialTheme.colorScheme.surfaceVariant,
                    uncheckedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f),
                ),
        )
    }
}
