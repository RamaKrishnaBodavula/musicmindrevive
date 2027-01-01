package com.raincoatmouse.musicmind.ui.components

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Waves
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.raincoatmouse.musicmind.core.network.StreamingLinkResolver
import com.raincoatmouse.musicmind.domain.model.StreamingLink
import com.raincoatmouse.musicmind.domain.model.StreamingPlatform
import com.raincoatmouse.musicmind.ui.theme.MusicMindTheme

@Composable
fun StreamingLinksDialog(
    albumTitle: String,
    links: List<StreamingLink>,
    isLoading: Boolean,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val spacing = MusicMindTheme.spacing
    val touch = MusicMindTheme.touch

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Text(
                text = "Listen to $albumTitle",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
        },
        text = {
            if (isLoading) {
                Row(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .padding(vertical = spacing.lg),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    CircularProgressIndicator()
                }
            } else {
                Column(modifier = Modifier.fillMaxWidth()) {
                    links.forEachIndexed { index, link ->
                        val brand = platformBrand(link.platform)
                        Row(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = touch.listRowMin)
                                    .clickable {
                                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(link.url))
                                        runCatching { context.startActivity(intent) }
                                        onDismiss()
                                    }.padding(vertical = spacing.xs),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier =
                                    Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(brand.bgColor),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = brand.icon,
                                    contentDescription = null,
                                    tint = brand.fgColor,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                            Spacer(modifier = Modifier.width(spacing.sm))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = StreamingLinkResolver.displayName(link.platform),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                val isDirect = StreamingLinkResolver.isDirectAlbumUrl(link.url)
                                Text(
                                    text =
                                        if (isDirect) {
                                            "Open album"
                                        } else {
                                            "Search on ${StreamingLinkResolver.displayName(link.platform)}"
                                        },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        if (index < links.lastIndex) {
                            EditorialDivider()
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close")
            }
        },
    )
}

private data class PlatformBrandStyle(
    val bgColor: Color,
    val fgColor: Color,
    val icon: ImageVector,
    val subtitle: String,
)

private fun platformBrand(platform: StreamingPlatform): PlatformBrandStyle =
    when (platform) {
        StreamingPlatform.SPOTIFY ->
            PlatformBrandStyle(Color(0xFF1DB954), Color(0xFF0A0A0C), Icons.Rounded.GraphicEq, "Open in Spotify")
        StreamingPlatform.APPLE_MUSIC ->
            PlatformBrandStyle(Color(0xFFFA243C), Color.White, Icons.Rounded.MusicNote, "Open in Apple Music")
        StreamingPlatform.YOUTUBE_MUSIC ->
            PlatformBrandStyle(Color(0xFFFF0000), Color.White, Icons.Rounded.PlayArrow, "Open in YouTube Music")
        StreamingPlatform.TIDAL ->
            PlatformBrandStyle(Color(0xFF0F172A), Color(0xFF38BDF8), Icons.Rounded.Waves, "Open in Tidal")
        StreamingPlatform.BANDCAMP ->
            PlatformBrandStyle(Color(0xFF1DA0C3), Color.White, Icons.Rounded.Album, "Open in Bandcamp")
        StreamingPlatform.ASK ->
            PlatformBrandStyle(Color(0xFF3A3A42), Color.White, Icons.Rounded.MusicNote, "Choose app")
    }
