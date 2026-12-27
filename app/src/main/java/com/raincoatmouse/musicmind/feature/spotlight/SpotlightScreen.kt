package com.raincoatmouse.musicmind.feature.spotlight

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import com.raincoatmouse.musicmind.domain.model.Album
import com.raincoatmouse.musicmind.ui.components.EditorialDivider
import com.raincoatmouse.musicmind.ui.components.EditorialNavRow
import com.raincoatmouse.musicmind.ui.components.GenreTagRow
import com.raincoatmouse.musicmind.ui.theme.MusicMindTheme

@Composable
fun SpotlightScreen(
    album: Album?,
    isLoading: Boolean,
    onSkipClick: () -> Unit,
    onSaveClick: () -> Unit,
    onOpenAlbum: (String) -> Unit,
    onOpenArtist: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = MusicMindTheme.spacing
    val radius = MusicMindTheme.radius
    val touch = MusicMindTheme.touch

    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = spacing.lg),
    ) {
        when {
            isLoading -> {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
            }

            album == null -> {
                Column(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(horizontal = spacing.xl),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(spacing.sm),
                ) {
                    Text(
                        text = "No album lined up yet",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                        textAlign = TextAlign.Center,
                    )
                    Text(
                        text = "Your daily pick will appear once the catalog finishes loading.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }
            }

            else -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(top = spacing.md, bottom = spacing.xl),
                ) {
                    // Sleeve hero leads directly — no kicker or eyebrow above title
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(1f)
                            .clip(RoundedCornerShape(radius.coverHero))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .clickable { onOpenAlbum(album.id) },
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(spacing.sm),
                            modifier = Modifier.padding(spacing.xl),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.GraphicEq,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                            )
                            Text(
                                text = album.title,
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.onBackground,
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = album.artistName,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(spacing.lg))

                    Text(
                        text = album.title,
                        style = MaterialTheme.typography.displaySmall,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Spacer(modifier = Modifier.height(spacing.xxs))
                    Text(
                        text = listOfNotNull(album.artistName, album.releaseYear?.toString())
                            .joinToString(" · "),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    Spacer(modifier = Modifier.height(spacing.sm))
                    GenreTagRow(tags = album.genres)

                    Spacer(modifier = Modifier.height(spacing.lg))
                    // Thumb-friendly primary CTAs (>= 50dp height, >= 8dp gap)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                    ) {
                        Button(
                            onClick = onSaveClick,
                            shape = RoundedCornerShape(radius.pill),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = touch.primaryButtonHeight),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.BookmarkBorder,
                                contentDescription = null,
                            )
                            Spacer(modifier = Modifier.width(spacing.xs))
                            Text("Save")
                        }
                        OutlinedButton(
                            onClick = onSkipClick,
                            shape = RoundedCornerShape(radius.pill),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = touch.primaryButtonHeight),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SkipNext,
                                contentDescription = null,
                            )
                            Spacer(modifier = Modifier.width(spacing.xs))
                            Text("Skip")
                        }
                    }

                    if (!album.curatorNote.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(spacing.xl))
                        EditorialDivider()
                        Spacer(modifier = Modifier.height(spacing.lg))
                        Text(
                            text = "About the album",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Spacer(modifier = Modifier.height(spacing.xs))
                        Text(
                            text = album.curatorNote,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    Spacer(modifier = Modifier.height(spacing.lg))
                    EditorialDivider()
                    EditorialNavRow(
                        title = "Tracklist & credits",
                        subtitle = "Songs, producers, engineers, and liner details",
                        leadingIcon = Icons.Rounded.Album,
                        onClick = { onOpenAlbum(album.id) },
                    )
                    EditorialDivider()
                    EditorialNavRow(
                        title = album.artistName,
                        subtitle = "Bio, discography, and related artists",
                        leadingIcon = Icons.Rounded.Person,
                        onClick = { onOpenArtist(album.artistName) },
                    )
                    EditorialDivider()
                }
            }
        }
    }
}
