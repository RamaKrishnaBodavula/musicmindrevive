package com.raincoatmouse.musicmind.feature.artist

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
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.raincoatmouse.musicmind.domain.model.SeedAlbum
import com.raincoatmouse.musicmind.ui.components.AlbumCoverImage
import com.raincoatmouse.musicmind.ui.components.EditorialDivider
import com.raincoatmouse.musicmind.ui.components.GenreTagRow
import com.raincoatmouse.musicmind.ui.components.GlassPanel
import com.raincoatmouse.musicmind.ui.theme.MusicMindTheme

/**
 * Editorial Artist Detail view built from curated catalog facts, sound tags,
 * recording locations, and related albums (ready for optional Last.fm bio enrichment).
 */
@Composable
fun ArtistDetailScreen(
    artistName: String,
    catalogAlbums: List<SeedAlbum>,
    onAlbumClick: (String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = MusicMindTheme.spacing
    val radius = MusicMindTheme.radius
    val touch = MusicMindTheme.touch

    val artistAlbums =
        remember(artistName, catalogAlbums) {
            catalogAlbums.filter { it.artist.equals(artistName, ignoreCase = true) }
        }
    val artistTags =
        remember(artistAlbums) {
            artistAlbums.flatMap { it.tags }.distinct()
        }
    val relatedAlbums =
        remember(artistName, artistTags, catalogAlbums) {
            if (artistTags.isEmpty()) {
                emptyList()
            } else {
                catalogAlbums
                    .filterNot { it.artist.equals(artistName, ignoreCase = true) }
                    .filter { candidate -> candidate.tags.any { it in artistTags } }
                    .take(4)
            }
        }
    val leadStory =
        artistAlbums.firstOrNull { !it.story.isNullOrBlank() }?.story
            ?: artistAlbums.firstOrNull { !it.curatorNote.isNullOrBlank() }?.curatorNote
    val recordedAt = artistAlbums.firstOrNull { !it.recordedAt.isNullOrBlank() }?.recordedAt
    val era =
        artistAlbums.map { it.year }.sorted().let { years ->
            when {
                years.isEmpty() -> null
                years.size == 1 -> years.first().toString()
                else -> "${years.first()}–${years.last()}"
            }
        }

    Column(
        modifier =
            modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = spacing.lg)
                .padding(top = spacing.sm, bottom = spacing.xxl),
        verticalArrangement = Arrangement.spacedBy(spacing.lg),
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

        Column(verticalArrangement = Arrangement.spacedBy(spacing.xxs)) {
            Text(
                text = artistName,
                style = MaterialTheme.typography.displaySmall,
                color = MaterialTheme.colorScheme.onBackground,
            )
            val subtitle =
                listOfNotNull(
                    era,
                    recordedAt?.substringAfterLast("·")?.trim()?.takeIf { it.isNotBlank() && it != era },
                    artistAlbums.size.takeIf { it > 0 }?.let { if (it == 1) "1 curated record" else "$it curated records" },
                ).joinToString(" · ")
            if (subtitle.isNotBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        if (artistTags.isNotEmpty()) {
            GenreTagRow(tags = artistTags)
        }

        if (!leadStory.isNullOrBlank()) {
            GlassPanel(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(spacing.md),
                    verticalArrangement = Arrangement.spacedBy(spacing.xs),
                ) {
                    Text(
                        text = "Why they belong here",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = leadStory,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        if (artistAlbums.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
                Text(
                    text = "In Music Mind",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                GlassPanel(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(horizontal = spacing.md)) {
                        artistAlbums.forEachIndexed { index, album ->
                            ArtistAlbumRow(
                                album = album,
                                onClick = { onAlbumClick(album.id) },
                            )
                            if (index < artistAlbums.lastIndex) {
                                EditorialDivider()
                            }
                        }
                    }
                }
            }
        }

        if (relatedAlbums.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
                Text(
                    text = "If you like this, try",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                GlassPanel(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(horizontal = spacing.md)) {
                        relatedAlbums.forEachIndexed { index, album ->
                            ArtistAlbumRow(
                                album = album,
                                onClick = { onAlbumClick(album.id) },
                            )
                            if (index < relatedAlbums.lastIndex) {
                                EditorialDivider()
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(spacing.xs))
        Text(
            text = "Optional Last.fm bio & similar artists connect automatically once an API key is added to local.properties.",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun ArtistAlbumRow(
    album: SeedAlbum,
    onClick: () -> Unit,
) {
    val spacing = MusicMindTheme.spacing
    val radius = MusicMindTheme.radius
    val touch = MusicMindTheme.touch

    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(min = touch.listRowMin)
                .clickable(onClick = onClick)
                .padding(vertical = spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AlbumCoverImage(
            albumId = album.id,
            tags = album.tags,
            coverUrl = album.coverUrl,
            contentDescription = album.title,
            modifier =
                Modifier
                    .size(52.dp)
                    .clip(RoundedCornerShape(radius.control)),
        )
        Spacer(modifier = Modifier.width(spacing.sm))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = album.title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = "${album.artist} · ${album.year}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
