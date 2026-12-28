package com.raincoatmouse.musicmind.feature.album

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.raincoatmouse.musicmind.domain.model.Album
import com.raincoatmouse.musicmind.domain.model.Lyrics
import com.raincoatmouse.musicmind.domain.model.Track
import com.raincoatmouse.musicmind.domain.repository.AlbumRepository
import com.raincoatmouse.musicmind.ui.components.EditorialDivider
import com.raincoatmouse.musicmind.ui.components.GlassPanel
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
) {
    val spacing = MusicMindTheme.spacing
    val radius = MusicMindTheme.radius
    val touch = MusicMindTheme.touch
    val bgColor = MaterialTheme.colorScheme.background
    val scope = rememberCoroutineScope()

    var isLoading by remember(albumId) { mutableStateOf(initialAlbum == null || initialAlbum.tracks.isEmpty()) }
    var errorMessage by remember(albumId) { mutableStateOf<String?>(null) }
    var album by remember(albumId) { mutableStateOf(initialAlbum) }

    var activeLyricsTrack by remember { mutableStateOf<Track?>(null) }
    var lyricsLoading by remember { mutableStateOf(false) }
    var lyricsData by remember { mutableStateOf<Lyrics?>(null) }
    var lyricsError by remember { mutableStateOf<String?>(null) }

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

                Column(
                    modifier =
                        Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = spacing.lg)
                            .padding(top = spacing.sm, bottom = spacing.xxl),
                    verticalArrangement = Arrangement.spacedBy(spacing.lg),
                ) {
                    // Compact top navigation bar
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Surface(
                            onClick = onBack,
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.8f),
                            modifier = Modifier.size(touch.min),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = "Back",
                                    tint = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                        Surface(
                            onClick = { loadAlbum(forceRefresh = true) },
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.8f),
                            modifier = Modifier.size(touch.min),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = "Refresh tracklist",
                                    tint = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    }

                    // Album art + title, artist, year & total runtime
                    val totalRuntimeMs = currentAlbum.tracks.mapNotNull { it.durationMs }.sum()
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(spacing.md),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        com.raincoatmouse.musicmind.ui.components.AlbumCoverImage(
                            albumId = currentAlbum.id,
                            tags = currentAlbum.genres,
                            coverUrl = currentAlbum.coverUrl,
                            contentDescription = "${currentAlbum.title} cover art",
                            modifier =
                                Modifier
                                    .size(92.dp)
                                    .clip(RoundedCornerShape(radius.card)),
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(spacing.xxs),
                        ) {
                            Text(
                                text = currentAlbum.title,
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.onBackground,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = currentAlbum.artistName,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.clickable { onOpenArtist(currentAlbum.artistName) },
                            )
                            val meta =
                                listOfNotNull(
                                    currentAlbum.releaseYear?.toString(),
                                    totalRuntimeMs.takeIf { it > 0L }?.let { formatTotalRuntime(it) },
                                    currentAlbum.tracks.size.takeIf { it > 0 }?.let { "$it tracks" },
                                ).joinToString(" · ")
                            if (meta.isNotBlank()) {
                                Text(
                                    text = meta,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }

                    // Save to list button
                    Button(
                        onClick = { onSaveAlbum(currentAlbum.id) },
                        shape = RoundedCornerShape(radius.pill),
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .heightIn(min = touch.primaryButtonHeight),
                    ) {
                        Icon(
                            imageVector = androidx.compose.material.icons.Icons.Rounded.BookmarkBorder,
                            contentDescription = null,
                        )
                        Spacer(modifier = Modifier.width(spacing.xs))
                        Text("Save to list")
                    }

                    // Genre tags
                    if (currentAlbum.genres.isNotEmpty()) {
                        com.raincoatmouse.musicmind.ui.components.GenreTagRow(tags = currentAlbum.genres)
                    }

                    // Tracklist (tap any track for LRCLIB lyrics)
                    Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
                        Text(
                            text = "Tracklist",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        GlassPanel(modifier = Modifier.fillMaxWidth()) {
                            when {
                                isLoading && currentAlbum.tracks.isEmpty() -> {
                                    TracklistSkeleton()
                                }

                                currentAlbum.tracks.isEmpty() -> {
                                    Text(
                                        text = "Couldn't load tracklist yet — tap refresh above to retry.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(spacing.md),
                                    )
                                }

                                else -> {
                                    Column(modifier = Modifier.padding(horizontal = spacing.md)) {
                                        currentAlbum.tracks.forEachIndexed { index, track ->
                                            Row(
                                                modifier =
                                                    Modifier
                                                        .fillMaxWidth()
                                                        .heightIn(min = touch.listRowMin)
                                                        .clickable { openLyricsFor(track) }
                                                        .padding(vertical = spacing.xs),
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                Text(
                                                    text = track.number.toString(),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.width(28.dp),
                                                )
                                                Text(
                                                    text = track.title,
                                                    style = MaterialTheme.typography.bodyLarge,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f),
                                                )
                                                track.durationMs?.let { ms ->
                                                    Spacer(modifier = Modifier.width(spacing.sm))
                                                    Text(
                                                        text = formatDuration(ms),
                                                        style = MaterialTheme.typography.labelSmall,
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
                        }
                    }

                    // Credits
                    // Credits (shows MusicBrainz relations or falls back cleanly to core artist/recording info)
                    val displayCredits =
                        currentAlbum.credits.ifEmpty {
                            listOfNotNull(
                                com.raincoatmouse.musicmind.domain.model.Credit(
                                    role = "Artist",
                                    personName = currentAlbum.artistName,
                                ),
                                currentAlbum.recordedAt?.takeIf { it.isNotBlank() }?.let {
                                    com.raincoatmouse.musicmind.domain.model.Credit(
                                        role = "Recorded",
                                        personName = it,
                                    )
                                },
                            )
                        }
                    Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
                        Text(
                            text = "Credits",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        GlassPanel(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(horizontal = spacing.md)) {
                                displayCredits.forEachIndexed { index, credit ->
                                    Row(
                                        modifier =
                                            Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = spacing.sm),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Text(
                                            text = credit.role,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(end = spacing.md),
                                        )
                                        Text(
                                            text = credit.personName,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    if (index < displayCredits.lastIndex) {
                                        EditorialDivider()
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Full-screen Lyrics Overlay powered by LRCLIB + Room cache
        activeLyricsTrack?.let { track ->
            Box(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .background(bgColor.copy(alpha = 0.96f)),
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
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onBackground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = album?.artistName.orEmpty(),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        IconButton(
                            onClick = { activeLyricsTrack = null },
                            modifier = Modifier.size(touch.min),
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = "Close lyrics")
                        }
                    }
                    Spacer(modifier = Modifier.height(spacing.md))
                    EditorialDivider()
                    Spacer(modifier = Modifier.height(spacing.lg))

                    Box(
                        modifier =
                            Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                    ) {
                        when {
                            lyricsLoading -> {
                                CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                            }

                            lyricsError != null -> {
                                Text(
                                    text = lyricsError.orEmpty(),
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.align(Alignment.Center),
                                )
                            }

                            else -> {
                                val text =
                                    lyricsData?.plainLyrics
                                        ?.takeIf { it.isNotBlank() }
                                        ?: com.raincoatmouse.musicmind.core.common.LrcParser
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
                                        style = MaterialTheme.typography.headlineMedium,
                                        color = MaterialTheme.colorScheme.onBackground,
                                    )
                                    Spacer(modifier = Modifier.height(spacing.xl))
                                    if (!writerNames.isNullOrBlank()) {
                                        Text(
                                            text = "Written by $writerNames",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                        Spacer(modifier = Modifier.height(spacing.xxs))
                                    }
                                    Text(
                                        text = "Source: ${lyricsData?.source ?: "LRCLIB"} · cached offline",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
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

    Column(modifier = Modifier.padding(horizontal = spacing.md, vertical = spacing.xs)) {
        repeat(6) { idx ->
            Row(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = MusicMindTheme.touch.listRowMin)
                        .padding(vertical = spacing.xs),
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
