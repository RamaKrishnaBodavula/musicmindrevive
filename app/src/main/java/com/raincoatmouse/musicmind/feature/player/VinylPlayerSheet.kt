package com.raincoatmouse.musicmind.feature.player

import android.graphics.BitmapFactory
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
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
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.raincoatmouse.musicmind.R
import com.raincoatmouse.musicmind.core.common.LrcParser
import com.raincoatmouse.musicmind.core.firebase.CafeRoomState
import com.raincoatmouse.musicmind.core.firebase.VinylCafeManager
import com.raincoatmouse.musicmind.core.network.SleeveArtwork
import com.raincoatmouse.musicmind.core.network.SleeveArtworkResolver
import com.raincoatmouse.musicmind.domain.model.LocalTrack
import com.raincoatmouse.musicmind.domain.model.Lyrics
import com.raincoatmouse.musicmind.domain.model.SeedAlbum
import com.raincoatmouse.musicmind.domain.model.Track
import com.raincoatmouse.musicmind.domain.model.VinylPlayerState
import com.raincoatmouse.musicmind.domain.repository.AlbumRepository
import com.raincoatmouse.musicmind.ui.components.BrandVinylLogo
import com.raincoatmouse.musicmind.ui.components.GlassPanel
import com.raincoatmouse.musicmind.ui.livingcovers.CoverScene
import com.raincoatmouse.musicmind.ui.livingcovers.LivingAtmosphereBackground
import com.raincoatmouse.musicmind.ui.livingcovers.LivingPalette
import com.raincoatmouse.musicmind.ui.livingcovers.LivingTypography
import com.raincoatmouse.musicmind.ui.livingcovers.VinylRimEffect
import com.raincoatmouse.musicmind.ui.livingcovers.rememberMotionAllowed
import com.raincoatmouse.musicmind.ui.theme.MusicMindTheme
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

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
    albumRepository: AlbumRepository? = null,
    catalogAlbums: List<SeedAlbum> = emptyList(),
    vinylCafeManager: VinylCafeManager? = null,
    currentUserId: String? = null,
    currentDisplayName: String = "Guest",
    onSkipPreviousTrack: () -> Unit = {},
    onSkipNextTrack: () -> Unit = {},
    onPlayQueueIndex: (Int) -> Unit = {},
    onToggleShuffle: () -> Unit = {},
    onMoveQueueItem: (Int, Int) -> Unit = { _, _ -> },
    onRemoveQueueItem: (Int) -> Unit = {},
    onAddToQueue: () -> Unit = {},
) {
    val spacing = MusicMindTheme.spacing
    val radius = MusicMindTheme.radius
    val touch = MusicMindTheme.touch
    val bgColor = MaterialTheme.colorScheme.background
    val isDarkTheme = bgColor.luminance() < 0.5f
    val motionAllowed = rememberMotionAllowed(isVisible = true)
    val track = state.currentTrack
    val scope = rememberCoroutineScope()

    var showCafeSheet by remember { mutableStateOf(false) }
    val cafeRoomState =
        vinylCafeManager?.roomState?.collectAsStateWithLifecycle()?.value
            ?: CafeRoomState()

    LaunchedEffect(showCafeSheet) {
        vinylCafeManager?.setChatOpen(showCafeSheet)
    }
    androidx.activity.compose.BackHandler(enabled = showCafeSheet) {
        showCafeSheet = false
    }
    LaunchedEffect(track?.uriString, cafeRoomState.playback?.trackTitle) {
        if (cafeRoomState.isInRoom) {
            vinylCafeManager?.updateLocalTrack(track)
        }
    }
    val latestState = androidx.compose.runtime.rememberUpdatedState(state)
    val latestTogglePlayPause = androidx.compose.runtime.rememberUpdatedState(onTogglePlayPause)
    val latestSeekTo = androidx.compose.runtime.rememberUpdatedState(onSeekTo)
    LaunchedEffect(vinylCafeManager) {
        if (vinylCafeManager == null) return@LaunchedEffect
        vinylCafeManager.remotePlaybackEvents.collect { remote ->
            val current = latestState.value
            if (remote.isPlaying != current.isPlaying) {
                latestTogglePlayPause.value()
            }
            if (kotlin.math.abs(remote.positionMs - current.positionMs) > 2_000L) {
                latestSeekTo.value(remote.positionMs)
            }
        }
    }

    val matchedSeed =
        remember(track?.artist, track?.album, catalogAlbums) {
            if (track == null) {
                null
            } else {
                catalogAlbums.firstOrNull { seed ->
                    seed.title.equals(track.album, ignoreCase = true) &&
                        seed.artist.equals(track.artist, ignoreCase = true)
                } ?: catalogAlbums.firstOrNull { seed ->
                    track.album.isNotBlank() && seed.title.equals(track.album, ignoreCase = true)
                }
            }
        }
    val scene = remember(matchedSeed?.id, matchedSeed?.scene) { CoverScene.fromTag(matchedSeed?.scene) }

    var showLyrics by remember { mutableStateOf(false) }
    var showQueue by remember { mutableStateOf(false) }
    var lyricsLoading by remember { mutableStateOf(false) }
    var lyricsData by remember(track?.uriString) { mutableStateOf<Lyrics?>(null) }
    var lyricsError by remember(track?.uriString) { mutableStateOf<String?>(null) }
    var sleeveArtwork by remember(track?.artist, track?.album) { mutableStateOf(SleeveArtwork()) }
    var dragOffsetY by remember { mutableFloatStateOf(0f) }
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { 3 })

    LaunchedEffect(track?.artist, track?.album) {
        if (track != null && track.artist != "Unknown Artist" && track.album != "Local File") {
            sleeveArtwork = SleeveArtworkResolver.resolve(track.artist, track.album)
        }
    }

    LaunchedEffect(showLyrics, track?.uriString) {
        if (showLyrics && track != null && albumRepository != null && lyricsData == null && !lyricsLoading) {
            lyricsLoading = true
            lyricsError = null
            val queryTrack =
                Track(
                    id = "local-${track.uriString.hashCode()}",
                    albumId = "local",
                    number = 1,
                    title = track.title,
                    durationMs = track.durationMs.takeIf { it > 0L },
                )
            albumRepository
                .getLyrics(
                    track = queryTrack,
                    artistName = track.artist,
                    albumTitle = track.album,
                ).onSuccess { lyricsData = it }
                .onFailure { lyricsError = "No lyrics found for this track." }
            lyricsLoading = false
        }
    }

    val rawBitmap =
        remember(track?.embeddedArtworkBytes) {
            track?.embeddedArtworkBytes?.let { bytes ->
                runCatching { BitmapFactory.decodeByteArray(bytes, 0, bytes.size) }.getOrNull()
            }
        }
    val artBitmap = remember(rawBitmap) { rawBitmap?.asImageBitmap() }

    val livingPalette =
        remember(track?.uriString, rawBitmap, isDarkTheme) {
            LivingPalette.extract(
                cacheKey = track?.uriString,
                bitmap = rawBitmap,
                fallbackIsDark = isDarkTheme,
            )
        }
    val activePalette = if (atmosphericBlurEnabled) livingPalette else LivingPalette.defaultFor(isDarkTheme)

    // Smooth Animatable rotation angle that NEVER snaps back to 0° on pause/seek
    val rotationAngle = remember { Animatable(0f) }
    LaunchedEffect(state.isPlaying, motionAllowed) {
        if (state.isPlaying && motionAllowed) {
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

    // Positive rotation swings head LEFT onto outer vinyl grooves; negative swings RIGHT off disc while staying on-screen
    val tonearmAngle by animateFloatAsState(
        targetValue = if (state.isPlaying) 20f else -8f,
        animationSpec = tween(durationMillis = if (motionAllowed) 550 else 0),
        label = "tonearm_angle",
    )

    fun nudgeVinyl(forward: Boolean) {
        if (!motionAllowed) return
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
                .offset { IntOffset(0, dragOffsetY.roundToInt()) }
                .pointerInput(Unit) {
                    detectVerticalDragGestures(
                        onDragEnd = {
                            if (dragOffsetY > 180f) {
                                onClose()
                            } else {
                                dragOffsetY = 0f
                            }
                        },
                        onDragCancel = { dragOffsetY = 0f },
                        onVerticalDrag = { _, dragAmount ->
                            val next = (dragOffsetY + dragAmount).coerceAtLeast(0f)
                            dragOffsetY = next
                        },
                    )
                },
    ) {
        // Living Covers single-Canvas atmosphere (colors only unless explicitly tagged, e.g. Kid A = snow+peaks)
        LivingAtmosphereBackground(
            palette = activePalette,
            scene = scene,
            animateMotion = motionAllowed && state.isPlaying,
            showTint = atmosphericBlurEnabled,
        )

        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(horizontal = spacing.lg, vertical = spacing.sm),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            // Header: drag handle grouped tightly with top action buttons
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(spacing.xs),
            ) {
                Box(
                    modifier =
                        Modifier
                            .align(Alignment.CenterHorizontally)
                            .size(width = 40.dp, height = 4.dp)
                            .clip(RoundedCornerShape(radius.pill))
                            .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)),
                )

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
                        onClick = { showCafeSheet = true },
                        shape = RoundedCornerShape(radius.pill),
                        color =
                            if (cafeRoomState.isInRoom) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surface.copy(alpha = 0.70f)
                            },
                    ) {
                        Text(
                            text =
                                if (cafeRoomState.isInRoom) {
                                    "Cafe · ${cafeRoomState.roomCode.orEmpty()} · ${cafeRoomState.members.size}"
                                } else {
                                    "Solo · Vinyl"
                                },
                            style = MaterialTheme.typography.labelSmall,
                            color =
                                if (cafeRoomState.isInRoom) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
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
            }

            // Center Stage: Queue OR Synced Lyrics OR 3-page Pager (Vinyl / Front Cover / Back Cover)
            when {
                showQueue -> {
                    QueuePanel(
                        queue = state.queue,
                        currentIndex = state.currentQueueIndex,
                        isShuffleEnabled = state.isShuffleEnabled,
                        onPlayIndex = onPlayQueueIndex,
                        onToggleShuffle = onToggleShuffle,
                        onMoveItem = onMoveQueueItem,
                        onRemoveItem = onRemoveQueueItem,
                        onAddTracks = onAddToQueue,
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .height(340.dp),
                    )
                }

                showLyrics -> {
                    SyncedLyricsPanel(
                        positionMs = state.positionMs,
                        lyrics = lyricsData,
                        isLoading = lyricsLoading,
                        errorMessage = lyricsError,
                        hasTrack = track != null,
                        onSeekTo = onSeekTo,
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .height(340.dp),
                    )
                }

                else -> {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(spacing.xs),
                    ) {
                        HorizontalPager(
                            state = pagerState,
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .height(324.dp),
                        ) { page ->
                            when (page) {
                                0 -> {
                                    // Page 0: Spinning vinyl disc + tonearm + scene rim effect
                                    Box(
                                        modifier = Modifier.fillMaxSize(),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        VinylRimEffect(
                                            scene = scene,
                                            accent = activePalette.accent,
                                            isLight = activePalette.isLight,
                                            modifier = Modifier.size(292.dp),
                                        )
                                        Box(
                                            modifier =
                                                Modifier
                                                    .size(292.dp)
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

                                            if (artBitmap != null) {
                                                Image(
                                                    bitmap = artBitmap,
                                                    contentDescription = null,
                                                    contentScale = ContentScale.Crop,
                                                    modifier =
                                                        Modifier
                                                            .size(124.dp)
                                                            .clip(CircleShape),
                                                )
                                            } else {
                                                Image(
                                                    painter = painterResource(id = R.drawable.cover_midnight_jazz),
                                                    contentDescription = null,
                                                    contentScale = ContentScale.Crop,
                                                    modifier =
                                                        Modifier
                                                            .size(124.dp)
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

                                        Canvas(
                                            modifier =
                                                Modifier
                                                    .size(width = 64.dp, height = 192.dp)
                                                    .align(Alignment.TopEnd)
                                                    .padding(end = 10.dp)
                                                    .graphicsLayer {
                                                        rotationZ = tonearmAngle
                                                        transformOrigin = TransformOrigin(0.75f, 0.08f)
                                                    },
                                        ) {
                                            val pivot = Offset(size.width * 0.75f, size.height * 0.08f)
                                            val head = Offset(size.width * 0.75f, size.height * 0.72f)
                                            drawCircle(color = Color(0xFFE5E5EA), radius = 10.dp.toPx(), center = pivot)
                                            drawCircle(color = Color(0xFF2C2C32), radius = 3.5.dp.toPx(), center = pivot)
                                            drawLine(
                                                color = Color(0xFFE5E5EA),
                                                start = pivot,
                                                end = head,
                                                strokeWidth = 3.5.dp.toPx(),
                                                cap = StrokeCap.Round,
                                            )
                                            drawRoundRect(
                                                color = Color(0xFFD1D1D6),
                                                topLeft = Offset(head.x - 5.5.dp.toPx(), head.y - 4.dp.toPx()),
                                                size = Size(11.dp.toPx(), 18.dp.toPx()),
                                                cornerRadius = CornerRadius(3.dp.toPx()),
                                            )
                                        }
                                    }
                                }

                                1 -> {
                                    // Page 1: Front vinyl sleeve artwork
                                    Box(
                                        modifier = Modifier.fillMaxSize(),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        val frontUrl = sleeveArtwork.frontUrl
                                        when {
                                            artBitmap != null -> {
                                                Image(
                                                    bitmap = artBitmap,
                                                    contentDescription = "Front cover artwork",
                                                    contentScale = ContentScale.Crop,
                                                    modifier =
                                                        Modifier
                                                            .size(292.dp)
                                                            .clip(RoundedCornerShape(radius.card)),
                                                )
                                            }

                                            !frontUrl.isNullOrBlank() -> {
                                                AsyncImage(
                                                    model = frontUrl,
                                                    contentDescription = "Front cover artwork",
                                                    placeholder = painterResource(id = R.drawable.ic_launcher_foreground),
                                                    error = painterResource(id = R.drawable.ic_launcher_foreground),
                                                    contentScale = ContentScale.Crop,
                                                    modifier =
                                                        Modifier
                                                            .size(292.dp)
                                                            .clip(RoundedCornerShape(radius.card)),
                                                )
                                            }

                                            else -> {
                                                SleeveFallbackCard(
                                                    label = "FRONT SLEEVE",
                                                    title = track?.album ?: "No record loaded",
                                                    subtitle = track?.artist ?: "",
                                                    detail = track?.title ?: "",
                                                )
                                            }
                                        }
                                    }
                                }

                                else -> {
                                    // Page 2: Back vinyl sleeve scan (or editorial back-sleeve card)
                                    Box(
                                        modifier = Modifier.fillMaxSize(),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        val backUrl = sleeveArtwork.backUrl
                                        if (!backUrl.isNullOrBlank()) {
                                            AsyncImage(
                                                model = backUrl,
                                                contentDescription = "Back cover artwork",
                                                placeholder = painterResource(id = R.drawable.ic_launcher_foreground),
                                                error = painterResource(id = R.drawable.ic_launcher_foreground),
                                                contentScale = ContentScale.Crop,
                                                modifier =
                                                    Modifier
                                                        .size(292.dp)
                                                        .clip(RoundedCornerShape(radius.card)),
                                            )
                                        } else {
                                            SleeveFallbackCard(
                                                label = "BACK SLEEVE",
                                                title = track?.title ?: "No record loaded",
                                                subtitle =
                                                    listOfNotNull(track?.artist, track?.album)
                                                        .filter { it.isNotBlank() }
                                                        .joinToString(" · "),
                                                detail =
                                                    if (state.durationMs > 0L) {
                                                        "Duration ${formatTimestamp(state.durationMs)}"
                                                    } else {
                                                        "No back scan found on Cover Art Archive"
                                                    },
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Subtle 3-dot indicator for Vinyl · Front · Back
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            repeat(3) { idx ->
                                val active = pagerState.currentPage == idx
                                Box(
                                    modifier =
                                        Modifier
                                            .size(if (active) 7.dp else 5.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (active) {
                                                    MaterialTheme.colorScheme.onBackground
                                                } else {
                                                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                                                },
                                            ),
                                )
                            }
                        }
                    }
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
                        style =
                            LivingTypography.titleStyleFor(
                                scene = scene,
                                base = MaterialTheme.typography.headlineMedium,
                            ),
                        color = activePalette.onSurface,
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
                        color = activePalette.onSurfaceMuted,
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

                AppleMusicScrubber(
                    progress = state.progress,
                    positionMs = state.positionMs,
                    durationMs = state.durationMs,
                    accentTint = activePalette.accent,
                    onSeekTo = { posMs ->
                        onSeekTo(posMs)
                        if (cafeRoomState.isInRoom) {
                            vinylCafeManager?.publishPlayback(
                                isPlaying = state.isPlaying,
                                positionMs = posMs,
                                track = track,
                            )
                        }
                    },
                    onTextPrimary = activePalette.onSurface,
                    onTextMuted = activePalette.onSurfaceMuted,
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(
                        onClick = onSkipPreviousTrack,
                        modifier = Modifier.size(touch.min),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SkipPrevious,
                            contentDescription = "Previous track",
                            tint = MaterialTheme.colorScheme.onBackground,
                        )
                    }

                    IconButton(
                        onClick = {
                            onSkipRelative(-10_000L)
                            nudgeVinyl(forward = false)
                            if (cafeRoomState.isInRoom) {
                                val target = (state.positionMs - 10_000L).coerceAtLeast(0L)
                                vinylCafeManager?.publishPlayback(
                                    isPlaying = state.isPlaying,
                                    positionMs = target,
                                    track = track,
                                )
                            }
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
                        onClick = {
                            if (track != null) {
                                onTogglePlayPause()
                                if (cafeRoomState.isInRoom) {
                                    vinylCafeManager?.publishPlayback(
                                        isPlaying = !state.isPlaying,
                                        positionMs = state.positionMs,
                                        track = track,
                                    )
                                }
                            } else {
                                onPickFile()
                            }
                        },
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
                            if (cafeRoomState.isInRoom) {
                                val target =
                                    if (state.durationMs > 0L) {
                                        (state.positionMs + 10_000L).coerceAtMost(state.durationMs)
                                    } else {
                                        state.positionMs + 10_000L
                                    }
                                vinylCafeManager?.publishPlayback(
                                    isPlaying = state.isPlaying,
                                    positionMs = target,
                                    track = track,
                                )
                            }
                        },
                        modifier = Modifier.size(touch.min),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Forward10,
                            contentDescription = "Forward 10 seconds",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    IconButton(
                        onClick = onSkipNextTrack,
                        modifier = Modifier.size(touch.min),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SkipNext,
                            contentDescription = "Next track",
                            tint = MaterialTheme.colorScheme.onBackground,
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(spacing.xs, Alignment.CenterHorizontally),
                ) {
                    Surface(
                        onClick = { onToggleCrackle(!crackleEnabled) },
                        shape = RoundedCornerShape(radius.pill),
                        color =
                            if (crackleEnabled) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surface.copy(alpha = 0.78f)
                            },
                        modifier = Modifier.heightIn(min = 42.dp),
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 12.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "Crackle",
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 1,
                                color =
                                    if (crackleEnabled) {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                            )
                        }
                    }
                    Surface(
                        onClick = {
                            showLyrics = !showLyrics
                            if (showLyrics) showQueue = false
                        },
                        shape = RoundedCornerShape(radius.pill),
                        color =
                            if (showLyrics) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surface.copy(alpha = 0.78f)
                            },
                        modifier = Modifier.heightIn(min = 42.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Lyrics,
                                contentDescription = null,
                                tint =
                                    if (showLyrics) {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = "Lyrics",
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 1,
                                color =
                                    if (showLyrics) {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                            )
                        }
                    }
                    Surface(
                        onClick = {
                            showQueue = !showQueue
                            if (showQueue) showLyrics = false
                        },
                        shape = RoundedCornerShape(radius.pill),
                        color =
                            if (showQueue) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surface.copy(alpha = 0.78f)
                            },
                        modifier = Modifier.heightIn(min = 42.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.QueueMusic,
                                contentDescription = null,
                                tint =
                                    if (showQueue) {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = if (state.queue.size > 1) "Queue (${state.queue.size})" else "Queue",
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 1,
                                color =
                                    if (showQueue) {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                            )
                        }
                    }
                    Surface(
                        onClick = { showCafeSheet = true },
                        shape = RoundedCornerShape(radius.pill),
                        color =
                            if (cafeRoomState.isInRoom) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surface.copy(alpha = 0.78f)
                            },
                        modifier = Modifier.heightIn(min = 42.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Groups,
                                contentDescription = "Vinyl Cafe",
                                tint =
                                    if (cafeRoomState.isInRoom) {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text =
                                    if (cafeRoomState.isInRoom) {
                                        "Cafe · ${cafeRoomState.members.size}"
                                    } else {
                                        "Cafe"
                                    },
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 1,
                                color =
                                    if (cafeRoomState.isInRoom) {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                            )
                            if (cafeRoomState.unreadCount > 0) {
                                Box(
                                    modifier =
                                        Modifier
                                            .size(6.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.primary),
                                )
                            }
                        }
                    }
                }

                if (cafeRoomState.isInRoom && cafeRoomState.latestMessage != null) {
                    CafeMessageTicker(
                        message = cafeRoomState.latestMessage,
                        unreadCount = cafeRoomState.unreadCount,
                        onOpenChat = { showCafeSheet = true },
                    )
                }
            }
        }

        // In-window Vinyl Cafe room/chat overlay
        VinylCafeSheet(
            visible = showCafeSheet,
            roomState = cafeRoomState,
            isSignedIn = !currentUserId.isNullOrBlank(),
            defaultDisplayName = currentDisplayName,
            currentUserId = currentUserId,
            currentTrackTitle = track?.title,
            onCreateRoom = { roomName, displayName ->
                vinylCafeManager?.createRoom(
                    roomName = roomName,
                    uid = currentUserId.orEmpty(),
                    displayName = displayName,
                    currentTrack = track,
                    isPlaying = state.isPlaying,
                    positionMs = state.positionMs,
                )
            },
            onJoinRoom = { code, displayName ->
                vinylCafeManager?.joinRoom(
                    rawCode = code,
                    uid = currentUserId.orEmpty(),
                    displayName = displayName,
                    currentTrack = track,
                )
            },
            onLeaveRoom = { vinylCafeManager?.leaveRoom() },
            onSwitchRoomTrack = {
                if (track != null) {
                    vinylCafeManager?.switchRoomTrack(
                        track = track,
                        isPlaying = state.isPlaying,
                        positionMs = state.positionMs,
                    )
                }
            },
            onSendReaction = { glyph -> vinylCafeManager?.sendReaction(glyph) },
            onSendMessage = { text -> vinylCafeManager?.sendMessage(text) },
            onClearError = { vinylCafeManager?.clearError() },
            onDismiss = { showCafeSheet = false },
        )

        // Subtle floating silent reactions rendered above both vinyl and open Cafe sheet
        if (cafeRoomState.isInRoom) {
            FloatingCafeReactionOverlay(
                reaction = cafeRoomState.latestReaction,
                modifier =
                    Modifier
                        .align(Alignment.Center)
                        .padding(top = 60.dp),
            )
        }
    }
}

@Composable
private fun SyncedLyricsPanel(
    positionMs: Long,
    lyrics: Lyrics?,
    isLoading: Boolean,
    errorMessage: String?,
    hasTrack: Boolean,
    onSeekTo: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = MusicMindTheme.spacing
    val syncedLines = remember(lyrics?.syncedLyrics) { LrcParser.parse(lyrics?.syncedLyrics) }
    val activeIdx = remember(syncedLines, positionMs) { LrcParser.activeLineIndex(syncedLines, positionMs) }
    val listState = rememberLazyListState()

    LaunchedEffect(activeIdx) {
        if (activeIdx >= 0 && syncedLines.isNotEmpty()) {
            listState.animateScrollToItem(index = (activeIdx - 2).coerceAtLeast(0))
        }
    }

    GlassPanel(modifier = modifier) {
        Box(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(horizontal = spacing.xl, vertical = spacing.lg),
            contentAlignment = Alignment.Center,
        ) {
            when {
                !hasTrack -> {
                    Text(
                        text = "Load a track to view synced lyrics.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }

                isLoading -> {
                    CircularProgressIndicator(modifier = Modifier.size(28.dp))
                }

                syncedLines.isNotEmpty() -> {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(vertical = spacing.lg),
                        verticalArrangement = Arrangement.spacedBy(spacing.md),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        itemsIndexed(syncedLines) { idx, line ->
                            val isCurrent = idx == activeIdx
                            Text(
                                text = line.text,
                                style =
                                    if (isCurrent) {
                                        MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
                                    } else {
                                        MaterialTheme.typography.bodyMedium
                                    },
                                color =
                                    if (isCurrent) {
                                        MaterialTheme.colorScheme.onBackground
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                                    },
                                textAlign = TextAlign.Center,
                                modifier =
                                    Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { onSeekTo(line.timestampMs) }
                                        .padding(horizontal = spacing.xs, vertical = 4.dp),
                            )
                        }
                    }
                }

                !lyrics?.plainLyrics.isNullOrBlank() -> {
                    Column(
                        modifier =
                            Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState()),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = lyrics?.plainLyrics.orEmpty(),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center,
                        )
                    }
                }

                else -> {
                    Text(
                        text = errorMessage ?: "No synced lyrics found on LRCLIB.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }
}

/**
 * Minimal Apple Music-style scrubber: thin translucent pill track with no resting knob
 * that expands smoothly, brightens, and shows a floating time tooltip while dragging.
 */
@Composable
private fun AppleMusicScrubber(
    progress: Float,
    positionMs: Long,
    durationMs: Long,
    accentTint: Color,
    onSeekTo: (Long) -> Unit,
    modifier: Modifier = Modifier,
    onTextPrimary: Color = MaterialTheme.colorScheme.onBackground,
    onTextMuted: Color = MaterialTheme.colorScheme.onSurfaceVariant,
) {
    val onBg = onTextPrimary
    val onMuted = onTextMuted
    val currentDuration by rememberUpdatedState(durationMs)
    val currentOnSeek by rememberUpdatedState(onSeekTo)

    var isDragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(progress.coerceIn(0f, 1f)) }

    val displayFraction = if (isDragging) dragFraction else progress.coerceIn(0f, 1f)
    val displayPositionMs =
        if (isDragging && durationMs > 0L) {
            (dragFraction * durationMs).toLong()
        } else {
            positionMs
        }

    val trackHeight by animateDpAsState(
        targetValue = if (isDragging) 10.dp else 4.dp,
        animationSpec = tween(durationMillis = 160),
        label = "scrubber_height",
    )
    val fillColor =
        if (isDragging) {
            lerp(onBg, accentTint, 0.10f)
        } else {
            lerp(onBg, accentTint, 0.28f).copy(alpha = 0.88f)
        }
    val trackBgColor = onBg.copy(alpha = if (isDragging) 0.24f else 0.16f)

    Column(modifier = modifier.fillMaxWidth()) {
        BoxWithConstraints(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .height(36.dp)
                    .pointerInput(Unit) {
                        detectTapGestures { offset ->
                            if (currentDuration <= 0L || size.width <= 0) return@detectTapGestures
                            val frac = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                            currentOnSeek((frac * currentDuration).toLong())
                        }
                    }
                    .pointerInput(Unit) {
                        detectHorizontalDragGestures(
                            onDragStart = { offset ->
                                if (currentDuration <= 0L || size.width <= 0) return@detectHorizontalDragGestures
                                isDragging = true
                                dragFraction = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                            },
                            onDragEnd = {
                                if (isDragging && currentDuration > 0L) {
                                    currentOnSeek((dragFraction * currentDuration).toLong())
                                }
                                isDragging = false
                            },
                            onDragCancel = { isDragging = false },
                            onHorizontalDrag = { change, _ ->
                                if (currentDuration <= 0L || size.width <= 0) return@detectHorizontalDragGestures
                                change.consume()
                                dragFraction = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
                            },
                        )
                    },
            contentAlignment = Alignment.Center,
        ) {
            val density = LocalDensity.current
            val widthPx = with(density) { maxWidth.toPx() }

            // Floating scrub time tooltip visible only while dragging
            if (isDragging && durationMs > 0L) {
                val pillWidthPx = with(density) { 48.dp.toPx() }
                val rawX = (displayFraction * widthPx - pillWidthPx / 2f)
                val clampedX = rawX.coerceIn(0f, (widthPx - pillWidthPx).coerceAtLeast(0f))
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                    modifier =
                        Modifier
                            .align(Alignment.TopStart)
                            .offset { IntOffset(clampedX.roundToInt(), -with(density) { 20.dp.roundToPx() }) },
                ) {
                    Text(
                        text = formatTimestamp(displayPositionMs),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = onBg,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }
            }

            // Pill track (no resting knob)
            Box(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .height(trackHeight)
                        .clip(RoundedCornerShape(50))
                        .background(trackBgColor),
            ) {
                Box(
                    modifier =
                        Modifier
                            .fillMaxWidth(displayFraction.coerceIn(0f, 1f))
                            .height(trackHeight)
                            .clip(RoundedCornerShape(50))
                            .background(fillColor),
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = formatTimestamp(displayPositionMs),
                style = MaterialTheme.typography.labelSmall,
                color = if (isDragging) onBg else onMuted,
            )
            Text(
                text = formatTimestamp(durationMs),
                style = MaterialTheme.typography.labelSmall,
                color = onMuted,
            )
        }
    }
}

@Composable
private fun QueuePanel(
    queue: List<LocalTrack>,
    currentIndex: Int,
    isShuffleEnabled: Boolean,
    onPlayIndex: (Int) -> Unit,
    onToggleShuffle: () -> Unit,
    onMoveItem: (Int, Int) -> Unit,
    onRemoveItem: (Int) -> Unit,
    onAddTracks: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = MusicMindTheme.spacing
    val radius = MusicMindTheme.radius
    val touch = MusicMindTheme.touch

    GlassPanel(modifier = modifier) {
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(horizontal = spacing.md, vertical = spacing.sm),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = if (queue.isEmpty()) "Queue" else "Up next · ${queue.size}",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(spacing.xs),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        onClick = onToggleShuffle,
                        shape = RoundedCornerShape(radius.pill),
                        color =
                            if (isShuffleEnabled) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
                            },
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = spacing.sm, vertical = spacing.xxs + 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Shuffle,
                                contentDescription = "Toggle shuffle",
                                tint =
                                    if (isShuffleEnabled) {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = "Shuffle",
                                style = MaterialTheme.typography.labelSmall,
                                color =
                                    if (isShuffleEnabled) {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                            )
                        }
                    }
                    IconButton(
                        onClick = onAddTracks,
                        modifier = Modifier.size(touch.min),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = "Add tracks to queue",
                            tint = MaterialTheme.colorScheme.onBackground,
                        )
                    }
                }
            }

            if (queue.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "Tap + to add songs, albums, or mixes.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    itemsIndexed(queue, key = { idx, t -> "${t.uriString}-$idx" }) { idx, item ->
                        val isCurrent = idx == currentIndex
                        Row(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(
                                        if (isCurrent) {
                                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                                        } else {
                                            Color.Transparent
                                        },
                                    )
                                    .clickable { onPlayIndex(idx) }
                                    .padding(start = spacing.xs, end = 2.dp, top = 4.dp, bottom = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.title,
                                    style =
                                        if (isCurrent) {
                                            MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold)
                                        } else {
                                            MaterialTheme.typography.bodyMedium
                                        },
                                    color =
                                        if (isCurrent) {
                                            MaterialTheme.colorScheme.onBackground
                                        } else {
                                            MaterialTheme.colorScheme.onSurface
                                        },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = item.artist,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            if (idx > 0) {
                                IconButton(
                                    onClick = { onMoveItem(idx, idx - 1) },
                                    modifier = Modifier.size(32.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ArrowUpward,
                                        contentDescription = "Move up",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                            }
                            if (idx < queue.lastIndex) {
                                IconButton(
                                    onClick = { onMoveItem(idx, idx + 1) },
                                    modifier = Modifier.size(32.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ArrowDownward,
                                        contentDescription = "Move down",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                            }
                            IconButton(
                                onClick = { onRemoveItem(idx) },
                                modifier = Modifier.size(32.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Remove from queue",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SleeveFallbackCard(
    label: String,
    title: String,
    subtitle: String,
    detail: String,
) {
    val spacing = MusicMindTheme.spacing
    val radius = MusicMindTheme.radius
    GlassPanel(
        modifier = Modifier.size(292.dp),
        cornerRadius = radius.card,
    ) {
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(spacing.lg),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Column(verticalArrangement = Arrangement.spacedBy(spacing.xxs)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (subtitle.isNotBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Text(
                text = detail,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

fun formatTimestamp(ms: Long): String {
    val totalSeconds = (ms / 1000L).coerceAtLeast(0L)
    val minutes = totalSeconds / 60L
    val seconds = totalSeconds % 60L
    return "%02d:%02d".format(minutes, seconds)
}
