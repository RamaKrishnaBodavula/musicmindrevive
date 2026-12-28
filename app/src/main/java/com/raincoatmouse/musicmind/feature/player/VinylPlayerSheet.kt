package com.raincoatmouse.musicmind.feature.player

import android.graphics.BitmapFactory
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.raincoatmouse.musicmind.R
import com.raincoatmouse.musicmind.domain.model.VinylPlayerState
import com.raincoatmouse.musicmind.ui.components.GlassPanel
import com.raincoatmouse.musicmind.ui.theme.MusicMindTheme

/**
 * Floating translucent mini-player docked above the bottom navigation bar.
 */
@Composable
fun FloatingMiniPlayer(
    state: VinylPlayerState,
    onExpand: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onPickFile: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = MusicMindTheme.spacing
    val touch = MusicMindTheme.touch
    val track = state.currentTrack

    val artBitmap =
        remember(track?.embeddedArtworkBytes) {
            track?.embeddedArtworkBytes?.let { bytes ->
                runCatching { BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap() }.getOrNull()
            }
        }

    GlassPanel(
        modifier =
            modifier
                .fillMaxWidth()
                .padding(horizontal = spacing.sm, vertical = spacing.xs)
                .clickable { if (track != null) onExpand() else onPickFile() },
    ) {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = touch.listRowMin)
                    .padding(horizontal = spacing.sm, vertical = spacing.xs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (artBitmap != null) {
                Image(
                    bitmap = artBitmap,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier =
                        Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(10.dp)),
                )
            } else {
                Box(
                    modifier =
                        Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Album,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Spacer(modifier = Modifier.width(spacing.sm))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = track?.title ?: "Spin a local record",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = track?.artist ?: "Tap to load an audio file",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            IconButton(
                onClick = { if (track != null) onTogglePlayPause() else onPickFile() },
                modifier = Modifier.size(touch.min),
            ) {
                Icon(
                    imageVector =
                        when {
                            track == null -> Icons.Rounded.FolderOpen
                            state.isPlaying -> Icons.Rounded.Pause
                            else -> Icons.Rounded.PlayArrow
                        },
                    contentDescription =
                        when {
                            track == null -> "Load local audio file"
                            state.isPlaying -> "Pause"
                            else -> "Play"
                        },
                    tint = MaterialTheme.colorScheme.onSurface,
                )
            }
        }
    }
}

/**
 * Full-bleed v2 "Now Spinning" local vinyl player with animated disc and pivoting tonearm.
 */
@Composable
fun VinylPlayerOverlay(
    state: VinylPlayerState,
    crackleEnabled: Boolean,
    atmosphericBlurEnabled: Boolean,
    onTogglePlayPause: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onSkipRelative: (Long) -> Unit,
    onPickFile: () -> Unit,
    onToggleCrackle: (Boolean) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = MusicMindTheme.spacing
    val radius = MusicMindTheme.radius
    val touch = MusicMindTheme.touch
    val bgColor = MaterialTheme.colorScheme.background
    val track = state.currentTrack

    val artBitmap =
        remember(track?.embeddedArtworkBytes) {
            track?.embeddedArtworkBytes?.let { bytes ->
                runCatching { BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap() }.getOrNull()
            }
        }

    val infiniteTransition = rememberInfiniteTransition(label = "vinyl_spin")
    val spinAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec =
            infiniteRepeatable(
                animation = tween(durationMillis = 10_000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
        label = "disc_rotation",
    )
    val effectiveAngle = if (state.isPlaying) spinAngle else 0f

    val tonearmAngle by animateFloatAsState(
        targetValue = if (state.isPlaying) 18f else -8f,
        animationSpec = tween(durationMillis = 600),
        label = "tonearm_angle",
    )

    Box(
        modifier =
            modifier
                .fillMaxSize()
                .background(bgColor),
    ) {
        // Atmospheric blurred artwork wash
        if (atmosphericBlurEnabled) {
            if (artBitmap != null) {
                Image(
                    bitmap = artBitmap,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier =
                        Modifier
                            .fillMaxSize()
                            .blur(48.dp)
                            .alpha(0.42f),
                )
            } else {
                Image(
                    painter = painterResource(id = R.drawable.cover_midnight_jazz),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier =
                        Modifier
                            .fillMaxSize()
                            .blur(48.dp)
                            .alpha(0.32f),
                )
            }
            Box(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors =
                                    listOf(
                                        bgColor.copy(alpha = 0.25f),
                                        bgColor.copy(alpha = 0.72f),
                                        bgColor.copy(alpha = 0.94f),
                                    ),
                            ),
                        ),
            )
        }

        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(horizontal = spacing.lg, vertical = spacing.md),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            // Top bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    onClick = onClose,
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
                    modifier = Modifier.size(touch.min),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close player",
                            tint = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(radius.pill),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
                ) {
                    Text(
                        text = "Solo · Vinyl",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = spacing.sm, vertical = spacing.xs),
                    )
                }

                Surface(
                    onClick = onPickFile,
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
                    modifier = Modifier.size(touch.min),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.FolderOpen,
                            contentDescription = "Load local audio file",
                            tint = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }

            // Center Turntable
            Box(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .height(290.dp),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier =
                        Modifier
                            .size(252.dp)
                            .graphicsLayer { rotationZ = effectiveAngle },
                    contentAlignment = Alignment.Center,
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val center = Offset(size.width / 2f, size.height / 2f)
                        val maxR = size.minDimension / 2f

                        // Matte black vinyl platter
                        drawCircle(
                            brush =
                                Brush.sweepGradient(
                                    colors =
                                        listOf(
                                            Color(0xFF0A0A0D),
                                            Color(0xFF202026),
                                            Color(0xFF0C0C0F),
                                            Color(0xFF1A1A20),
                                            Color(0xFF0A0A0D),
                                        ),
                                    center = center,
                                ),
                            radius = maxR,
                            center = center,
                        )

                        // Fine concentric grooves
                        var r = maxR * 0.44f
                        while (r < maxR * 0.96f) {
                            drawCircle(
                                color = Color.White.copy(alpha = 0.055f),
                                radius = r,
                                center = center,
                                style = Stroke(width = 1.dp.toPx()),
                            )
                            r += 5.dp.toPx()
                        }

                        // Subtle rim specular ring
                        drawCircle(
                            color = Color.White.copy(alpha = 0.14f),
                            radius = maxR - 1.dp.toPx(),
                            center = center,
                            style = Stroke(width = 1.5.dp.toPx()),
                        )
                    }

                    // Real cover art circular center label
                    if (artBitmap != null) {
                        Image(
                            bitmap = artBitmap,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier =
                                Modifier
                                    .size(92.dp)
                                    .clip(CircleShape),
                        )
                    } else {
                        Image(
                            painter = painterResource(id = R.drawable.cover_midnight_jazz),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier =
                                Modifier
                                    .size(92.dp)
                                    .clip(CircleShape),
                        )
                    }

                    // Spindle hole
                    Box(
                        modifier =
                            Modifier
                                .size(12.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFE5E5EA)),
                    )
                }

                // Brushed-silver minimalist tonearm
                Canvas(
                    modifier =
                        Modifier
                            .size(width = 120.dp, height = 240.dp)
                            .align(Alignment.TopEnd)
                            .padding(end = spacing.sm)
                            .graphicsLayer {
                                rotationZ = tonearmAngle
                                transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0.75f, 0.08f)
                            },
                ) {
                    val pivot = Offset(size.width * 0.75f, size.height * 0.08f)
                    val head = Offset(size.width * 0.42f, size.height * 0.74f)
                    drawCircle(color = Color(0xFFE5E5EA), radius = 11.dp.toPx(), center = pivot)
                    drawCircle(color = Color(0xFF2C2C32), radius = 4.dp.toPx(), center = pivot)
                    drawLine(
                        color = Color(0xFFE5E5EA),
                        start = pivot,
                        end = head,
                        strokeWidth = 4.dp.toPx(),
                        cap = StrokeCap.Round,
                    )
                    drawRoundRect(
                        color = Color(0xFFD1D1D6),
                        topLeft = Offset(head.x - 7.dp.toPx(), head.y - 6.dp.toPx()),
                        size = Size(14.dp.toPx(), 22.dp.toPx()),
                        cornerRadius = CornerRadius(3.dp.toPx()),
                    )
                }
            }

            // Track Info & Transport Controls
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(spacing.md),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(spacing.xxs)) {
                    Text(
                        text = track?.title ?: "No record loaded",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text =
                            if (track != null) {
                                "${track.artist} · ${track.album}"
                            } else {
                                "Load an MP3, FLAC, or M4A file from your device"
                            },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    state.errorMessage?.let { err ->
                        Text(
                            text = err,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }

                // Scrubber
                Column {
                    Slider(
                        value = state.progress,
                        onValueChange = { fraction ->
                            if (state.durationMs > 0L) {
                                onSeekTo((fraction * state.durationMs).toLong())
                            }
                        },
                        colors =
                            SliderDefaults.colors(
                                thumbColor = MaterialTheme.colorScheme.onBackground,
                                activeTrackColor = MaterialTheme.colorScheme.onBackground,
                                inactiveTrackColor = MaterialTheme.colorScheme.surfaceVariant,
                            ),
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = formatTimestamp(state.positionMs),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = formatTimestamp(state.durationMs),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                // Transport Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(
                        onClick = { onSkipRelative(-10_000L) },
                        modifier = Modifier.size(touch.min),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Replay10,
                            contentDescription = "Back 10 seconds",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    Surface(
                        onClick = { if (track != null) onTogglePlayPause() else onPickFile() },
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(68.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector =
                                    when {
                                        track == null -> Icons.Rounded.FolderOpen
                                        state.isPlaying -> Icons.Rounded.Pause
                                        else -> Icons.Rounded.PlayArrow
                                    },
                                contentDescription = if (state.isPlaying) "Pause" else "Play",
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(32.dp),
                            )
                        }
                    }

                    IconButton(
                        onClick = { onSkipRelative(10_000L) },
                        modifier = Modifier.size(touch.min),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Forward10,
                            contentDescription = "Forward 10 seconds",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                // Utility Pills
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(spacing.sm, Alignment.CenterHorizontally),
                ) {
                    Surface(
                        onClick = onPickFile,
                        shape = RoundedCornerShape(radius.pill),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.78f),
                        modifier = Modifier.heightIn(min = touch.min),
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = spacing.md),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "Load file",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                    Surface(
                        onClick = { onToggleCrackle(!crackleEnabled) },
                        shape = RoundedCornerShape(radius.pill),
                        color =
                            if (crackleEnabled) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surface.copy(alpha = 0.78f)
                            },
                        modifier = Modifier.heightIn(min = touch.min),
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = spacing.md),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = if (crackleEnabled) "Crackle On" else "Crackle Off",
                                style = MaterialTheme.typography.labelLarge,
                                color =
                                    if (crackleEnabled) {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                            )
                        }
                    }
                }
            }
        }
    }
}

fun formatTimestamp(ms: Long): String {
    val totalSeconds = (ms / 1000L).coerceAtLeast(0L)
    val minutes = totalSeconds / 60L
    val seconds = totalSeconds % 60L
    return "%02d:%02d".format(minutes, seconds)
}
