package com.raincoatmouse.musicmind.feature.lists

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.raincoatmouse.musicmind.domain.model.SeedAlbum
import com.raincoatmouse.musicmind.domain.model.UserList
import com.raincoatmouse.musicmind.ui.components.AlbumCoverImage
import com.raincoatmouse.musicmind.ui.components.EditorialDivider
import com.raincoatmouse.musicmind.ui.components.EditorialNavRow
import com.raincoatmouse.musicmind.ui.components.GlassPanel
import com.raincoatmouse.musicmind.ui.theme.MusicMindTheme

@Composable
fun ListsScreen(
    lists: List<UserList>,
    listAlbumIdsMap: Map<Long, List<String>>,
    catalogAlbums: List<SeedAlbum>,
    onListClick: (Long) -> Unit,
    onCreateList: (String) -> Unit,
    onBuildCrate: (name: String, albums: List<SeedAlbum>) -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = MusicMindTheme.spacing
    var showChoiceDialog by remember { mutableStateOf(false) }
    var showCreateDialog by remember { mutableStateOf(false) }
    var showBuilderDialog by remember { mutableStateOf(false) }
    var newListName by remember { mutableStateOf("") }

    val catalogById = remember(catalogAlbums) { catalogAlbums.associateBy { it.id } }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            // Single unified "+" entry point (eliminates redundant "Build a crate" button)
            FloatingActionButton(
                onClick = { showChoiceDialog = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "New or build crate")
            }
        },
    ) { innerPadding ->
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(horizontal = spacing.lg)
                    .padding(top = spacing.lg),
        ) {
            Text(
                text = "Lists",
                style = MaterialTheme.typography.displaySmall,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Spacer(modifier = Modifier.height(spacing.xxs))
            Text(
                text = "Your saved albums and crates.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(spacing.lg))

            if (lists.isEmpty()) {
                Column(
                    modifier =
                        Modifier
                            .fillMaxSize()
                            .padding(top = spacing.xxl),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(spacing.xs),
                ) {
                    Text(
                        text = "No lists yet",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = "Tap + to create or build your first crate.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(spacing.sm),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    items(lists, key = { it.id }) { list ->
                        val countLabel = if (list.itemCount == 1) "1 album" else "${list.itemCount} albums"
                        val previewAlbums =
                            remember(listAlbumIdsMap[list.id], catalogById) {
                                listAlbumIdsMap[list.id]
                                    .orEmpty()
                                    .mapNotNull { catalogById[it] }
                                    .take(3)
                            }
                        GlassPanel(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier =
                                    Modifier
                                        .fillMaxWidth()
                                        .clickable { onListClick(list.id) }
                                        .padding(spacing.sm),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                RealStackedSleeveThumb(albums = previewAlbums)
                                Spacer(modifier = Modifier.width(spacing.md))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = list.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text =
                                            listOfNotNull(
                                                list.description.takeIf { it.isNotBlank() },
                                                countLabel,
                                            ).joinToString(" · "),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showChoiceDialog) {
        AlertDialog(
            onDismissRequest = { showChoiceDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Add a crate") },
            text = {
                Column(modifier = Modifier.fillMaxWidth()) {
                    EditorialNavRow(
                        title = "New empty list",
                        subtitle = "Name a crate and add albums as you go",
                        leadingIcon = Icons.Rounded.CreateNewFolder,
                        onClick = {
                            showChoiceDialog = false
                            showCreateDialog = true
                        },
                    )
                    EditorialDivider()
                    EditorialNavRow(
                        title = "Build a crate",
                        subtitle = "Pick mood, era, and size automatically",
                        leadingIcon = Icons.Rounded.AutoAwesome,
                        onClick = {
                            showChoiceDialog = false
                            showBuilderDialog = true
                        },
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showChoiceDialog = false }) {
                    Text("Cancel")
                }
            },
        )
    }

    if (showCreateDialog) {
        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("New list") },
            text = {
                OutlinedTextField(
                    value = newListName,
                    onValueChange = { newListName = it },
                    placeholder = { Text("After Midnight, Rainy Sundays") },
                    singleLine = true,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (newListName.isNotBlank()) {
                            onCreateList(newListName)
                            newListName = ""
                            showCreateDialog = false
                        }
                    },
                ) {
                    Text("Create")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) {
                    Text("Cancel")
                }
            },
        )
    }

    if (showBuilderDialog) {
        CrateBuilderDialog(
            catalog = catalogAlbums,
            onBuild = onBuildCrate,
            onDismiss = { showBuilderDialog = false },
        )
    }
}

@Composable
private fun RealStackedSleeveThumb(albums: List<SeedAlbum>) {
    if (albums.isEmpty()) {
        Box(
            modifier =
                Modifier
                    .size(width = 68.dp, height = 52.dp),
            contentAlignment = Alignment.CenterStart,
        ) {
            Box(
                modifier =
                    Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.BookmarkBorder,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        return
    }

    Box(modifier = Modifier.size(width = 68.dp, height = 52.dp)) {
        albums.forEachIndexed { index, album ->
            AlbumCoverImage(
                albumId = album.id,
                tags = album.tags,
                coverUrl = album.coverUrl,
                contentDescription = album.title,
                modifier =
                    Modifier
                        .size(48.dp)
                        .offset(x = (index * 9).dp, y = 2.dp)
                        .zIndex((albums.size - index).toFloat())
                        .clip(RoundedCornerShape(10.dp))
                        .border(
                            width = 1.dp,
                            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                            shape = RoundedCornerShape(10.dp),
                        ),
            )
        }
    }
}
