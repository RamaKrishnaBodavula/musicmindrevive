package com.raincoatmouse.musicmind.feature.explore

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import com.raincoatmouse.musicmind.domain.model.SeedAlbum
import com.raincoatmouse.musicmind.ui.components.AlbumCoverImage
import com.raincoatmouse.musicmind.ui.components.EditorialDivider
import com.raincoatmouse.musicmind.ui.components.EditorialNavRow
import com.raincoatmouse.musicmind.ui.theme.MusicMindTheme

@Composable
fun ExploreScreen(
    albums: List<SeedAlbum>,
    recentSearches: List<String>,
    onSearchSubmitted: (String) -> Unit,
    onClearRecentSearches: () -> Unit,
    onAlbumClick: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = MusicMindTheme.spacing
    val radius = MusicMindTheme.radius
    val touch = MusicMindTheme.touch

    var query by remember { mutableStateOf("") }
    val filtered =
        remember(query, albums) {
            if (query.isBlank()) {
                emptyList()
            } else {
                val q = query.trim().lowercase()
                albums.filter { album ->
                    album.title.lowercase().contains(q) ||
                        album.artist.lowercase().contains(q) ||
                        album.tags.any { it.lowercase().contains(q) }
                }
            }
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
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text("Albums, artists, or genres") },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(
                        onClick = { query = "" },
                        modifier = Modifier.size(touch.min),
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                    }
                }
            },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions =
                KeyboardActions(
                    onSearch = {
                        if (query.isNotBlank()) onSearchSubmitted(query.trim())
                    },
                ),
            singleLine = true,
            shape = RoundedCornerShape(radius.card),
            modifier =
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = touch.listRowMin),
        )
        Spacer(modifier = Modifier.height(spacing.md))

        when {
            // Empty query: show clean Recent Searches only (no random grid clutter)
            query.isBlank() -> {
                if (recentSearches.isEmpty()) {
                    Column(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .padding(vertical = spacing.xxl),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(spacing.xs),
                    ) {
                        Text(
                            text = "Search the catalog",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Text(
                            text = "Look up albums, artists, or moods like \"late-night\" or \"jazz\".",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                } else {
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
                    Spacer(modifier = Modifier.height(spacing.xxs))
                    recentSearches.forEachIndexed { index, term ->
                        EditorialNavRow(
                            title = term,
                            leadingIcon = Icons.Rounded.History,
                            onClick = {
                                query = term
                                onSearchSubmitted(term)
                            },
                        )
                        if (index < recentSearches.lastIndex) {
                            EditorialDivider()
                        }
                    }
                }
            }

            filtered.isEmpty() -> {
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
                        onClick = { query = "" },
                        modifier = Modifier.heightIn(min = touch.min),
                    ) {
                        Text("Clear search")
                    }
                }
            }

            else -> {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                    verticalArrangement = Arrangement.spacedBy(spacing.sm),
                    contentPadding = PaddingValues(bottom = spacing.lg),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    items(filtered, key = { it.id }) { album ->
                        Box(
                            modifier =
                                Modifier
                                    .aspectRatio(1f)
                                    .clip(RoundedCornerShape(radius.coverHero))
                                    .clickable {
                                        onSearchSubmitted(query.trim())
                                        onAlbumClick(album.id)
                                    },
                        ) {
                            AlbumCoverImage(
                                albumId = album.id,
                                tags = album.tags,
                                coverUrl = album.coverUrl,
                                contentDescription = album.title,
                                modifier = Modifier.fillMaxSize(),
                            )
                            Box(
                                modifier =
                                    Modifier
                                        .fillMaxSize()
                                        .background(
                                            Brush.verticalGradient(
                                                colors =
                                                    listOf(
                                                        Color.Transparent,
                                                        Color.Black.copy(alpha = 0.72f),
                                                    ),
                                                startY = 180f,
                                            ),
                                        ),
                            )
                            Column(
                                modifier =
                                    Modifier
                                        .align(Alignment.BottomStart)
                                        .padding(spacing.sm),
                            ) {
                                Text(
                                    text = album.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = album.artist,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.80f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
