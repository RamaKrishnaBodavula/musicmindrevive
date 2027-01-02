package com.raincoatmouse.musicmind.feature.spotlight

import android.graphics.drawable.BitmapDrawable
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.raincoatmouse.musicmind.R
import com.raincoatmouse.musicmind.domain.model.Album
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
        // Living Covers single-Canvas atmosphere stays behind the flat editorial layout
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
                        val spec =
                            tween<androidx.compose.ui.unit.IntOffset>(
                                durationMillis = 300,
                                easing = FastOutSlowInEasing,
                            )
                        val fadeSpec = tween<Float>(durationMillis = 260, easing = FastOutSlowInEasing)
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
                    val scrollState = rememberScrollState()
                    val stickyThresholdPx = with(LocalDensity.current) { 330.dp.toPx() }
                    val showStickyHeader by remember {
                        derivedStateOf { scrollState.value > stickyThresholdPx }
                    }
                    val dividerColor = activePalette.onSurface.copy(alpha = 0.14f)
                    val subtlePillColor = activePalette.onSurface.copy(alpha = 0.12f)

                    Box(modifier = Modifier.fillMaxSize()) {
                        Column(
                            modifier =
                                Modifier
                                    .fillMaxSize()
                                    .verticalScroll(scrollState)
                                    .padding(horizontal = spacing.lg)
                                    .padding(top = spacing.sm, bottom = spacing.xxl),
                        ) {
                            // Quiet editorial header
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "Today's record",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = activePalette.onSurfaceMuted,
                                )
                                Surface(
                                    onClick = { onCoverClick(current) },
                                    shape = CircleShape,
                                    color = subtlePillColor,
                                    modifier = Modifier.size(40.dp),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Outlined.Image,
                                            contentDescription = "View cover art",
                                            tint = activePalette.onSurface,
                                            modifier = Modifier.size(20.dp),
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(spacing.md))

                            // Framed square cover art so album lettering never collides with UI text
                            Box(
                                modifier =
                                    Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(1f)
                                        .clip(RoundedCornerShape(radius.card))
                                        .border(
                                            width = 0.5.dp,
                                            color = activePalette.onSurface.copy(alpha = 0.12f),
                                            shape = RoundedCornerShape(radius.card),
                                        )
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
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }

                            Spacer(modifier = Modifier.height(spacing.lg))

                            // Title and metadata cleanly below the cover
                            Text(
                                text = current.title,
                                style =
                                    LivingTypography.titleStyleFor(
                                        scene = currentScene,
                                        base = MaterialTheme.typography.headlineLarge,
                                    ),
                                color = activePalette.onSurface,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Spacer(modifier = Modifier.height(spacing.xxs))
                            Text(
                                text =
                                    listOfNotNull(current.artistName, current.releaseYear?.toString())
                                        .joinToString(" · "),
                                style = MaterialTheme.typography.titleMedium,
                                color = activePalette.onSurfaceMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )

                            Spacer(modifier = Modifier.height(spacing.lg))

                            // Thumb-zone pill action row: optional Previous / Listen / Save / Next
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(spacing.xs),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                if (canGoPrevious) {
                                    Surface(
                                        onClick = onPreviousClick,
                                        shape = CircleShape,
                                        color = subtlePillColor,
                                        modifier = Modifier.size(touch.primaryButtonHeight),
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Rounded.SkipPrevious,
                                                contentDescription = "Previous album",
                                                tint = activePalette.onSurface,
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
                                    Icon(
                                        imageVector = Icons.Rounded.PlayArrow,
                                        contentDescription = null,
                                        modifier = Modifier.size(20.dp),
                                    )
                                    Spacer(modifier = Modifier.width(spacing.xxs))
                                    Text(
                                        text = "Listen",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                    )
                                }

                                Surface(
                                    onClick = onSaveClick,
                                    shape = RoundedCornerShape(radius.pill),
                                    color = subtlePillColor,
                                    modifier = Modifier.heightIn(min = touch.primaryButtonHeight),
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.padding(horizontal = spacing.md),
                                    ) {
                                        Text(
                                            text = "Save",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = activePalette.onSurface,
                                            maxLines = 1,
                                        )
                                    }
                                }

                                Surface(
                                    onClick = onSkipClick,
                                    shape = RoundedCornerShape(radius.pill),
                                    color = subtlePillColor,
                                    modifier = Modifier.heightIn(min = touch.primaryButtonHeight),
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.padding(horizontal = spacing.md),
                                    ) {
                                        Text(
                                            text = "Next",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = activePalette.onSurface,
                                            maxLines = 1,
                                        )
                                    }
                                }
                            }

                            // Inline flat genre metadata
                            if (current.genres.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(spacing.md))
                                Text(
                                    text = current.genres.take(4).joinToString(" · "),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = activePalette.onSurfaceMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }

                            // Flat hairline-divided liner notes directly on the Living Covers canvas
                            val storyText = current.story ?: current.curatorNote
                            val highlights =
                                listOfNotNull(
                                    current.listenFor?.takeIf { it.isNotBlank() }?.let { "Listen for" to it },
                                    current.bestMoment?.takeIf { it.isNotBlank() }?.let { "When to play" to it },
                                    current.recordedAt?.takeIf { it.isNotBlank() }?.let { "Recorded" to it },
                                )

                            if (!storyText.isNullOrBlank()) {
                                Spacer(modifier = Modifier.height(spacing.lg))
                                Text(
                                    text = storyText,
                                    style =
                                        MaterialTheme.typography.bodyLarge.copy(
                                            lineHeight = 25.sp,
                                        ),
                                    color = activePalette.onSurface,
                                )
                            }

                            if (highlights.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(spacing.lg))
                                HorizontalDivider(color = dividerColor)
                                highlights.forEach { (label, value) ->
                                    Column(
                                        modifier =
                                            Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = spacing.md),
                                        verticalArrangement = Arrangement.spacedBy(spacing.xxs),
                                    ) {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = activePalette.onSurfaceMuted,
                                        )
                                        Text(
                                            text = value,
                                            style =
                                                MaterialTheme.typography.bodyLarge.copy(
                                                    lineHeight = 23.sp,
                                                ),
                                            color = activePalette.onSurface,
                                        )
                                    }
                                    HorizontalDivider(color = dividerColor)
                                }
                            } else {
                                Spacer(modifier = Modifier.height(spacing.lg))
                                HorizontalDivider(color = dividerColor)
                            }

                            // Full-width flat editorial navigation rows
                            SpotlightChevronRow(
                                label = "Tracklist and credits",
                                textColor = activePalette.onSurface,
                                iconColor = activePalette.onSurfaceMuted,
                                onClick = { onOpenAlbum(current.id) },
                            )
                            HorizontalDivider(color = dividerColor)
                            SpotlightChevronRow(
                                label = "About ${current.artistName}",
                                textColor = activePalette.onSurface,
                                iconColor = activePalette.onSurfaceMuted,
                                onClick = { onOpenArtist(current.artistName) },
                            )
                            HorizontalDivider(color = dividerColor)
                        }

                        // Compact sticky header fading in after scrolling past the hero cover
                        AnimatedVisibility(
                            visible = showStickyHeader,
                            enter = fadeIn(tween(180)),
                            exit = fadeOut(tween(140)),
                            modifier = Modifier.align(Alignment.TopCenter),
                        ) {
                            Column(
                                modifier =
                                    Modifier
                                        .fillMaxWidth()
                                        .background(activePalette.base.copy(alpha = 0.94f)),
                            ) {
                                Row(
                                    modifier =
                                        Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = spacing.lg, vertical = spacing.sm),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                                ) {
                                    AsyncImage(
                                        model =
                                            ImageRequest.Builder(context)
                                                .data(current.coverUrl)
                                                .crossfade(false)
                                                .build(),
                                        contentDescription = null,
                                        placeholder = painterResource(id = R.drawable.ic_launcher_foreground),
                                        error = painterResource(id = R.drawable.ic_launcher_foreground),
                                        contentScale = ContentScale.Crop,
                                        modifier =
                                            Modifier
                                                .size(40.dp)
                                                .clip(RoundedCornerShape(8.dp)),
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = current.title,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = activePalette.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = current.artistName,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = activePalette.onSurfaceMuted,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    Surface(
                                        onClick = { onListenClick(current) },
                                        shape = CircleShape,
                                        color =
                                            if (dynamicTintEnabled) {
                                                activePalette.onSurface
                                            } else {
                                                MaterialTheme.colorScheme.primary
                                            },
                                        modifier = Modifier.size(44.dp),
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Rounded.PlayArrow,
                                                contentDescription = "Listen",
                                                tint =
                                                    if (dynamicTintEnabled) {
                                                        activePalette.base
                                                    } else {
                                                        MaterialTheme.colorScheme.onPrimary
                                                    },
                                            )
                                        }
                                    }
                                }
                                HorizontalDivider(color = dividerColor)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SpotlightChevronRow(
    label: String,
    textColor: androidx.compose.ui.graphics.Color,
    iconColor: androidx.compose.ui.graphics.Color,
    onClick: () -> Unit,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(min = MusicMindTheme.touch.listRowMin)
                .clickable(onClick = onClick)
                .padding(vertical = MusicMindTheme.spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
            color = textColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = iconColor,
        )
    }
}
