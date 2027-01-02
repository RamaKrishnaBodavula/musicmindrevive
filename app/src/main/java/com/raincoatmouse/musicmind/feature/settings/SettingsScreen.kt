package com.raincoatmouse.musicmind.feature.settings

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.raincoatmouse.musicmind.BuildConfig
import com.raincoatmouse.musicmind.core.firebase.AuthState
import com.raincoatmouse.musicmind.core.firebase.SyncState
import com.raincoatmouse.musicmind.core.network.StreamingLinkResolver
import com.raincoatmouse.musicmind.domain.model.StreamingPlatform
import com.raincoatmouse.musicmind.domain.model.ThemeMode
import com.raincoatmouse.musicmind.domain.model.UserPreferences
import com.raincoatmouse.musicmind.ui.components.EditorialDivider
import com.raincoatmouse.musicmind.ui.theme.MusicMindTheme

@Composable
fun SettingsScreen(
    preferences: UserPreferences,
    onThemeModeChange: (ThemeMode) -> Unit,
    onPreferredStreamingChange: (StreamingPlatform) -> Unit,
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
    var showThemePicker by remember { mutableStateOf(false) }
    var showStreamingPicker by remember { mutableStateOf(false) }

    val themeLabel =
        when (preferences.themeMode) {
            ThemeMode.DARK_VINYL -> "Obsidian"
            ThemeMode.LIGHT_EDITORIAL -> "Gallery Light"
            ThemeMode.SYSTEM -> "System"
        }
    val streamingLabel = StreamingLinkResolver.displayName(preferences.preferredStreamingPlatform)

    Box(
        modifier =
            modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background),
    ) {
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = spacing.lg)
                    .padding(top = spacing.lg, bottom = spacing.xxl),
        ) {
            Text(
                text = "Settings",
                style = MaterialTheme.typography.displaySmall,
                color = MaterialTheme.colorScheme.onBackground,
            )

            Spacer(modifier = Modifier.height(spacing.md))

            SettingsNavRow(
                title = "Appearance",
                subtitle = themeLabel,
                onClick = { showThemePicker = true },
            )
            EditorialDivider()

            SettingsNavRow(
                title = "Streaming service",
                subtitle = streamingLabel,
                onClick = { showStreamingPicker = true },
            )
            EditorialDivider()

            SettingsToggleRow(
                title = "Atmospheric blur",
                subtitle = "Soft color wash from album art",
                checked = preferences.dynamicArtworkTintEnabled,
                onCheckedChange = onDynamicTintChange,
            )
            EditorialDivider()

            SettingsToggleRow(
                title = "Vinyl crackle",
                subtitle = "Surface texture in the local player",
                checked = preferences.vinylCrackleEnabled,
                onCheckedChange = onVinylCrackleChange,
            )
            EditorialDivider()

            Spacer(modifier = Modifier.height(spacing.xl))

            AccountSection(
                authState = authState,
                syncState = syncState,
                onSignInAnonymously = onSignInAnonymously,
                onSignInWithEmail = onSignInWithEmail,
                onCreateAccountWithEmail = onCreateAccountWithEmail,
                onSignOut = onSignOut,
                onClearError = onClearAuthError,
                onSyncLists = onSyncLists,
            )

            Spacer(modifier = Modifier.height(spacing.xxl))

            Text(
                text = "Music Mind · v${BuildConfig.VERSION_NAME}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        if (showThemePicker) {
            SettingsChoiceSheet(
                title = "Appearance",
                options =
                    listOf(
                        ThemeMode.DARK_VINYL to "Obsidian",
                        ThemeMode.LIGHT_EDITORIAL to "Gallery Light",
                        ThemeMode.SYSTEM to "System",
                    ),
                selected = preferences.themeMode,
                onSelect = { mode ->
                    onThemeModeChange(mode)
                    showThemePicker = false
                },
                onDismiss = { showThemePicker = false },
            )
        }

        if (showStreamingPicker) {
            val platforms =
                listOf(
                    StreamingPlatform.ASK,
                    StreamingPlatform.SPOTIFY,
                    StreamingPlatform.APPLE_MUSIC,
                    StreamingPlatform.YOUTUBE_MUSIC,
                    StreamingPlatform.TIDAL,
                )
            SettingsChoiceSheet(
                title = "Streaming service",
                options = platforms.map { it to StreamingLinkResolver.displayName(it) },
                selected = preferences.preferredStreamingPlatform,
                onSelect = { platform ->
                    onPreferredStreamingChange(platform)
                    showStreamingPicker = false
                },
                onDismiss = { showStreamingPicker = false },
            )
        }
    }
}

@Composable
private fun AccountSection(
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
    val radius = MusicMindTheme.radius
    val touch = MusicMindTheme.touch
    var showEmailForm by remember { mutableStateOf(false) }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(spacing.xs),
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
                            "Guest"
                        } else {
                            authState.email ?: "Signed in"
                        },
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text =
                        when {
                            syncState.isSyncing -> "Syncing your lists..."
                            !syncState.statusMessage.isNullOrBlank() -> syncState.statusMessage
                            authState.isAnonymous -> "Sign in to keep your lists if you change phones."
                            else -> "Your custom lists are ready to sync to the cloud."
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

                Spacer(modifier = Modifier.height(spacing.xs))

                Button(
                    onClick = onSyncLists,
                    enabled = !syncState.isSyncing && !authState.isBusy,
                    shape = RoundedCornerShape(radius.pill),
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .heightIn(min = touch.primaryButtonHeight),
                ) {
                    Text(
                        text = if (syncState.isSyncing) "Syncing..." else "Sync lists now",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    )
                }

                TextButton(
                    onClick = onSignOut,
                    enabled = !authState.isBusy && !syncState.isSyncing,
                    modifier = Modifier.heightIn(min = touch.min),
                ) {
                    Text(
                        text = "Sign out",
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                }
            }

            else -> {
                Text(
                    text = "Guest",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = "Sign in to keep your lists and join Vinyl Cafe rooms.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                Spacer(modifier = Modifier.height(spacing.xs))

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
                    Spacer(modifier = Modifier.height(spacing.xxs))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(spacing.xs),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Button(
                            onClick = { onSignInWithEmail(email, password) },
                            enabled = !authState.isBusy,
                            shape = RoundedCornerShape(radius.pill),
                            modifier = Modifier.heightIn(min = touch.min),
                        ) {
                            Text("Sign in")
                        }
                        OutlinedButton(
                            onClick = { onCreateAccountWithEmail(email, password) },
                            enabled = !authState.isBusy,
                            shape = RoundedCornerShape(radius.pill),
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
                    Button(
                        onClick = onSignInAnonymously,
                        enabled = !authState.isBusy,
                        shape = RoundedCornerShape(radius.pill),
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .heightIn(min = touch.primaryButtonHeight),
                    ) {
                        if (authState.isBusy) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary,
                            )
                        } else {
                            Text(
                                text = "Continue as guest",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            )
                        }
                    }
                    TextButton(
                        onClick = { showEmailForm = true },
                        enabled = !authState.isBusy,
                        modifier = Modifier.heightIn(min = touch.min),
                    ) {
                        Text(
                            text = "Sign in with email",
                            color = MaterialTheme.colorScheme.onBackground,
                        )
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

@Composable
private fun SettingsNavRow(
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    val spacing = MusicMindTheme.spacing
    val touch = MusicMindTheme.touch
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(min = touch.listRowMin + 8.dp)
                .clickable(onClick = onClick)
                .padding(vertical = spacing.sm),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onBackground,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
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
                .heightIn(min = touch.listRowMin + 8.dp)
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
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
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

@Composable
private fun <T> SettingsChoiceSheet(
    title: String,
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    onDismiss: () -> Unit,
) {
    val spacing = MusicMindTheme.spacing
    val touch = MusicMindTheme.touch
    BackHandler(onBack = onDismiss)

    Box(
        modifier =
            Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.56f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss,
                ),
    ) {
        Surface(
            modifier =
                Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {},
                    ),
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
            color = MaterialTheme.colorScheme.surface,
        ) {
            Column(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = spacing.lg)
                        .padding(top = spacing.sm, bottom = spacing.xl),
            ) {
                Box(
                    modifier =
                        Modifier
                            .align(Alignment.CenterHorizontally)
                            .size(width = 36.dp, height = 4.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)),
                )
                Spacer(modifier = Modifier.height(spacing.md))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(modifier = Modifier.height(spacing.xs))
                options.forEachIndexed { index, (value, label) ->
                    val isSelected = value == selected
                    Row(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .heightIn(min = touch.listRowMin)
                                .clickable { onSelect(value) }
                                .padding(vertical = spacing.xs),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier =
                                Modifier
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .then(
                                        if (isSelected) {
                                            Modifier.background(MaterialTheme.colorScheme.primary)
                                        } else {
                                            Modifier.border(
                                                width = 1.5.dp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                shape = CircleShape,
                                            )
                                        },
                                    ),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(14.dp),
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(spacing.md))
                        Text(
                            text = label,
                            style =
                                MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                ),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    if (index < options.lastIndex) {
                        EditorialDivider()
                    }
                }
            }
        }
    }
}
