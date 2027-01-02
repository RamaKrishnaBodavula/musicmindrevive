package com.raincoatmouse.musicmind.feature.artist

import android.graphics.drawable.BitmapDrawable
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.raincoatmouse.musicmind.BuildConfig
import com.raincoatmouse.musicmind.R
import com.raincoatmouse.musicmind.core.network.LastFmApi
import com.raincoatmouse.musicmind.core.network.cleanLastFmSummary
import com.raincoatmouse.musicmind.domain.model.SeedAlbum
import com.raincoatmouse.musicmind.ui.components.AlbumCoverImage
import com.raincoatmouse.musicmind.ui.components.EditorialDivider
import com.raincoatmouse.musicmind.ui.livingcovers.LivingPalette
import com.raincoatmouse.musicmind.ui.theme.MusicMindTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/**
 * Flat editorial Artist Detail screen with a palette-tinted header, bio,
 * 2-column framed album grid, and circular similar artists row.
 */
@Composable
fun ArtistDetailScreen(
    artistName: String,
    catalogAlbums: List<SeedAlbum>,
    onAlbumClick: (String) -> Unit,
    onBack: () -> Unit,
    onArtistClick: (String) -> Unit = {},
    lastFmApi: LastFmApi? = null,
    modifier: Modifier = Modifier,
) {
    val spacing = MusicMindTheme.spacing
    val radius = MusicMindTheme.radius
    val touch = MusicMindTheme.touch
    val bgColor = MaterialTheme.colorScheme.background
    val isDarkTheme = bgColor.luminance() < 0.5f
    val context = LocalContext.current

    val artistAlbums =
        remember(artistName, catalogAlbums) {
            catalogAlbums.filter { it.artist.equals(artistName, ignoreCase = true) }
        }
    var lastFmBio by remember(artistName) { mutableStateOf<String?>(null) }
    var lastFmTags by remember(artistName) { mutableStateOf<List<String>>(emptyList()) }
    var lastFmSimilarNames by remember(artistName) { mutableStateOf<List<String>>(emptyList()) }
    val artistTags =
        remember(artistAlbums, lastFmTags) {
            (artistAlbums.flatMap { it.tags } + lastFmTags).distinct().take(5)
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
    var headerPalette by remember(artistName, isDarkTheme) {
        mutableStateOf(LivingPalette.defaultFor(isDarkTheme))
    }

    LaunchedEffect(artistName) {
        artistPhotoUrl = fetchDeezerArtistPhoto(artistName)
    }
    LaunchedEffect(artistName, lastFmApi) {
        val key = BuildConfig.LASTFM_API_KEY
        if (lastFmApi != null && key.isNotBlank()) {
            runCatching {
                lastFmApi.getArtistInfo(artist = artistName, apiKey = key).artist
            }.getOrNull()?.let { info ->
                lastFmBio = cleanLastFmSummary(info.bio?.summary)
                lastFmTags = info.tags?.tag?.map { it.name.trim() }?.filter { it.isNotEmpty() }?.take(5).orEmpty()
                lastFmSimilarNames = info.similar?.artist?.map { it.name.trim() }?.filter { it.isNotEmpty() }.orEmpty()
            }
        }
    }
    val fallbackCoverUrl = artistAlbums.firstOrNull()?.coverUrl

    Box(
        modifier =
            modifier
                .fillMaxSize()
                .background(bgColor),
    ) {
        // Subtle palette-tinted header wash dissolving into the flat background
        Box(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .height(290.dp)
                    .background(
                        Brush.verticalGradient(
                            0.0f to headerPalette.base.copy(alpha = 0.72f),
                            0.65f to headerPalette.base.copy(alpha = 0.25f),
                            1.0f to Color.Transparent,
                        ),
                    ),
        )

        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(bottom = spacing.xxl),
        ) {
            // Compact back bar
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
            }

            // Centered portrait + name + inline genres
            Column(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = spacing.lg),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                AsyncImage(
                    model =
                        ImageRequest.Builder(context)
                            .data(artistPhotoUrl ?: fallbackCoverUrl)
                            .allowHardware(false)
                            .crossfade(true)
                            .build(),
                    contentDescription = artistName,
                    placeholder = painterResource(id = R.drawable.ic_launcher_foreground),
                    error = painterResource(id = R.drawable.ic_launcher_foreground),
                    contentScale = ContentScale.Crop,
                    onSuccess = { state ->
                        val bmp = (state.result.drawable as? BitmapDrawable)?.bitmap
                        headerPalette =
                            LivingPalette.extract(
                                cacheKey = "artist_$artistName",
                                bitmap = bmp,
                                fallbackIsDark = isDarkTheme,
                            )
                    },
                    modifier =
                        Modifier
                            .size(124.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .border(
                                width = 0.5.dp,
                                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.24f),
                                shape = CircleShape,
                            ),
                )

                Spacer(modifier = Modifier.height(spacing.md))

                Text(
                    text = artistName,
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )

                if (artistTags.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(spacing.xxs))
                    Text(
                        text = artistTags.take(4).joinToString(" · "),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Column(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = spacing.lg),
            ) {
                if (!leadStory.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(spacing.xl))
                    Text(
                        text = leadStory,
                        style =
                            MaterialTheme.typography.bodyLarge.copy(
                                lineHeight = 25.sp,
                            ),
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.92f),
                    )
                    Spacer(modifier = Modifier.height(spacing.lg))
                    EditorialDivider()
                }

                if (artistAlbums.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(spacing.lg))
                    Text(
                        text = "Albums",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Spacer(modifier = Modifier.height(spacing.md))

                    // 2-column framed square cover grid
                    Column(verticalArrangement = Arrangement.spacedBy(spacing.md)) {
                        artistAlbums.chunked(2).forEach { rowAlbums ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(spacing.md),
                            ) {
                                rowAlbums.forEach { album ->
                                    Column(
                                        modifier =
                                            Modifier
                                                .weight(1f)
                                                .clickable { onAlbumClick(album.id) },
                                    ) {
                                        AlbumCoverImage(
                                            albumId = album.id,
                                            tags = album.tags,
                                            coverUrl = album.coverUrl,
                                            contentDescription = album.title,
                                            modifier =
                                                Modifier
                                                    .fillMaxWidth()
                                                    .aspectRatio(1f)
                                                    .clip(RoundedCornerShape(radius.card))
                                                    .border(
                                                        width = 0.5.dp,
                                                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.16f),
                                                        shape = RoundedCornerShape(radius.card),
                                                    ),
                                        )
                                        Spacer(modifier = Modifier.height(spacing.xs))
                                        Text(
                                            text = album.title,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = MaterialTheme.colorScheme.onBackground,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = album.year.toString(),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                                if (rowAlbums.size == 1) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }

                if (similarArtists.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(spacing.xl))
                    EditorialDivider()
                    Spacer(modifier = Modifier.height(spacing.lg))
                    Text(
                        text = "Similar artists",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Spacer(modifier = Modifier.height(spacing.md))
                }
            }

            if (similarArtists.isNotEmpty()) {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(spacing.md),
                    contentPadding = PaddingValues(horizontal = spacing.lg),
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
                                        .size(72.dp)
                                        .clip(CircleShape)
                                        .border(
                                            width = 0.5.dp,
                                            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f),
                                            shape = CircleShape,
                                        ),
                            )
                            Spacer(modifier = Modifier.height(spacing.xs))
                            Text(
                                text = simName,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onBackground,
                                textAlign = TextAlign.Center,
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
