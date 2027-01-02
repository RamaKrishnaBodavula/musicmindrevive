package com.raincoatmouse.musicmind.feature.lists

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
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
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.raincoatmouse.musicmind.domain.model.SeedAlbum
import com.raincoatmouse.musicmind.domain.model.UserList
import com.raincoatmouse.musicmind.ui.components.AlbumCoverImage
import com.raincoatmouse.musicmind.ui.components.EditorialDivider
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
    val radius = MusicMindTheme.radius
    val touch = MusicMindTheme.touch
    var showChoiceSheet by remember { mutableStateOf(false) }
    var showCreateSheet by remember { mutableStateOf(false) }
    var showBuilderSheet by remember { mutableStateOf(false) }
    var newListName by remember { mutableStateOf("") }

    val catalogById = remember(catalogAlbums) { catalogAlbums.associateBy { it.id } }

    Box(
        modifier =
            modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background),
    ) {
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(horizontal = spacing.lg)
                    .padding(top = spacing.lg),
        ) {
            Text(
                text = "Lists",
                style = MaterialTheme.typography.displaySmall,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Spacer(modifier = Modifier.height(spacing.md))

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
            ) {
                if (lists.isEmpty()) {
                    item {
                        Column(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = spacing.xl),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(spacing.xs),
                        ) {
                            Text(
                                text = "No lists yet",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onBackground,
                            )
                            Text(
                                text = "Create your first list or build a crate below.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                } else {
                    items(lists, key = { it.id }) { list ->
                        val countLabel = if (list.itemCount == 1) "1 album" else "${list.itemCount} albums"
                        val previewAlbums =
                            remember(listAlbumIdsMap[list.id], catalogById) {
                                listAlbumIdsMap[list.id]
                                    .orEmpty()
                                    .mapNotNull { catalogById[it] }
                                    .take(3)
                            }
                        Row(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = touch.listRowMin + 16.dp)
                                    .clickable { onListClick(list.id) }
                                    .padding(vertical = spacing.sm),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RealStackedSleeveThumb(albums = previewAlbums)
                            Spacer(modifier = Modifier.width(spacing.md))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = list.name,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onBackground,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text =
                                        listOfNotNull(
                                            list.description.takeIf { it.isNotBlank() },
                                            countLabel,
                                        ).joinToString(" · "),
                                    style = MaterialTheme.typography.bodySmall,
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
                        EditorialDivider()
                    }
                }

                // Single clean "+ New list or crate" pill button directly below the rows
                item {
                    Spacer(modifier = Modifier.height(spacing.lg))
                    Surface(
                        onClick = { showChoiceSheet = true },
                        shape = RoundedCornerShape(radius.pill),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .heightIn(min = touch.primaryButtonHeight),
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(spacing.xxs))
                            Text(
                                text = "New list or crate",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(spacing.xxl))
                }
            }
        }

        // In-window chooser bottom sheet: "Add a list"
        if (showChoiceSheet) {
            BackHandler { showChoiceSheet = false }
            Box(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.56f))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = { showChoiceSheet = false },
                        ),
            ) {
                Surface(
                    modifier =
                        Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = {},
                            ),
                    shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                    color = MaterialTheme.colorScheme.surface,
                ) {
                    Column(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .navigationBarsPadding()
                                .padding(horizontal = spacing.lg)
                                .padding(top = spacing.sm, bottom = spacing.xl),
                    ) {
                        Box(
                            modifier =
                                Modifier
                                    .align(Alignment.CenterHorizontally)
                                    .size(width = 36.dp, height = 4.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)),
                        )
                        Spacer(modifier = Modifier.height(spacing.md))
                        Text(
                            text = "Add a list",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Spacer(modifier = Modifier.height(spacing.xs))
                        SheetOptionRow(
                            title = "New empty list",
                            subtitle = "Name it and add albums as you go",
                            onClick = {
                                showChoiceSheet = false
                                showCreateSheet = true
                            },
                        )
                        EditorialDivider()
                        SheetOptionRow(
                            title = "Build a crate",
                            subtitle = "Pick mood, era and size",
                            onClick = {
                                showChoiceSheet = false
                                showBuilderSheet = true
                            },
                        )
                        EditorialDivider()
                    }
                }
            }
        }

        // In-window bottom sheet: "New empty list"
        if (showCreateSheet) {
            BackHandler { showCreateSheet = false }
            Box(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.56f))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = { showCreateSheet = false },
                        ),
            ) {
                Surface(
                    modifier =
                        Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = {},
                            ),
                    shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                    color = MaterialTheme.colorScheme.surface,
                ) {
                    Column(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .navigationBarsPadding()
                                .imePadding()
                                .padding(horizontal = spacing.lg)
                                .padding(top = spacing.sm, bottom = spacing.lg),
                    ) {
                        Box(
                            modifier =
                                Modifier
                                    .align(Alignment.CenterHorizontally)
                                    .size(width = 36.dp, height = 4.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)),
                        )
                        Spacer(modifier = Modifier.height(spacing.md))
                        Text(
                            text = "New list",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Spacer(modifier = Modifier.height(spacing.md))
                        OutlinedTextField(
                            value = newListName,
                            onValueChange = { newListName = it },
                            label = { Text("List name") },
                            placeholder = { Text("After Midnight, Rainy Sundays") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(modifier = Modifier.height(spacing.lg))
                        Button(
                            onClick = {
                                val trimmed = newListName.trim()
                                if (trimmed.isNotEmpty()) {
                                    onCreateList(trimmed)
                                    newListName = ""
                                    showCreateSheet = false
                                }
                            },
                            enabled = newListName.isNotBlank(),
                            shape = RoundedCornerShape(radius.pill),
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = touch.primaryButtonHeight),
                        ) {
                            Text(
                                text = "Create list",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            )
                        }
                    }
                }
            }
        }

        if (showBuilderSheet) {
            CrateBuilderDialog(
                catalog = catalogAlbums,
                onBuild = onBuildCrate,
                onDismiss = { showBuilderSheet = false },
            )
        }
    }
}

@Composable
private fun SheetOptionRow(
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(min = MusicMindTheme.touch.listRowMin + 8.dp)
                .clickable(onClick = onClick)
                .padding(vertical = MusicMindTheme.spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun RealStackedSleeveThumb(albums: List<SeedAlbum>) {
    if (albums.isEmpty()) {
        Box(
            modifier =
                Modifier
                    .size(width = 64.dp, height = 52.dp),
            contentAlignment = Alignment.CenterStart,
        ) {
            Box(
                modifier =
                    Modifier
                        .size(50.dp)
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

    Box(modifier = Modifier.size(width = 64.dp, height = 52.dp)) {
        albums.forEachIndexed { index, album ->
            AlbumCoverImage(
                albumId = album.id,
                tags = album.tags,
                coverUrl = album.coverUrl,
                contentDescription = album.title,
                modifier =
                    Modifier
                        .size(48.dp)
                        .offset(x = (index * 8).dp, y = 2.dp)
                        .zIndex((albums.size - index).toFloat())
                        .clip(RoundedCornerShape(10.dp))
                        .border(
                            width = 1.dp,
                            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f),
                            shape = RoundedCornerShape(10.dp),
                        ),
            )
        }
    }
}
