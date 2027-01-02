package com.raincoatmouse.musicmind.feature.album

import android.graphics.drawable.BitmapDrawable
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.raincoatmouse.musicmind.R
import com.raincoatmouse.musicmind.core.common.LrcParser
import com.raincoatmouse.musicmind.domain.model.Album
import com.raincoatmouse.musicmind.domain.model.Credit
import com.raincoatmouse.musicmind.domain.model.Lyrics
import com.raincoatmouse.musicmind.domain.model.Track
import com.raincoatmouse.musicmind.domain.repository.AlbumRepository
import com.raincoatmouse.musicmind.ui.components.EditorialDivider
import com.raincoatmouse.musicmind.ui.livingcovers.LivingPalette
import com.raincoatmouse.musicmind.ui.theme.MusicMindTheme
import kotlinx.coroutines.launch

@Composable
fun AlbumDetailScreen(
    albumId: String,
    albumRepository: AlbumRepository,
    onSaveAlbum: (String) -> Unit,
    onOpenArtist: (String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    initialAlbum: Album? = null,
    onListenClick: ((Album) -> Unit)? = null,
) {
    val spacing = MusicMindTheme.spacing
    val radius = MusicMindTheme.radius
    val touch = MusicMindTheme.touch
    val bgColor = MaterialTheme.colorScheme.background
    val isDarkTheme = bgColor.luminance() < 0.5f
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var isLoading by remember(albumId) { mutableStateOf(initialAlbum == null || initialAlbum.tracks.isEmpty()) }
    var errorMessage by remember(albumId) { mutableStateOf<String?>(null) }
    var album by remember(albumId) { mutableStateOf(initialAlbum) }
    var coverPalette by remember(albumId, isDarkTheme) {
        mutableStateOf(LivingPalette.defaultFor(isDarkTheme))
    }

    var activeLyricsTrack by remember { mutableStateOf<Track?>(null) }
    var lyricsLoading by remember { mutableStateOf(false) }
    var lyricsData by remember { mutableStateOf<Lyrics?>(null) }
    var lyricsError by remember { mutableStateOf<String?>(null) }
    var lyricsFontStep by remember { mutableIntStateOf(1) }

    // System Back closes the lyrics overlay instead of popping back to Spotlight
    BackHandler(enabled = activeLyricsTrack != null) {
        activeLyricsTrack = null
    }

    fun loadAlbum(forceRefresh: Boolean = false) {
        scope.launch {
            isLoading = true
            errorMessage = null
            albumRepository.getAlbumDetail(albumId, forceRefresh = forceRefresh)
                .onSuccess { album = it }
                .onFailure { errorMessage = it.message ?: "Couldn't load album details." }
            isLoading = false
        }
    }

    fun openLyricsFor(track: Track) {
        val current = album ?: return
        activeLyricsTrack = track
        lyricsData = null
        lyricsError = null
        lyricsLoading = true
        scope.launch {
            albumRepository.getLyrics(track, current.artistName, current.title)
                .onSuccess { lyricsData = it }
                .onFailure { lyricsError = "Lyrics unavailable offline or not found on LRCLIB." }
            lyricsLoading = false
        }
    }

    LaunchedEffect(albumId) {
        loadAlbum(forceRefresh = false)
    }

    Box(
        modifier =
            modifier
                .fillMaxSize()
                .background(bgColor),
    ) {
        when {
            isLoading && album == null -> {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
            }

            errorMessage != null && album == null -> {
                Column(
                    modifier =
                        Modifier
                            .align(Alignment.Center)
                            .padding(horizontal = spacing.xl),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(spacing.sm),
                ) {
                    Text(
                        text = "Couldn't load album",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = errorMessage.orEmpty(),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Button(
                        onClick = { loadAlbum(forceRefresh = true) },
                        shape = RoundedCornerShape(radius.pill),
                        modifier = Modifier.heightIn(min = touch.min),
                    ) {
                        Text("Retry")
                    }
                }
            }

            album != null -> {
                val currentAlbum = album!!
                val scrollState = rememberScrollState()
                val stickyThresholdPx = with(LocalDensity.current) { 260.dp.toPx() }
                val showStickyTitle by remember {
                    derivedStateOf { scrollState.value > stickyThresholdPx }
                }

                Column(modifier = Modifier.fillMaxSize()) {
                    // Compact pinned top bar: Back, fading title on scroll, Play or Refresh
                    Column(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .background(bgColor),
                    ) {
                        Row(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = spacing.sm, vertical = spacing.xs),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            IconButton(
                                onClick = onBack,
                                modifier = Modifier.size(touch.min),
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = "Back",
                                    tint = MaterialTheme.colorScheme.onBackground,
                                )
                            }
                            Box(modifier = Modifier.weight(1f)) {
                                androidx.compose.animation.AnimatedVisibility(
                                    visible = showStickyTitle,
                                    enter = fadeIn(tween(180)),
                                    exit = fadeOut(tween(140)),
                                ) {
                                    Text(
                                        text = currentAlbum.title,
                                        style = MaterialTheme.typography.titleLarge,
                                        color = MaterialTheme.colorScheme.onBackground,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(horizontal = spacing.xs),
                                    )
                                }
                            }
                            if (showStickyTitle && onListenClick != null) {
                                Surface(
                                    onClick = { onListenClick(currentAlbum) },
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier =
                                        Modifier
                                            .padding(end = spacing.xs)
                                            .size(38.dp),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Rounded.PlayArrow,
                                            contentDescription = "Listen",
                                            tint = MaterialTheme.colorScheme.onPrimary,
                                            modifier = Modifier.size(20.dp),
                                        )
                                    }
                                }
                            } else {
                                IconButton(
                                    onClick = { loadAlbum(forceRefresh = true) },
                                    modifier = Modifier.size(touch.min),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Refresh,
                                        contentDescription = "Refresh tracklist",
                                        tint = MaterialTheme.colorScheme.onBackground,
                                    )
                                }
                            }
                        }
                        if (showStickyTitle) {
                            EditorialDivider()
                        }
                    }

                    Column(
                        modifier =
                            Modifier
                                .weight(1f)
                                .verticalScroll(scrollState)
                                .padding(horizontal = spacing.lg)
                                .padding(top = spacing.xs, bottom = spacing.xxl),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        // Centered framed square cover art (also extracts palette for Lyrics Reader)
                        AsyncImage(
                            model =
                                ImageRequest.Builder(context)
                                    .data(currentAlbum.coverUrl)
                                    .allowHardware(false)
                                    .crossfade(true)
                                    .build(),
                            contentDescription = "${currentAlbum.title} cover art",
                            placeholder = painterResource(id = R.drawable.ic_launcher_foreground),
                            error = painterResource(id = R.drawable.ic_launcher_foreground),
                            contentScale = ContentScale.Crop,
                            onSuccess = { state ->
                                val bmp = (state.result.drawable as? BitmapDrawable)?.bitmap
                                coverPalette =
                                    LivingPalette.extract(
                                        cacheKey = currentAlbum.id,
                                        bitmap = bmp,
                                        fallbackIsDark = isDarkTheme,
                                    )
                            },
                            modifier =
                                Modifier
                                    .size(216.dp)
                                    .clip(RoundedCornerShape(radius.card))
                                    .background(MaterialTheme.colorScheme.surfaceVariant),
                        )

                        Spacer(modifier = Modifier.height(spacing.lg))

                        Text(
                            text = currentAlbum.title,
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )

                        Spacer(modifier = Modifier.height(spacing.xxs))

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier =
                                Modifier
                                    .clip(RoundedCornerShape(radius.pill))
                                    .clickable { onOpenArtist(currentAlbum.artistName) }
                                    .padding(horizontal = spacing.xs, vertical = spacing.xxs),
                        ) {
                            Text(
                                text = currentAlbum.artistName,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onBackground,
                            )
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp),
                            )
                        }

                        // Compact single metadata line: 1993 · 42 min · 12 tracks · grunge
                        val totalRuntimeMs = currentAlbum.tracks.mapNotNull { it.durationMs }.sum()
                        val meta =
                            listOfNotNull(
                                currentAlbum.releaseYear?.toString(),
                                totalRuntimeMs.takeIf { it > 0L }?.let { formatTotalRuntime(it) },
                                currentAlbum.tracks.size.takeIf { it > 0 }?.let { "$it tracks" },
                                currentAlbum.genres.firstOrNull(),
                            ).joinToString(" · ")
                        if (meta.isNotBlank()) {
                            Spacer(modifier = Modifier.height(spacing.xxs))
                            Text(
                                text = meta,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }

                        Spacer(modifier = Modifier.height(spacing.lg))

                        // Balanced Listen + Save action pills
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(spacing.xs),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (onListenClick != null) {
                                Button(
                                    onClick = { onListenClick(currentAlbum) },
                                    shape = RoundedCornerShape(radius.pill),
                                    modifier =
                                        Modifier
                                            .weight(1f)
                                            .heightIn(min = touch.primaryButtonHeight),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.PlayArrow,
                                        contentDescription = null,
                                        modifier = Modifier.size(20.dp),
                                    )
                                    Spacer(modifier = Modifier.width(spacing.xxs))
                                    Text(
                                        text = "Listen",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                    )
                                }
                                Surface(
                                    onClick = { onSaveAlbum(currentAlbum.id) },
                                    shape = RoundedCornerShape(radius.pill),
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    modifier = Modifier.heightIn(min = touch.primaryButtonHeight),
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.padding(horizontal = spacing.xl),
                                    ) {
                                        Text(
                                            text = "Save",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.onSurface,
                                        )
                                    }
                                }
                            } else {
                                Button(
                                    onClick = { onSaveAlbum(currentAlbum.id) },
                                    shape = RoundedCornerShape(radius.pill),
                                    modifier =
                                        Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = touch.primaryButtonHeight),
                                ) {
                                    Text(
                                        text = "Save to list",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(spacing.lg))
                        EditorialDivider()

                        // Flat hairline-divided Tracklist (tap any track for LRCLIB lyrics)
                        when {
                            isLoading && currentAlbum.tracks.isEmpty() -> {
                                TracklistSkeleton()
                            }

                            currentAlbum.tracks.isEmpty() -> {
                                Text(
                                    text = "Couldn't load tracklist yet — tap refresh above to retry.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                    modifier =
                                        Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = spacing.xl),
                                )
                            }

                            else -> {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    currentAlbum.tracks.forEachIndexed { index, track ->
                                        Row(
                                            modifier =
                                                Modifier
                                                    .fillMaxWidth()
                                                    .heightIn(min = touch.listRowMin)
                                                    .clickable { openLyricsFor(track) }
                                                    .padding(vertical = spacing.sm),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Text(
                                                text = track.number.toString(),
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.width(30.dp),
                                            )
                                            Text(
                                                text = track.title,
                                                style = MaterialTheme.typography.bodyLarge,
                                                color = MaterialTheme.colorScheme.onBackground,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f),
                                            )
                                            track.durationMs?.let { ms ->
                                                Spacer(modifier = Modifier.width(spacing.sm))
                                                Text(
                                                    text = formatDuration(ms),
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            }
                                        }
                                        if (index < currentAlbum.tracks.lastIndex) {
                                            EditorialDivider()
                                        }
                                    }
                                }
                            }
                        }

                        // Flat hairline-divided Credits section
                        val displayCredits =
                            currentAlbum.credits.ifEmpty {
                                listOfNotNull(
                                    Credit(
                                        role = "Artist",
                                        personName = currentAlbum.artistName,
                                    ),
                                    currentAlbum.recordedAt?.takeIf { it.isNotBlank() }?.let {
                                        Credit(
                                            role = "Recorded",
                                            personName = it,
                                        )
                                    },
                                )
                            }

                        Spacer(modifier = Modifier.height(spacing.xl))
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.Start,
                        ) {
                            Text(
                                text = "Credits",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onBackground,
                            )
                            Spacer(modifier = Modifier.height(spacing.sm))
                            displayCredits.forEach { credit ->
                                Column(
                                    modifier =
                                        Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = spacing.sm),
                                    verticalArrangement = Arrangement.spacedBy(spacing.xxs),
                                ) {
                                    Text(
                                        text = credit.role,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Text(
                                        text = credit.personName,
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = MaterialTheme.colorScheme.onBackground,
                                    )
                                }
                                EditorialDivider()
                            }
                        }
                    }
                }
            }
        }

        // Full-screen palette-tinted Lyrics Reader powered by LRCLIB + Room cache
        activeLyricsTrack?.let { track ->
            val readerFontSize =
                when (lyricsFontStep) {
                    0 -> 20.sp
                    2 -> 28.sp
                    else -> 24.sp
                }
            val readerLineHeight =
                when (lyricsFontStep) {
                    0 -> 30.sp
                    2 -> 40.sp
                    else -> 35.sp
                }
            val readerDivider = coverPalette.onSurface.copy(alpha = 0.14f)

            Box(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .background(coverPalette.base),
            ) {
                Column(
                    modifier =
                        Modifier
                            .fillMaxSize()
                            .padding(horizontal = spacing.lg, vertical = spacing.md),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = track.title,
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = coverPalette.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = album?.artistName.orEmpty(),
                                style = MaterialTheme.typography.bodyMedium,
                                color = coverPalette.onSurfaceMuted,
                            )
                        }
                        Spacer(modifier = Modifier.width(spacing.xs))
                        Surface(
                            onClick = { lyricsFontStep = (lyricsFontStep + 1) % 3 },
                            shape = RoundedCornerShape(radius.pill),
                            color = coverPalette.onSurface.copy(alpha = 0.14f),
                            modifier = Modifier.heightIn(min = 38.dp),
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = spacing.sm),
                            ) {
                                Text(
                                    text = "Aa",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                    color = coverPalette.onSurface,
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(spacing.xxs))
                        IconButton(
                            onClick = { activeLyricsTrack = null },
                            modifier = Modifier.size(touch.min),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Close lyrics",
                                tint = coverPalette.onSurface,
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(spacing.sm))
                    HorizontalDivider(color = readerDivider)
                    Spacer(modifier = Modifier.height(spacing.lg))

                    Box(
                        modifier =
                            Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                    ) {
                        when {
                            lyricsLoading -> {
                                CircularProgressIndicator(
                                    color = coverPalette.onSurface,
                                    modifier = Modifier.align(Alignment.Center),
                                )
                            }

                            lyricsError != null -> {
                                Text(
                                    text = lyricsError.orEmpty(),
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = coverPalette.onSurfaceMuted,
                                    modifier = Modifier.align(Alignment.Center),
                                )
                            }

                            else -> {
                                val text =
                                    lyricsData?.plainLyrics
                                        ?.takeIf { it.isNotBlank() }
                                        ?: LrcParser
                                            .parse(lyricsData?.syncedLyrics)
                                            .joinToString("\n") { it.text }
                                            .takeIf { it.isNotBlank() }
                                        ?: lyricsData?.syncedLyrics
                                        ?: "No lyrics found for this track."
                                val writerNames =
                                    album?.credits
                                        ?.filter { c ->
                                            val r = c.role.lowercase()
                                            r.contains("writ") || r.contains("lyric") || r.contains("compos") || r.contains("produc")
                                        }
                                        ?.map { it.personName }
                                        ?.distinct()
                                        ?.takeIf { it.isNotEmpty() }
                                        ?.joinToString(", ")
                                        ?: album?.artistName?.takeIf { it.isNotBlank() }
                                Column(
                                    modifier =
                                        Modifier
                                            .fillMaxSize()
                                            .verticalScroll(rememberScrollState()),
                                ) {
                                    Text(
                                        text = text,
                                        style =
                                            MaterialTheme.typography.headlineMedium.copy(
                                                fontSize = readerFontSize,
                                                lineHeight = readerLineHeight,
                                            ),
                                        color = coverPalette.onSurface,
                                    )
                                    Spacer(modifier = Modifier.height(spacing.xl))
                                    if (!writerNames.isNullOrBlank()) {
                                        Text(
                                            text = "Written by $writerNames",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = coverPalette.onSurfaceMuted,
                                        )
                                        Spacer(modifier = Modifier.height(spacing.xxs))
                                    }
                                    Text(
                                        text = "Source: ${lyricsData?.source ?: "LRCLIB"} · cached offline",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = coverPalette.onSurfaceMuted,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TracklistSkeleton() {
    val spacing = MusicMindTheme.spacing
    val pulse = rememberInfiniteTransition(label = "tracklist_skeleton")
    val alpha by pulse.animateFloat(
        initialValue = 0.25f,
        targetValue = 0.6f,
        animationSpec =
            infiniteRepeatable(
                animation = tween(durationMillis = 850),
                repeatMode = RepeatMode.Reverse,
            ),
        label = "skeleton_alpha",
    )
    val barColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = alpha)

    Column(modifier = Modifier.fillMaxWidth()) {
        repeat(6) { idx ->
            Row(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = MusicMindTheme.touch.listRowMin)
                        .padding(vertical = spacing.sm),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier =
                        Modifier
                            .size(width = 18.dp, height = 12.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(barColor),
                )
                Spacer(modifier = Modifier.width(spacing.sm))
                Box(
                    modifier =
                        Modifier
                            .weight(1f)
                            .padding(end = (if (idx % 2 == 0) 48 else 84).dp)
                            .height(14.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(barColor),
                )
                Box(
                    modifier =
                        Modifier
                            .size(width = 34.dp, height = 12.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(barColor),
                )
            }
            if (idx < 5) {
                EditorialDivider()
            }
        }
    }
}

private fun formatDuration(durationMs: Long): String {
    val totalSeconds = (durationMs / 1000L).coerceAtLeast(0L)
    val minutes = totalSeconds / 60L
    val seconds = totalSeconds % 60L
    return "%d:%02d".format(minutes, seconds)
}

private fun formatTotalRuntime(durationMs: Long): String {
    val totalMinutes = ((durationMs + 30_000L) / 60_000L).coerceAtLeast(1L)
    val hours = totalMinutes / 60L
    val minutes = totalMinutes % 60L
    return if (hours > 0L) "$hours hr $minutes min" else "$minutes min"
}
