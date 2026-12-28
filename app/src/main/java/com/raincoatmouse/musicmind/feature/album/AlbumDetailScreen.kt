package com.raincoatmouse.musicmind.feature.album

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
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.raincoatmouse.musicmind.domain.model.Album
import com.raincoatmouse.musicmind.domain.model.Lyrics
import com.raincoatmouse.musicmind.domain.model.Track
import com.raincoatmouse.musicmind.domain.repository.AlbumRepository
import com.raincoatmouse.musicmind.ui.components.EditorialDivider
import com.raincoatmouse.musicmind.ui.components.GenreTagRow
import com.raincoatmouse.musicmind.ui.components.GlassPanel
import com.raincoatmouse.musicmind.ui.components.localCoverResForAlbum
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

    var isLoading by remember(albumId) { mutableStateOf(initialAlbum == null) }
    var errorMessage by remember(albumId) { mutableStateOf<String?>(null) }
    var album by remember(albumId) { mutableStateOf(initialAlbum) }

    var activeLyricsTrack by remember { mutableStateOf<Track?>(null) }
    var lyricsLoading by remember { mutableStateOf(false) }
    var lyricsData by remember { mutableStateOf<Lyrics?>(null) }
    var lyricsError by remember { mutableStateOf<String?>(null) }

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
                val fallbackRes = localCoverResForAlbum(currentAlbum.id, currentAlbum.genres)

                Column(
                    modifier =
                        Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(bottom = spacing.xxl),
                ) {
                    // Top blurred cover header + floating back button + crisp cover
                    Box(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .height(320.dp),
                    ) {
                        if (!currentAlbum.coverUrl.isNullOrBlank()) {
                            AsyncImage(
                                model = currentAlbum.coverUrl,
                                contentDescription = "${currentAlbum.title} cover art",
                                placeholder = painterResource(id = fallbackRes),
                                error = painterResource(id = fallbackRes),
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                        } else {
                            Image(
                                painter = painterResource(id = fallbackRes),
                                contentDescription = "${currentAlbum.title} cover art",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                        }

                        Box(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .height(140.dp)
                                    .align(Alignment.BottomCenter)
                                    .background(
                                        Brush.verticalGradient(
                                            colors =
                                                listOf(
                                                    Color.Transparent,
                                                    bgColor.copy(alpha = 0.55f),
                                                    bgColor,
                                                ),
                                        ),
                                    ),
                        )

                        Row(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = spacing.md, vertical = spacing.sm),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Surface(
                                onClick = onBack,
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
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
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
                                modifier = Modifier.size(touch.min),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.Refresh,
                                        contentDescription = "Refresh from MusicBrainz",
                                        tint = MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                            }
                        }

                        Column(
                            modifier =
                                Modifier
                                    .align(Alignment.BottomStart)
                                    .padding(horizontal = spacing.lg, vertical = spacing.sm),
                            verticalArrangement = Arrangement.spacedBy(spacing.xxs),
                        ) {
                            Text(
                                text = currentAlbum.title,
                                style = MaterialTheme.typography.displaySmall,
                                color = MaterialTheme.colorScheme.onBackground,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text =
                                    listOfNotNull(
                                        currentAlbum.artistName,
                                        currentAlbum.releaseYear?.toString(),
                                    ).joinToString(" · "),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.clickable { onOpenArtist(currentAlbum.artistName) },
                            )
                        }
                    }

                    Column(
                        modifier = Modifier.padding(horizontal = spacing.lg),
                        verticalArrangement = Arrangement.spacedBy(spacing.lg),
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(spacing.xs),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Button(
                                onClick = { onSaveAlbum(currentAlbum.id) },
                                shape = RoundedCornerShape(radius.pill),
                                colors =
                                    ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.primary,
                                        contentColor = MaterialTheme.colorScheme.onPrimary,
                                    ),
                                modifier =
                                    Modifier
                                        .weight(1f)
                                        .heightIn(min = touch.primaryButtonHeight),
                            ) {
                                Icon(Icons.Rounded.BookmarkBorder, contentDescription = null)
                                Spacer(modifier = Modifier.width(spacing.xs))
                                Text("Save")
                            }

                            if (currentAlbum.tracks.isNotEmpty()) {
                                Surface(
                                    onClick = { openLyricsFor(currentAlbum.tracks.first()) },
                                    shape = RoundedCornerShape(radius.pill),
                                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                                    modifier = Modifier.heightIn(min = touch.primaryButtonHeight),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = spacing.lg),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(spacing.xs),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Lyrics,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurface,
                                        )
                                        Text(
                                            text = "Lyrics",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.onSurface,
                                        )
                                    }
                                }
                            }
                        }

                        GenreTagRow(tags = currentAlbum.genres)

                        com.raincoatmouse.musicmind.ui.components.LinerNotesPanel(
                            story = currentAlbum.story ?: currentAlbum.curatorNote,
                            listenFor = currentAlbum.listenFor,
                            bestMoment = currentAlbum.bestMoment,
                            recordedAt = currentAlbum.recordedAt,
                        )

                        // Tracklist (tap any track for LRCLIB lyrics)
                        Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
                            Text(
                                text = "Tracklist",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onBackground,
                            )
                            GlassPanel(modifier = Modifier.fillMaxWidth()) {
                                if (currentAlbum.tracks.isEmpty()) {
                                    Text(
                                        text = "Connect to the internet to fetch the tracklist from MusicBrainz.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(spacing.md),
                                    )
                                } else {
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

                        // Credits
                        if (currentAlbum.credits.isNotEmpty()) {
                            Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
                                Text(
                                    text = "Credits",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onBackground,
                                )
                                GlassPanel(modifier = Modifier.fillMaxWidth()) {
                                    Column(modifier = Modifier.padding(horizontal = spacing.md)) {
                                        currentAlbum.credits.forEachIndexed { index, credit ->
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
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                            }
                                            if (index < currentAlbum.credits.lastIndex) {
                                                EditorialDivider()
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        TextButton(
                            onClick = { onOpenArtist(currentAlbum.artistName) },
                            modifier = Modifier.heightIn(min = touch.min),
                        ) {
                            Text("Explore ${currentAlbum.artistName} ›")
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

private fun formatDuration(durationMs: Long): String {
    val totalSeconds = (durationMs / 1000L).coerceAtLeast(0L)
    val minutes = totalSeconds / 60L
    val seconds = totalSeconds % 60L
    return "%d:%02d".format(minutes, seconds)
}
