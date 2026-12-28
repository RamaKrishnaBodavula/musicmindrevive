package com.raincoatmouse.musicmind.feature.spotlight

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.raincoatmouse.musicmind.domain.model.Album
import com.raincoatmouse.musicmind.ui.components.AlbumCoverImage
import com.raincoatmouse.musicmind.ui.components.GenreTagRow
import com.raincoatmouse.musicmind.ui.components.LinerNotesPanel
import com.raincoatmouse.musicmind.ui.theme.MusicMindTheme

@Composable
fun SpotlightScreen(
    album: Album?,
    canGoPrevious: Boolean,
    isLoading: Boolean,
    transitionDirection: Int = 1,
    onListenClick: (Album) -> Unit,
    onPreviousClick: () -> Unit,
    onSkipClick: () -> Unit,
    onSaveClick: () -> Unit,
    onCoverClick: (Album) -> Unit = {},
    onOpenAlbum: (String) -> Unit,
    onOpenArtist: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = MusicMindTheme.spacing
    val radius = MusicMindTheme.radius
    val touch = MusicMindTheme.touch
    val bgColor = MaterialTheme.colorScheme.background

    Box(
        modifier =
            modifier
                .fillMaxSize()
                .background(bgColor),
    ) {
        when {
            isLoading -> {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
            }

            album == null -> {
                Column(
                    modifier =
                        Modifier
                            .align(Alignment.Center)
                            .padding(horizontal = spacing.xl),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(spacing.xs),
                ) {
                    Text(
                        text = "No album lined up yet",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = "Your daily pick appears once the catalog loads.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            else -> {
                AnimatedContent(
                    targetState = album,
                    contentKey = { it.id },
                    transitionSpec = {
                        val dir = if (transitionDirection >= 0) 1 else -1
                        val spec = tween<androidx.compose.ui.unit.IntOffset>(durationMillis = 320, easing = FastOutSlowInEasing)
                        val fadeSpec = tween<Float>(durationMillis = 280, easing = FastOutSlowInEasing)
                        (slideInHorizontally(animationSpec = spec) { width -> dir * (width / 5) } + fadeIn(fadeSpec))
                            .togetherWith(
                                slideOutHorizontally(animationSpec = spec) { width -> -dir * (width / 5) } +
                                    fadeOut(fadeSpec),
                            )
                    },
                    label = "spotlight_album_transition",
                ) { current ->
                    Column(
                        modifier =
                            Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .padding(bottom = spacing.xl),
                    ) {
                        // Full-bleed hero cover kept bright with a gentle bottom scrim only
                        Box(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .height(380.dp)
                                    .clickable { onCoverClick(current) },
                        ) {
                            AlbumCoverImage(
                                albumId = current.id,
                                tags = current.genres,
                                coverUrl = current.coverUrl,
                                contentDescription = "${current.title} cover art",
                                modifier = Modifier.fillMaxSize(),
                            )
                            Box(
                                modifier =
                                    Modifier
                                        .fillMaxWidth()
                                        .height(120.dp)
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
                            Column(
                                modifier =
                                    Modifier
                                        .align(Alignment.BottomStart)
                                        .padding(horizontal = spacing.lg, vertical = spacing.xs),
                                verticalArrangement = Arrangement.spacedBy(spacing.xxs),
                            ) {
                                Text(
                                    text = current.title,
                                    style = MaterialTheme.typography.displaySmall,
                                    color = MaterialTheme.colorScheme.onBackground,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text =
                                        listOfNotNull(current.artistName, current.releaseYear?.toString())
                                            .joinToString(" · "),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }

                        Column(
                            modifier = Modifier.padding(horizontal = spacing.lg, vertical = spacing.md),
                            verticalArrangement = Arrangement.spacedBy(spacing.md),
                        ) {
                            // Thumb-zone pill action row: Previous / Listen / Save / Skip
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(spacing.xs),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                if (canGoPrevious) {
                                    Surface(
                                        onClick = onPreviousClick,
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                                        modifier = Modifier.size(touch.primaryButtonHeight),
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Rounded.SkipPrevious,
                                                contentDescription = "Previous album",
                                                tint = MaterialTheme.colorScheme.onSurface,
                                            )
                                        }
                                    }
                                }

                                Button(
                                    onClick = { onListenClick(current) },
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
                                    Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                                    Spacer(modifier = Modifier.width(spacing.xxs))
                                    Text("Listen")
                                }

                                Surface(
                                    onClick = onSaveClick,
                                    shape = RoundedCornerShape(radius.pill),
                                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                                    modifier = Modifier.heightIn(min = touch.primaryButtonHeight),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = spacing.md),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(spacing.xxs),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.BookmarkBorder,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurface,
                                        )
                                        Text(
                                            text = "Save",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.onSurface,
                                        )
                                    }
                                }

                                Surface(
                                    onClick = onSkipClick,
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                                    modifier = Modifier.size(touch.primaryButtonHeight),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Rounded.SkipNext,
                                            contentDescription = "Next random album",
                                            tint = MaterialTheme.colorScheme.onSurface,
                                        )
                                    }
                                }
                            }

                            GenreTagRow(tags = current.genres)

                            LinerNotesPanel(
                                story = current.story ?: current.curatorNote,
                                listenFor = current.listenFor,
                                bestMoment = current.bestMoment,
                                recordedAt = current.recordedAt,
                                footer = {
                                    Row(horizontalArrangement = Arrangement.spacedBy(spacing.sm)) {
                                        TextButton(
                                            onClick = { onOpenAlbum(current.id) },
                                            contentPadding = PaddingValues(0.dp),
                                        ) {
                                            Text("Tracklist & credits ›")
                                        }
                                        TextButton(
                                            onClick = { onOpenArtist(current.artistName) },
                                            contentPadding = PaddingValues(0.dp),
                                        ) {
                                            Text("Artist ›")
                                        }
                                    }
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}
