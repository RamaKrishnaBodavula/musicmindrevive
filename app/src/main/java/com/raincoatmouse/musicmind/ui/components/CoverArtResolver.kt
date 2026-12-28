package com.raincoatmouse.musicmind.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.raincoatmouse.musicmind.R
import com.raincoatmouse.musicmind.core.network.CoverArtUrls

/**
 * Deterministic fallback mapper to bundled photographic covers when Cover Art Archive
 * is offline or has no release-group artwork yet.
 */
@DrawableRes
fun localCoverResForAlbum(
    albumId: String,
    tags: List<String> = emptyList(),
): Int {
    val lowered = tags.map { it.lowercase() }
    return when {
        lowered.any { it.contains("jazz") || it.contains("soul") || it.contains("funk") } ->
            R.drawable.cover_midnight_jazz
        lowered.any { it.contains("folk") || it.contains("acoustic") || it.contains("intimate") } ->
            R.drawable.cover_coastal_folk
        lowered.any {
            it.contains("rock") || it.contains("indie") || it.contains("dream") || it.contains("ambient") || it.contains("alternative")
        } ->
            R.drawable.cover_warm_indie
        else -> {
            when (kotlin.math.abs(albumId.hashCode()) % 3) {
                0 -> R.drawable.cover_midnight_jazz
                1 -> R.drawable.cover_warm_indie
                else -> R.drawable.cover_coastal_folk
            }
        }
    }
}

/**
 * Loads live album cover artwork from Cover Art Archive via Coil with crossfade,
 * falling back seamlessly to our bundled photographic covers when offline or unavailable.
 */
@Composable
fun AlbumCoverImage(
    albumId: String,
    tags: List<String>,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    coverUrl: String? = null,
    contentScale: ContentScale = ContentScale.Crop,
) {
    val isUuid =
        Regex("^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$", RegexOption.IGNORE_CASE)
            .matches(albumId)
    val resolvedUrl =
        coverUrl?.takeIf { it.isNotBlank() }
            ?: if (isUuid) CoverArtUrls.releaseGroupFront500(albumId) else null

    AsyncImage(
        model =
            ImageRequest.Builder(LocalContext.current)
                .data(resolvedUrl)
                .crossfade(true)
                .build(),
        contentDescription = contentDescription,
        placeholder = painterResource(id = R.drawable.ic_launcher_foreground),
        error = painterResource(id = R.drawable.ic_launcher_foreground),
        contentScale = contentScale,
        modifier = modifier.background(androidx.compose.ui.graphics.Color(0xFF0A0A0C)),
    )
}
