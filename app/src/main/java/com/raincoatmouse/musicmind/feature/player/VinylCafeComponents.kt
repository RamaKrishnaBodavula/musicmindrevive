package com.raincoatmouse.musicmind.feature.player

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.raincoatmouse.musicmind.core.firebase.CafeMessage
import com.raincoatmouse.musicmind.core.firebase.CafeReaction
import com.raincoatmouse.musicmind.core.firebase.CafeRoomState
import com.raincoatmouse.musicmind.core.firebase.VinylCafeHelpers
import com.raincoatmouse.musicmind.ui.theme.MusicMindTheme
import kotlinx.coroutines.delay

/**
 * Quiet single-line live ticker displaying the latest Vinyl Cafe chat message.
 * Tapping opens the full Cafe sheet without covering the spinning vinyl.
 */
@Composable
fun CafeMessageTicker(
    message: CafeMessage?,
    unreadCount: Int,
    onOpenChat: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (message == null) return
    val spacing = MusicMindTheme.spacing
    val radius = MusicMindTheme.radius

    Surface(
        onClick = onOpenChat,
        shape = RoundedCornerShape(radius.pill),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = spacing.md, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(spacing.xs),
        ) {
            if (unreadCount > 0) {
                Box(
                    modifier =
                        Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary),
                )
            }
            Text(
                text = message.from,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
            )
            Text(
                text = message.text,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

/**
 * Subtle floating emoji that drifts softly upward and fades out whenever anyone
 * in the Vinyl Cafe taps a silent reaction (❤️ · 🎵 · ✨ · ☕).
 */
@Composable
fun FloatingCafeReactionOverlay(
    reaction: CafeReaction?,
    modifier: Modifier = Modifier,
) {
    var visibleReaction by remember { mutableStateOf<CafeReaction?>(null) }
    val progress = remember { Animatable(0f) }

    LaunchedEffect(reaction?.id) {
        if (reaction == null) return@LaunchedEffect
        if (System.currentTimeMillis() - reaction.ts > 8_000L) return@LaunchedEffect
        visibleReaction = reaction
        progress.snapTo(0f)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 1_800, easing = FastOutSlowInEasing),
        )
        delay(120)
        visibleReaction = null
    }

    val current = visibleReaction ?: return
    Box(
        modifier = modifier,
        contentAlignment = Alignment.BottomCenter,
    ) {
        Text(
            text = current.type,
            fontSize = 32.sp,
            modifier =
                Modifier.graphicsLayer {
                    translationY = -progress.value * 140.dp.toPx()
                    alpha =
                        when {
                            progress.value < 0.15f -> progress.value / 0.15f
                            progress.value > 0.7f -> (1f - progress.value) / 0.3f
                            else -> 1f
                        }.coerceIn(0f, 1f)
                    val s = 0.85f + progress.value * 0.35f
                    scaleX = s
                    scaleY = s
                },
        )
    }
}

/**
 * Solid, high-contrast in-window Vinyl Cafe bottom sheet.
 * Back navigation is handled by the single parent BackHandler in VinylPlayerOverlay so
 * one back press closes this sheet and the next closes the player cleanly.
 */
@Composable
fun VinylCafeSheet(
    visible: Boolean,
    roomState: CafeRoomState,
    isSignedIn: Boolean,
    defaultDisplayName: String,
    currentUserId: String?,
    currentTrackTitle: String? = null,
    onCreateRoom: (roomName: String, displayName: String) -> Unit,
    onJoinRoom: (code: String, displayName: String) -> Unit,
    onLeaveRoom: () -> Unit,
    onSwitchRoomTrack: () -> Unit = {},
    onSendReaction: (String) -> Unit,
    onSendMessage: (String) -> Unit,
    onClearError: () -> Unit,
    onDismiss: () -> Unit,
) {
    AnimatedVisibility(
        visible = visible,
        enter = slideInVertically(initialOffsetY = { it / 2 }) + fadeIn(),
        exit = slideOutVertically(targetOffsetY = { it / 2 }) + fadeOut(),
    ) {
        val spacing = MusicMindTheme.spacing
        val radius = MusicMindTheme.radius
        val touch = MusicMindTheme.touch
        val clipboard = LocalClipboardManager.current
        var roomLabel by remember { mutableStateOf("") }
        var joinCode by remember { mutableStateOf("") }
        var displayName by remember(defaultDisplayName) { mutableStateOf(defaultDisplayName) }
        var messageInput by remember { mutableStateOf("") }
        var copiedBanner by remember { mutableStateOf(false) }

        LaunchedEffect(copiedBanner) {
            if (copiedBanner) {
                delay(1_800)
                copiedBanner = false
            }
        }

        Box(
            modifier =
                Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.72f))
                    .clickable(onClick = onDismiss)
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .imePadding(),
            contentAlignment = Alignment.BottomCenter,
        ) {
            Surface(
                shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp, bottomStart = 20.dp, bottomEnd = 20.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 0.dp,
                shadowElevation = 16.dp,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.18f)),
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = spacing.xs, vertical = spacing.xs)
                        .clickable(enabled = false) {},
            ) {
                Column(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = spacing.lg, vertical = spacing.md),
                    verticalArrangement = Arrangement.spacedBy(spacing.sm),
                ) {
                    // Header (always pinned below status bar when keyboard opens)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (roomState.isInRoom) roomState.roomName else "Vinyl Cafe",
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text =
                                    if (roomState.isInRoom) {
                                        "Open turntable · ${roomState.members.size} listening"
                                    } else {
                                        "Listen together with friends using local files."
                                    },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        IconButton(onClick = onDismiss, modifier = Modifier.size(touch.min)) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Close Vinyl Cafe",
                                tint = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.14f))

                    Column(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .weight(1f, fill = false)
                                .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(spacing.sm),
                    ) {
                        when {
                            !roomState.isConfigured -> {
                                Text(
                                    text = "Realtime Database is not configured in this build.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(vertical = spacing.sm),
                                )
                            }

                            !isSignedIn -> {
                                Text(
                                    text = "Sign in (or tap Continue as guest) in Settings to open or join a Vinyl Cafe.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(vertical = spacing.sm),
                                )
                            }

                            !roomState.isInRoom -> {
                                OutlinedTextField(
                                    value = displayName,
                                    onValueChange = { displayName = it.take(24) },
                                    label = { Text("Your name in the room") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                                OutlinedTextField(
                                    value = roomLabel,
                                    onValueChange = { roomLabel = it.take(32) },
                                    label = { Text("Room label (optional)") },
                                    placeholder = { Text("e.g. Late Night Jazz") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                                Button(
                                    onClick = { onCreateRoom(roomLabel, displayName) },
                                    enabled = !roomState.isBusy,
                                    modifier = Modifier.fillMaxWidth().heightIn(min = touch.min),
                                ) {
                                    if (roomState.isBusy) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(18.dp),
                                            strokeWidth = 2.dp,
                                            color = MaterialTheme.colorScheme.onPrimary,
                                        )
                                    } else {
                                        Text("Open a new table")
                                    }
                                }

                                Spacer(modifier = Modifier.height(2.dp))
                                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.14f))
                                Spacer(modifier = Modifier.height(2.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(spacing.xs),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    OutlinedTextField(
                                        value = joinCode,
                                        onValueChange = {
                                            joinCode = VinylCafeHelpers.normalizeRoomCode(it)
                                            onClearError()
                                        },
                                        label = { Text("6-char room code") },
                                        singleLine = true,
                                        modifier = Modifier.weight(1f),
                                    )
                                    OutlinedButton(
                                        onClick = { onJoinRoom(joinCode, displayName) },
                                        enabled = !roomState.isBusy && joinCode.length >= 4,
                                        modifier = Modifier.heightIn(min = 52.dp),
                                    ) {
                                        Text("Join")
                                    }
                                }
                            }

                            else -> {
                                // Table code pass card
                                Surface(
                                    shape = RoundedCornerShape(radius.card),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = spacing.md, vertical = spacing.xs),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Column {
                                            Text(
                                                text = "TABLE CODE",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                            Text(
                                                text = roomState.roomCode.orEmpty(),
                                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                                color = MaterialTheme.colorScheme.onSurface,
                                                letterSpacing = 2.sp,
                                            )
                                        }
                                        Row(horizontalArrangement = Arrangement.spacedBy(spacing.xs)) {
                                            OutlinedButton(
                                                onClick = {
                                                    clipboard.setText(AnnotatedString(roomState.roomCode.orEmpty()))
                                                    copiedBanner = true
                                                },
                                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                                modifier = Modifier.heightIn(min = 38.dp),
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.ContentCopy,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(15.dp),
                                                )
                                                Spacer(modifier = Modifier.size(4.dp))
                                                Text(if (copiedBanner) "Copied" else "Copy")
                                            }
                                            OutlinedButton(
                                                onClick = onLeaveRoom,
                                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                                modifier = Modifier.heightIn(min = 38.dp),
                                            ) {
                                                Text("Leave")
                                            }
                                        }
                                    }
                                }

                                // Track match prompt + explicit track handoff button
                                val trackTitle = roomState.playback?.trackTitle.orEmpty()
                                val me = roomState.members.firstOrNull { it.uid == currentUserId }
                                if (trackTitle.isNotBlank() && me != null && !me.matched) {
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(horizontal = spacing.sm, vertical = spacing.xs),
                                            verticalArrangement = Arrangement.spacedBy(spacing.xxs),
                                        ) {
                                            Text(
                                                text = "Not synced — load \"$trackTitle\" to control playback.",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurface,
                                            )
                                            if (!currentTrackTitle.isNullOrBlank()) {
                                                OutlinedButton(
                                                    onClick = onSwitchRoomTrack,
                                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                                    modifier = Modifier.heightIn(min = 36.dp),
                                                ) {
                                                    Text(
                                                        text = "Spin \"$currentTrackTitle\" for the room",
                                                        style = MaterialTheme.typography.labelMedium,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                // Listener pills (deduplicated by uid, clear (You) label)
                                LazyRow(
                                    horizontalArrangement = Arrangement.spacedBy(spacing.xs),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    items(roomState.members.distinctBy { it.uid }, key = { it.uid }) { member ->
                                        val isMe = member.uid == currentUserId
                                        val label = if (isMe) "${member.displayName} (You)" else member.displayName
                                        Surface(
                                            shape = RoundedCornerShape(radius.pill),
                                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                            border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            ) {
                                                Box(
                                                    modifier =
                                                        Modifier
                                                            .size(7.dp)
                                                            .clip(CircleShape)
                                                            .background(
                                                                if (member.matched) {
                                                                    Color(0xFF34C759)
                                                                } else {
                                                                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                                                                },
                                                            ),
                                                )
                                                Text(
                                                    text = label,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    maxLines = 1,
                                                )
                                            }
                                        }
                                    }
                                }

                                // Silent reaction buttons with visible color emojis
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(spacing.sm, Alignment.CenterHorizontally),
                                ) {
                                    VinylCafeHelpers.REACTIONS.forEach { glyph ->
                                        Surface(
                                            onClick = { onSendReaction(glyph) },
                                            shape = CircleShape,
                                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
                                            border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.28f)),
                                            modifier = Modifier.size(46.dp),
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Text(text = glyph, fontSize = 20.sp)
                                            }
                                        }
                                    }
                                }

                                // Dedicated opaque chat box container
                                val listState = rememberLazyListState()
                                LaunchedEffect(roomState.messages.size) {
                                    if (roomState.messages.isNotEmpty()) {
                                        listState.animateScrollToItem(roomState.messages.lastIndex)
                                    }
                                }
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.38f),
                                    border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.18f)),
                                    modifier = Modifier.fillMaxWidth().height(172.dp),
                                ) {
                                    LazyColumn(
                                        state = listState,
                                        contentPadding = PaddingValues(spacing.sm),
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        if (roomState.messages.isEmpty()) {
                                            item {
                                                Text(
                                                    text = "No notes yet — drop a thought about this record.",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            }
                                        } else {
                                            items(roomState.messages, key = { it.id }) { msg ->
                                                val isMine = msg.senderUid == currentUserId
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = if (isMine) Arrangement.End else Arrangement.Start,
                                                ) {
                                                    Surface(
                                                        shape = RoundedCornerShape(14.dp),
                                                        color =
                                                            if (isMine) {
                                                                MaterialTheme.colorScheme.primary
                                                            } else {
                                                                MaterialTheme.colorScheme.surfaceVariant
                                                            },
                                                    ) {
                                                        Column(
                                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                                        ) {
                                                            if (!isMine) {
                                                                Text(
                                                                    text = msg.from,
                                                                    style =
                                                                        MaterialTheme.typography.labelSmall.copy(
                                                                            fontWeight = FontWeight.SemiBold,
                                                                        ),
                                                                    color = MaterialTheme.colorScheme.primary,
                                                                )
                                                            }
                                                            Text(
                                                                text = msg.text,
                                                                style = MaterialTheme.typography.bodySmall,
                                                                color =
                                                                    if (isMine) {
                                                                        MaterialTheme.colorScheme.onPrimary
                                                                    } else {
                                                                        MaterialTheme.colorScheme.onSurface
                                                                    },
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                // Composer
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(spacing.xs),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    OutlinedTextField(
                                        value = messageInput,
                                        onValueChange = { messageInput = it.take(240) },
                                        placeholder = { Text("Say something about the track...") },
                                        singleLine = true,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Surface(
                                        onClick = {
                                            if (messageInput.isNotBlank()) {
                                                onSendMessage(messageInput)
                                                messageInput = ""
                                            }
                                        },
                                        shape = CircleShape,
                                        color =
                                            if (messageInput.isNotBlank()) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                MaterialTheme.colorScheme.surfaceVariant
                                            },
                                        modifier = Modifier.size(touch.min),
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Rounded.Send,
                                                contentDescription = "Send message",
                                                tint =
                                                    if (messageInput.isNotBlank()) {
                                                        MaterialTheme.colorScheme.onPrimary
                                                    } else {
                                                        MaterialTheme.colorScheme.onSurfaceVariant
                                                    },
                                                modifier = Modifier.size(20.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (!roomState.errorMessage.isNullOrBlank()) {
                            Text(
                                text = roomState.errorMessage,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error,
                            )
                        }
                    }
                }
            }
        }
    }
}
