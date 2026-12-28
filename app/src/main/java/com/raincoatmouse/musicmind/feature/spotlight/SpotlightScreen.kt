package com.raincoatmouse.musicmind.feature.spotlight

import android.graphics.drawable.BitmapDrawable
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.raincoatmouse.musicmind.R
import com.raincoatmouse.musicmind.domain.model.Album
import com.raincoatmouse.musicmind.ui.components.GenreTagRow
import com.raincoatmouse.musicmind.ui.components.LinerNotesPanel
import com.raincoatmouse.musicmind.ui.livingcovers.CoverScene
import com.raincoatmouse.musicmind.ui.livingcovers.LivingAtmosphereBackground
import com.raincoatmouse.musicmind.ui.livingcovers.LivingPalette
import com.raincoatmouse.musicmind.ui.livingcovers.LivingTypography
import com.raincoatmouse.musicmind.ui.livingcovers.rememberMotionAllowed
import com.raincoatmouse.musicmind.ui.theme.MusicMindTheme

@Composable
fun SpotlightScreen(
    album: Album?,
    canGoPrevious: Boolean,
    isLoading: Boolean,
    transitionDirection: Int = 1,
    dynamicTintEnabled: Boolean = true,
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
    val isDarkTheme = bgColor.luminance() < 0.5f
    val motionAllowed = rememberMotionAllowed(isVisible = true)

    val scene = remember(album?.id, album?.scene) { CoverScene.fromTag(album?.scene) }
    var livingPalette by remember(album?.id, isDarkTheme) {
        mutableStateOf(LivingPalette.defaultFor(isDarkTheme))
    }
    val activePalette = if (dynamicTintEnabled) livingPalette else LivingPalette.defaultFor(isDarkTheme)

    Box(modifier = modifier.fillMaxSize()) {
        // Living Covers single-Canvas atmosphere (colors only when untagged; snow+peaks for Kid A)
        LivingAtmosphereBackground(
            palette = activePalette,
            scene = scene,
            animateMotion = motionAllowed,
            showTint = dynamicTintEnabled,
        )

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
                        color = activePalette.onSurface,
                    )
                    Text(
                        text = "Your daily pick appears once the catalog loads.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = activePalette.onSurfaceMuted,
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
                    val currentScene = remember(current.id, current.scene) { CoverScene.fromTag(current.scene) }
                    val context = LocalContext.current

                    Column(
                        modifier =
                            Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .padding(bottom = spacing.xl),
                    ) {
                        // Full-bleed hero cover dissolving seamlessly into the LivingAtmosphereBackground
                        Box(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .height(380.dp)
                                    .clickable { onCoverClick(current) },
                        ) {
                            AsyncImage(
                                model =
                                    ImageRequest.Builder(context)
                                        .data(current.coverUrl)
                                        .allowHardware(false)
                                        .crossfade(true)
                                        .build(),
                                contentDescription = "${current.title} cover art",
                                placeholder = painterResource(id = R.drawable.ic_launcher_foreground),
                                error = painterResource(id = R.drawable.ic_launcher_foreground),
                                contentScale = ContentScale.Crop,
                                onSuccess = { state ->
                                    if (current.id == album.id) {
                                        val bmp = (state.result.drawable as? BitmapDrawable)?.bitmap
                                        livingPalette =
                                            LivingPalette.extract(
                                                cacheKey = current.id,
                                                bitmap = bmp,
                                                fallbackIsDark = isDarkTheme,
                                            )
                                    }
                                },
                                modifier =
                                    Modifier
                                        .fillMaxSize()
                                        .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
                                        .drawWithContent {
                                            drawContent()
                                            drawRect(
                                                brush =
                                                    Brush.verticalGradient(
                                                        0.0f to Color.Black,
                                                        0.48f to Color.Black,
                                                        0.78f to Color.Black.copy(alpha = 0.45f),
                                                        1.0f to Color.Transparent,
                                                    ),
                                                blendMode = BlendMode.DstIn,
                                            )
                                        },
                            )
                            // Gentle feather wash behind title only so text stays crisp without creating a seam
                            Box(
                                modifier =
                                    Modifier
                                        .fillMaxWidth()
                                        .height(140.dp)
                                        .align(Alignment.BottomCenter)
                                        .background(
                                            Brush.verticalGradient(
                                                0.0f to Color.Transparent,
                                                0.55f to activePalette.scrimColor.copy(alpha = 0.34f),
                                                1.0f to Color.Transparent,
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
                                    style =
                                        LivingTypography.titleStyleFor(
                                            scene = currentScene,
                                            base = MaterialTheme.typography.displaySmall,
                                        ),
                                    color = activePalette.onSurface,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text =
                                        listOfNotNull(current.artistName, current.releaseYear?.toString())
                                            .joinToString(" · "),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = activePalette.onSurfaceMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }

                        Column(
                            modifier = Modifier.padding(horizontal = spacing.lg, vertical = spacing.lg),
                            verticalArrangement = Arrangement.spacedBy(spacing.lg),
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
                                            containerColor =
                                                if (dynamicTintEnabled) {
                                                    activePalette.onSurface
                                                } else {
                                                    MaterialTheme.colorScheme.primary
                                                },
                                            contentColor =
                                                if (dynamicTintEnabled) {
                                                    activePalette.base
                                                } else {
                                                    MaterialTheme.colorScheme.onPrimary
                                                },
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
