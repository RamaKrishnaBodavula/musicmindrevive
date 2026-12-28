package com.raincoatmouse.musicmind.feature.artist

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.raincoatmouse.musicmind.R
import com.raincoatmouse.musicmind.domain.model.SeedAlbum
import com.raincoatmouse.musicmind.ui.components.AlbumCoverImage
import com.raincoatmouse.musicmind.ui.components.EditorialDivider
import com.raincoatmouse.musicmind.ui.components.GenreTagRow
import com.raincoatmouse.musicmind.ui.components.GlassPanel
import com.raincoatmouse.musicmind.ui.theme.MusicMindTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/**
 * Editorial Artist Detail view featuring artist portrait (Deezer public API with album cover fallback),
 * curated sound tags, bio, work, and similar artists.
 */
@Composable
fun ArtistDetailScreen(
    artistName: String,
    catalogAlbums: List<SeedAlbum>,
    onAlbumClick: (String) -> Unit,
    onBack: () -> Unit,
    onArtistClick: (String) -> Unit = {},
    lastFmApi: com.raincoatmouse.musicmind.core.network.LastFmApi? = null,
    modifier: Modifier = Modifier,
) {
    val spacing = MusicMindTheme.spacing
    val touch = MusicMindTheme.touch

    val artistAlbums =
        remember(artistName, catalogAlbums) {
            catalogAlbums.filter { it.artist.equals(artistName, ignoreCase = true) }
        }
    var lastFmBio by remember(artistName) { mutableStateOf<String?>(null) }
    var lastFmTags by remember(artistName) { mutableStateOf<List<String>>(emptyList()) }
    var lastFmSimilarNames by remember(artistName) { mutableStateOf<List<String>>(emptyList()) }
    val artistTags =
        remember(artistAlbums, lastFmTags) {
            (artistAlbums.flatMap { it.tags } + lastFmTags).distinct().take(8)
        }
    val similarArtists =
        remember(artistName, artistTags, catalogAlbums, lastFmSimilarNames) {
            val catalogByArtist =
                catalogAlbums
                    .filterNot { it.artist.equals(artistName, ignoreCase = true) }
                    .groupBy { it.artist.lowercase() }
            val matchedFromLastFm =
                lastFmSimilarNames.mapNotNull { simName ->
                    val match = catalogByArtist[simName.lowercase()]?.firstOrNull()
                    match?.let { it.artist to it }
                }
            if (matchedFromLastFm.isNotEmpty()) {
                matchedFromLastFm.distinctBy { it.first }.take(8)
            } else if (artistTags.isEmpty()) {
                emptyList()
            } else {
                catalogAlbums
                    .filterNot { it.artist.equals(artistName, ignoreCase = true) }
                    .filter { candidate -> candidate.tags.any { it in artistTags } }
                    .groupBy { it.artist }
                    .entries
                    .map { (name, albums) -> name to albums.first() }
                    .take(8)
            }
        }
    val leadStory =
        lastFmBio?.takeIf { it.isNotBlank() }
            ?: artistAlbums.firstOrNull { !it.story.isNullOrBlank() }?.story
            ?: artistAlbums.firstOrNull { !it.curatorNote.isNullOrBlank() }?.curatorNote

    var artistPhotoUrl by remember(artistName) { mutableStateOf<String?>(null) }
    LaunchedEffect(artistName) {
        artistPhotoUrl = fetchDeezerArtistPhoto(artistName)
    }
    LaunchedEffect(artistName, lastFmApi) {
        val key = com.raincoatmouse.musicmind.BuildConfig.LASTFM_API_KEY
        if (lastFmApi != null && key.isNotBlank()) {
            runCatching {
                lastFmApi.getArtistInfo(artist = artistName, apiKey = key).artist
            }.getOrNull()?.let { info ->
                lastFmBio = com.raincoatmouse.musicmind.core.network.cleanLastFmSummary(info.bio?.summary)
                lastFmTags = info.tags?.tag?.map { it.name.trim() }?.filter { it.isNotEmpty() }?.take(5).orEmpty()
                lastFmSimilarNames = info.similar?.artist?.map { it.name.trim() }?.filter { it.isNotEmpty() }.orEmpty()
            }
        }
    }
    val fallbackCoverUrl = artistAlbums.firstOrNull()?.coverUrl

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

        // Artist portrait + name header (no confusing catalog-only year/count subtitle)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(spacing.md),
        ) {
            AsyncImage(
                model = artistPhotoUrl ?: fallbackCoverUrl,
                contentDescription = artistName,
                placeholder = painterResource(id = R.drawable.ic_launcher_foreground),
                error = painterResource(id = R.drawable.ic_launcher_foreground),
                contentScale = ContentScale.Crop,
                modifier =
                    Modifier
                        .size(84.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceVariant),
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = artistName,
                    style = MaterialTheme.typography.displaySmall,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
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
                        text = "About the artist",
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
                    text = "Work",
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

        if (similarArtists.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
                Text(
                    text = "Similar artists",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(spacing.md),
                    contentPadding = PaddingValues(vertical = spacing.xxs),
                ) {
                    items(similarArtists, key = { it.first }) { (simName, sampleAlbum) ->
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier =
                                Modifier
                                    .width(80.dp)
                                    .clickable { onArtistClick(simName) },
                        ) {
                            AlbumCoverImage(
                                albumId = sampleAlbum.id,
                                tags = sampleAlbum.tags,
                                coverUrl = sampleAlbum.coverUrl,
                                contentDescription = simName,
                                modifier =
                                    Modifier
                                        .size(68.dp)
                                        .clip(CircleShape),
                            )
                            Spacer(modifier = Modifier.height(spacing.xxs))
                            Text(
                                text = simName,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    }
}

private suspend fun fetchDeezerArtistPhoto(artistName: String): String? =
    withContext(Dispatchers.IO) {
        runCatching {
            val encoded = URLEncoder.encode(artistName, "UTF-8")
            val conn =
                (URL("https://api.deezer.com/search/artist?q=$encoded&limit=1").openConnection() as HttpURLConnection)
                    .apply {
                        connectTimeout = 6_000
                        readTimeout = 6_000
                    }
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            conn.disconnect()
            val arr = JSONObject(body).optJSONArray("data") ?: return@runCatching null
            if (arr.length() == 0) return@runCatching null
            val first = arr.getJSONObject(0)
            first.optString("picture_big")
                .ifBlank { first.optString("picture_medium") }
                .ifBlank { null }
        }.getOrNull()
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
