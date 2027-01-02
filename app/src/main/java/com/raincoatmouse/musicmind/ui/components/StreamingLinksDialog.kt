package com.raincoatmouse.musicmind.ui.components

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.raincoatmouse.musicmind.R
import com.raincoatmouse.musicmind.core.network.StreamingLinkResolver
import com.raincoatmouse.musicmind.domain.model.StreamingLink
import com.raincoatmouse.musicmind.domain.model.StreamingPlatform
import com.raincoatmouse.musicmind.ui.theme.MusicMindTheme

/**
 * In-window bottom sheet showing streaming platform links with bundled brand marks
 * and an optional "Remember my choice" checkbox.
 */
@Composable
fun StreamingLinksDialog(
    albumTitle: String,
    links: List<StreamingLink>,
    isLoading: Boolean,
    onDismiss: () -> Unit,
    onRememberPlatform: ((StreamingPlatform) -> Unit)? = null,
) {
    val context = LocalContext.current
    val spacing = MusicMindTheme.spacing
    val touch = MusicMindTheme.touch
    var rememberChoice by remember { mutableStateOf(false) }

    BackHandler(onBack = onDismiss)

    Box(
        modifier =
            Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.56f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss,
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
            tonalElevation = 0.dp,
        ) {
            Column(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = spacing.lg)
                        .padding(top = spacing.sm, bottom = spacing.lg),
            ) {
                // Drag handle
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
                    text = "Listen to $albumTitle",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )

                Spacer(modifier = Modifier.height(spacing.sm))

                if (isLoading) {
                    Row(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .padding(vertical = spacing.xl),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        CircularProgressIndicator()
                    }
                } else {
                    Column(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .weight(1f, fill = false)
                                .verticalScroll(rememberScrollState()),
                    ) {
                        links.forEach { link ->
                            val brand = platformBrand(link.platform)
                            val displayName = StreamingLinkResolver.displayName(link.platform)
                            val isDirect = StreamingLinkResolver.isDirectAlbumUrl(link.url)
                            Row(
                                modifier =
                                    Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = touch.listRowMin + 8.dp)
                                        .clickable {
                                            if (rememberChoice) {
                                                onRememberPlatform?.invoke(link.platform)
                                            }
                                            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(link.url))
                                            runCatching { context.startActivity(intent) }
                                            onDismiss()
                                        }
                                        .padding(vertical = spacing.xs),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(
                                    modifier =
                                        Modifier
                                            .size(40.dp)
                                            .clip(CircleShape)
                                            .background(brand.bgColor),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        painter = painterResource(id = brand.drawableRes),
                                        contentDescription = null,
                                        tint = brand.fgColor,
                                        modifier = Modifier.size(22.dp),
                                    )
                                }
                                Spacer(modifier = Modifier.width(spacing.md))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = displayName,
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    Text(
                                        text = if (isDirect) "Open album" else "Search on $displayName",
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
                    }

                    if (onRememberPlatform != null) {
                        Spacer(modifier = Modifier.height(spacing.xs))
                        Row(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = touch.min)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { rememberChoice = !rememberChoice }
                                    .padding(vertical = spacing.xxs),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Checkbox(
                                checked = rememberChoice,
                                onCheckedChange = { rememberChoice = it },
                            )
                            Spacer(modifier = Modifier.width(spacing.xxs))
                            Text(
                                text = "Remember my choice",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }
            }
        }
    }
}

private data class PlatformBrandStyle(
    val bgColor: Color,
    val fgColor: Color,
    val drawableRes: Int,
)

private fun platformBrand(platform: StreamingPlatform): PlatformBrandStyle =
    when (platform) {
        StreamingPlatform.SPOTIFY ->
            PlatformBrandStyle(Color(0xFF1DB954), Color(0xFF0A0A0C), R.drawable.ic_brand_spotify)
        StreamingPlatform.APPLE_MUSIC ->
            PlatformBrandStyle(Color(0xFFFA243C), Color.White, R.drawable.ic_brand_apple_music)
        StreamingPlatform.YOUTUBE_MUSIC ->
            PlatformBrandStyle(Color(0xFFFF0000), Color.White, R.drawable.ic_brand_youtube_music)
        StreamingPlatform.TIDAL ->
            PlatformBrandStyle(Color(0xFF0A0A0C), Color.White, R.drawable.ic_brand_tidal)
        StreamingPlatform.BANDCAMP ->
            PlatformBrandStyle(Color(0xFF1DA0C3), Color.White, R.drawable.ic_brand_bandcamp)
        StreamingPlatform.ASK ->
            PlatformBrandStyle(Color(0xFF3A3A42), Color.White, R.drawable.ic_brand_apple_music)
    }
