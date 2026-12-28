package com.raincoatmouse.musicmind.feature.player

import android.graphics.BitmapFactory
import androidx.compose.animation.core.Animatable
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.palette.graphics.Palette
import com.raincoatmouse.musicmind.R
import com.raincoatmouse.musicmind.domain.model.VinylPlayerState
import com.raincoatmouse.musicmind.ui.components.BrandVinylLogo
import com.raincoatmouse.musicmind.ui.components.GlassPanel
import com.raincoatmouse.musicmind.ui.theme.MusicMindTheme
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Floating translucent mini-player docked above the bottom navigation bar.
 * Uses the rotating vinyl+M brand mark when no embedded art is present.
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
                BrandVinylLogo(
                    size = 40.dp,
                    isSpinning = state.isPlaying,
                )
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
 * Full-bleed v2 "Now Spinning" local vinyl player with smooth non-snapping Animatable rotation,
 * larger center cover artwork, Palette-extracted full-screen ambient gradient, gentle breathing
 * rhythm pulse, and live procedural vinyl crackle control.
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
    val scope = rememberCoroutineScope()

    val rawBitmap =
        remember(track?.embeddedArtworkBytes) {
            track?.embeddedArtworkBytes?.let { bytes ->
                runCatching { BitmapFactory.decodeByteArray(bytes, 0, bytes.size) }.getOrNull()
            }
        }
    val artBitmap = remember(rawBitmap) { rawBitmap?.asImageBitmap() }

    // Extract dominant + vibrant colors from embedded cover art using Palette
    val paletteColors =
        remember(rawBitmap) {
            if (rawBitmap == null) {
                Color(0xFF2D4356) to Color(0xFF4F6F8C)
            } else {
                val p = runCatching { Palette.from(rawBitmap).generate() }.getOrNull()
                val dominant = p?.getDominantColor(0xFF2D4356.toInt()) ?: 0xFF2D4356.toInt()
                val vibrant = p?.getVibrantColor(dominant) ?: dominant
                Color(dominant) to Color(vibrant)
            }
        }

    // Smooth Animatable rotation angle that NEVER snaps back to 0° on pause/seek
    val rotationAngle = remember { Animatable(0f) }
    LaunchedEffect(state.isPlaying) {
        if (state.isPlaying) {
            while (isActive) {
                val next = rotationAngle.value + 360f
                rotationAngle.animateTo(
                    targetValue = next,
                    animationSpec = tween(durationMillis = 10_000, easing = LinearEasing),
                )
            }
        } else {
            rotationAngle.stop()
        }
    }

    // Positive rotation swings head LEFT onto outer vinyl grooves; negative swings head RIGHT fully off the disc
    val tonearmAngle by animateFloatAsState(
        targetValue = if (state.isPlaying) 20f else -14f,
        animationSpec = tween(durationMillis = 550),
        label = "tonearm_angle",
    )

    // Subtle full-screen rhythm breathing glow pulse while playing
    val pulseTransition = rememberInfiniteTransition(label = "ambient_pulse")
    val rawPulse by pulseTransition.animateFloat(
        initialValue = 0.28f,
        targetValue = 0.52f,
        animationSpec =
            infiniteRepeatable(
                animation = tween(durationMillis = 1_800),
                repeatMode = RepeatMode.Reverse,
            ),
        label = "glow_pulse",
    )
    val glowAlpha = if (state.isPlaying) rawPulse else 0.24f

    fun nudgeVinyl(forward: Boolean) {
        scope.launch {
            val delta = if (forward) 24f else -24f
            rotationAngle.animateTo(
                targetValue = rotationAngle.value + delta,
                animationSpec = tween(durationMillis = 220),
            )
        }
    }

    Box(
        modifier =
            modifier
                .fillMaxSize()
                .background(bgColor),
    ) {
        // Rich multi-stop Palette-extracted full-screen ambient gradient
        if (atmosphericBlurEnabled) {
            Box(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors =
                                    listOf(
                                        paletteColors.second.copy(alpha = glowAlpha),
                                        paletteColors.first.copy(alpha = glowAlpha * 0.7f),
                                        bgColor.copy(alpha = 0.96f),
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
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.70f),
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
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.70f),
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
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.70f),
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

            // Center Turntable (larger 300dp disc + 128dp center art + outer-rim tonearm)
            Box(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .height(340.dp),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier =
                        Modifier
                            .size(300.dp)
                            .graphicsLayer { rotationZ = rotationAngle.value },
                    contentAlignment = Alignment.Center,
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val center = Offset(size.width / 2f, size.height / 2f)
                        val maxR = size.minDimension / 2f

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

                        var r = maxR * 0.48f
                        while (r < maxR * 0.96f) {
                            drawCircle(
                                color = Color.White.copy(alpha = 0.055f),
                                radius = r,
                                center = center,
                                style = Stroke(width = 1.dp.toPx()),
                            )
                            r += 5.dp.toPx()
                        }

                        drawCircle(
                            color = Color.White.copy(alpha = 0.16f),
                            radius = maxR - 1.dp.toPx(),
                            center = center,
                            style = Stroke(width = 1.5.dp.toPx()),
                        )
                    }

                    // 128dp circular center cover art
                    if (artBitmap != null) {
                        Image(
                            bitmap = artBitmap,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier =
                                Modifier
                                    .size(128.dp)
                                    .clip(CircleShape),
                        )
                    } else {
                        Image(
                            painter = painterResource(id = R.drawable.cover_midnight_jazz),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier =
                                Modifier
                                    .size(128.dp)
                                    .clip(CircleShape),
                        )
                    }

                    Box(
                        modifier =
                            Modifier
                                .size(12.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFE5E5EA)),
                    )
                }

                // Brushed-silver tonearm pivoted outside the top-right disc rim:
                // playing (+20°) lands cleanly on outer grooves; paused (-14°) exits fully off the disc.
                Canvas(
                    modifier =
                        Modifier
                            .size(width = 72.dp, height = 220.dp)
                            .align(Alignment.TopEnd)
                            .graphicsLayer {
                                rotationZ = tonearmAngle
                                transformOrigin = TransformOrigin(0.75f, 0.08f)
                            },
                ) {
                    val pivot = Offset(size.width * 0.75f, size.height * 0.08f)
                    val head = Offset(size.width * 0.75f, size.height * 0.72f)
                    drawCircle(color = Color(0xFFE5E5EA), radius = 11.dp.toPx(), center = pivot)
                    drawCircle(color = Color(0xFF2C2C32), radius = 4.dp.toPx(), center = pivot)
                    drawLine(
                        color = Color(0xFFE5E5EA),
                        start = pivot,
                        end = head,
                        strokeWidth = 3.5.dp.toPx(),
                        cap = StrokeCap.Round,
                    )
                    drawRoundRect(
                        color = Color(0xFFD1D1D6),
                        topLeft = Offset(head.x - 6.dp.toPx(), head.y - 4.dp.toPx()),
                        size = Size(12.dp.toPx(), 20.dp.toPx()),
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

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(
                        onClick = {
                            onSkipRelative(-10_000L)
                            nudgeVinyl(forward = false)
                        },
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
                        onClick = {
                            onSkipRelative(10_000L)
                            nudgeVinyl(forward = true)
                        },
                        modifier = Modifier.size(touch.min),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Forward10,
                            contentDescription = "Forward 10 seconds",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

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
