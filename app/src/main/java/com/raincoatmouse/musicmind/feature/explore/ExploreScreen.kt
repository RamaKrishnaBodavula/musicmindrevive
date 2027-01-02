package com.raincoatmouse.musicmind.feature.explore

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.raincoatmouse.musicmind.domain.model.CrateBuilder
import com.raincoatmouse.musicmind.domain.model.SeedAlbum
import com.raincoatmouse.musicmind.ui.components.AlbumCoverImage
import com.raincoatmouse.musicmind.ui.components.EditorialDivider
import com.raincoatmouse.musicmind.ui.components.EditorialNavRow
import com.raincoatmouse.musicmind.ui.theme.MusicMindTheme

private enum class SearchTab(val label: String) {
    ALL("All"),
    ALBUMS("Albums"),
    ARTISTS("Artists"),
}

private data class DecadeOption(val label: String, val startYear: Int, val endYear: Int)

private val decadeOptions =
    listOf(
        DecadeOption("1960s", 1960, 1969),
        DecadeOption("1970s", 1970, 1979),
        DecadeOption("1980s", 1980, 1989),
        DecadeOption("1990s", 1990, 1999),
        DecadeOption("2000s", 2000, 2009),
        DecadeOption("2010s", 2010, 2019),
    )

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ExploreScreen(
    albums: List<SeedAlbum>,
    recentSearches: List<String>,
    onSearchSubmitted: (String) -> Unit,
    onClearRecentSearches: () -> Unit,
    onAlbumClick: (String) -> Unit,
    onArtistClick: (String) -> Unit = {},
    savedAlbumIds: Set<String> = emptySet(),
    modifier: Modifier = Modifier,
) {
    val spacing = MusicMindTheme.spacing
    val radius = MusicMindTheme.radius
    val touch = MusicMindTheme.touch

    var query by remember { mutableStateOf("") }
    var selectedDecade by remember { mutableStateOf<DecadeOption?>(null) }
    var activeTab by remember { mutableStateOf(SearchTab.ALL) }

    val hasActiveFilter = query.isNotBlank() || selectedDecade != null

    val moodTags =
        remember(albums) {
            CrateBuilder.availableTags(albums, maxTags = 8)
        }

    val filteredAlbums =
        remember(query, selectedDecade, albums) {
            val q = query.trim().lowercase()
            albums.filter { album ->
                val matchesQuery =
                    q.isEmpty() ||
                        album.title.lowercase().contains(q) ||
                        album.artist.lowercase().contains(q) ||
                        album.tags.any { it.lowercase().contains(q) }
                val matchesDecade =
                    selectedDecade == null ||
                        album.year in selectedDecade!!.startYear..selectedDecade!!.endYear
                matchesQuery && matchesDecade
            }
        }

    val matchingArtists =
        remember(query, selectedDecade, albums) {
            val q = query.trim().lowercase()
            albums
                .filter { album ->
                    selectedDecade == null || album.year in selectedDecade!!.startYear..selectedDecade!!.endYear
                }
                .groupBy { it.artist }
                .entries
                .filter { (artist, artistAlbums) ->
                    q.isNotEmpty() &&
                        (
                            artist.lowercase().contains(q) ||
                                artistAlbums.any { a -> a.tags.any { it.lowercase().contains(q) } }
                        )
                }
                .map { (artist, artistAlbums) -> artist to artistAlbums.first() }
                .take(8)
        }

    val notYetHeard =
        remember(albums, savedAlbumIds) {
            val unheard = albums.filter { it.id !in savedAlbumIds }
            unheard.ifEmpty { albums }.take(6)
        }

    Column(
        modifier =
            modifier
                .fillMaxSize()
                .padding(horizontal = spacing.lg)
                .padding(top = spacing.lg),
    ) {
        Text(
            text = "Explore",
            style = MaterialTheme.typography.displaySmall,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Spacer(modifier = Modifier.height(spacing.sm))

        // Calm rounded pill search field
        Surface(
            shape = RoundedCornerShape(radius.pill),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
            modifier =
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 50.dp),
        ) {
            Row(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(start = spacing.md, end = spacing.xs),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(modifier = Modifier.width(spacing.xs))
                Box(modifier = Modifier.weight(1f)) {
                    if (query.isEmpty()) {
                        Text(
                            text = "Albums, artists or genres",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    BasicTextField(
                        value = query,
                        onValueChange = { query = it },
                        singleLine = true,
                        textStyle =
                            MaterialTheme.typography.bodyLarge.copy(
                                color = MaterialTheme.colorScheme.onSurface,
                            ),
                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions =
                            KeyboardActions(
                                onSearch = {
                                    if (query.isNotBlank()) onSearchSubmitted(query.trim())
                                },
                            ),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                if (hasActiveFilter) {
                    IconButton(
                        onClick = {
                            query = ""
                            selectedDecade = null
                            activeTab = SearchTab.ALL
                        },
                        modifier = Modifier.size(touch.min),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Clear search",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(spacing.md))

        if (!hasActiveFilter) {
            // Browse view: Recent searches, Moods & sounds, By decade, Not yet heard
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                horizontalArrangement = Arrangement.spacedBy(spacing.md),
                verticalArrangement = Arrangement.spacedBy(spacing.md),
                contentPadding = PaddingValues(bottom = spacing.xxl),
                modifier = Modifier.fillMaxSize(),
            ) {
                if (recentSearches.isNotEmpty()) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "Recent searches",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onBackground,
                                )
                                TextButton(onClick = onClearRecentSearches) {
                                    Text("Clear")
                                }
                            }
                            recentSearches.take(4).forEachIndexed { index, term ->
                                EditorialNavRow(
                                    title = term,
                                    leadingIcon = Icons.Rounded.History,
                                    onClick = {
                                        query = term
                                        onSearchSubmitted(term)
                                    },
                                )
                                if (index < recentSearches.take(4).lastIndex) {
                                    EditorialDivider()
                                }
                            }
                        }
                    }
                }

                if (moodTags.isNotEmpty()) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                            Text(
                                text = "Moods and sounds",
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onBackground,
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(spacing.xs),
                                verticalArrangement = Arrangement.spacedBy(spacing.xs),
                            ) {
                                moodTags.forEach { tag ->
                                    ExploreFilterPill(
                                        label = tag.replaceFirstChar { it.uppercase() },
                                        selected = false,
                                        onClick = {
                                            query = tag
                                            onSearchSubmitted(tag)
                                        },
                                    )
                                }
                            }
                        }
                    }
                }

                item(span = { GridItemSpan(maxLineSpan) }) {
                    Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                        Text(
                            text = "By decade",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(spacing.xs),
                            verticalArrangement = Arrangement.spacedBy(spacing.xs),
                        ) {
                            decadeOptions.forEach { decade ->
                                ExploreFilterPill(
                                    label = decade.label,
                                    selected = selectedDecade == decade,
                                    onClick = {
                                        selectedDecade = if (selectedDecade == decade) null else decade
                                    },
                                )
                            }
                        }
                    }
                }

                if (notYetHeard.isNotEmpty()) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Text(
                            text = "Not yet heard",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.padding(top = spacing.xs),
                        )
                    }
                    items(notYetHeard, key = { it.id }) { album ->
                        EditorialAlbumGridCard(
                            album = album,
                            onClick = { onAlbumClick(album.id) },
                        )
                    }
                }
            }
        } else {
            // Search / filter results with All / Albums / Artists pills
            val showArtistList =
                (activeTab == SearchTab.ALL || activeTab == SearchTab.ARTISTS) && matchingArtists.isNotEmpty()
            val showAlbumGrid =
                (activeTab == SearchTab.ALL || activeTab == SearchTab.ALBUMS) && filteredAlbums.isNotEmpty()

            Row(
                horizontalArrangement = Arrangement.spacedBy(spacing.xs),
                modifier = Modifier.fillMaxWidth(),
            ) {
                SearchTab.entries.forEach { tab ->
                    ExploreFilterPill(
                        label = tab.label,
                        selected = activeTab == tab,
                        onClick = { activeTab = tab },
                    )
                }
            }

            if (selectedDecade != null) {
                Spacer(modifier = Modifier.height(spacing.xs))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(spacing.xs),
                ) {
                    Text(
                        text = "Decade: ${selectedDecade!!.label}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    TextButton(onClick = { selectedDecade = null }) {
                        Text("Clear")
                    }
                }
            }

            Spacer(modifier = Modifier.height(spacing.md))

            if (!showArtistList && !showAlbumGrid) {
                Column(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .padding(vertical = spacing.xxl),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(spacing.xs),
                ) {
                    Text(
                        text = "No matches",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = "Try another title, artist, or mood.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    TextButton(
                        onClick = {
                            query = ""
                            selectedDecade = null
                        },
                        modifier = Modifier.heightIn(min = touch.min),
                    ) {
                        Text("Clear search")
                    }
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    horizontalArrangement = Arrangement.spacedBy(spacing.md),
                    verticalArrangement = Arrangement.spacedBy(spacing.md),
                    contentPadding = PaddingValues(bottom = spacing.xxl),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    if (showArtistList) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                matchingArtists.forEachIndexed { index, (artistName, sampleAlbum) ->
                                    Row(
                                        modifier =
                                            Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = touch.listRowMin + 8.dp)
                                                .clickable {
                                                    if (query.isNotBlank()) onSearchSubmitted(query.trim())
                                                    onArtistClick(artistName)
                                                }
                                                .padding(vertical = spacing.xs),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        AlbumCoverImage(
                                            albumId = sampleAlbum.id,
                                            tags = sampleAlbum.tags,
                                            coverUrl = sampleAlbum.coverUrl,
                                            contentDescription = artistName,
                                            modifier =
                                                Modifier
                                                    .size(56.dp)
                                                    .clip(CircleShape),
                                        )
                                        Spacer(modifier = Modifier.width(spacing.md))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = artistName,
                                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                                color = MaterialTheme.colorScheme.onBackground,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            Text(
                                                text = "Artist",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    }
                                    if (index < matchingArtists.lastIndex || showAlbumGrid) {
                                        EditorialDivider()
                                    }
                                }
                            }
                        }
                    }

                    if (showAlbumGrid) {
                        items(filteredAlbums, key = { it.id }) { album ->
                            EditorialAlbumGridCard(
                                album = album,
                                onClick = {
                                    if (query.isNotBlank()) onSearchSubmitted(query.trim())
                                    onAlbumClick(album.id)
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ExploreFilterPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val container =
        if (selected) {
            MaterialTheme.colorScheme.onBackground
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f)
        }
    val content =
        if (selected) {
            MaterialTheme.colorScheme.background
        } else {
            MaterialTheme.colorScheme.onSurface
        }
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(MusicMindTheme.radius.pill),
        color = container,
        modifier = Modifier.heightIn(min = 40.dp),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = MusicMindTheme.spacing.md),
        ) {
            Text(
                text = label,
                style =
                    MaterialTheme.typography.labelLarge.copy(
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                    ),
                color = content,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun EditorialAlbumGridCard(
    album: SeedAlbum,
    onClick: () -> Unit,
) {
    val radius = MusicMindTheme.radius
    val spacing = MusicMindTheme.spacing
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick),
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
            text = album.artist,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
