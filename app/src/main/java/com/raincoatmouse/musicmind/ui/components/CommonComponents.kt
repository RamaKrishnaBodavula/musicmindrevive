package com.raincoatmouse.musicmind.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.raincoatmouse.musicmind.ui.theme.MusicMindTheme

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GenreTagRow(
    tags: List<String>,
    modifier: Modifier = Modifier,
) {
    if (tags.isEmpty()) return
    FlowRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(MusicMindTheme.spacing.xs),
        verticalArrangement = Arrangement.spacedBy(MusicMindTheme.spacing.xs),
    ) {
        tags.forEach { tag ->
            Surface(
                shape = RoundedCornerShape(MusicMindTheme.radius.pill),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.8f),
            ) {
                Text(
                    text = tag,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier =
                        Modifier.padding(
                            horizontal = MusicMindTheme.spacing.sm,
                            vertical = MusicMindTheme.spacing.xxs + 2.dp,
                        ),
                )
            }
        }
    }
}

/**
 * Translucent glass container mirroring prototype_v2.html surfaces.
 */
@Composable
fun GlassPanel(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = MusicMindTheme.radius.card,
    content: @Composable () -> Unit,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(cornerRadius),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.78f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
        content = content,
    )
}

@Composable
fun EditorialDivider(modifier: Modifier = Modifier) {
    HorizontalDivider(
        modifier = modifier,
        color = MaterialTheme.colorScheme.outlineVariant,
    )
}

@Composable
fun EditorialNavRow(
    title: String,
    subtitle: String? = null,
    leadingIcon: ImageVector? = null,
    trailingText: String? = null,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .heightIn(min = MusicMindTheme.touch.listRowMin)
                .clickable(onClick = onClick)
                .padding(vertical = MusicMindTheme.spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (leadingIcon != null) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onBackground,
            )
            Spacer(modifier = Modifier.width(MusicMindTheme.spacing.sm))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (!trailingText.isNullOrBlank()) {
            Spacer(modifier = Modifier.width(MusicMindTheme.spacing.sm))
            Text(
                text = trailingText,
                style = MaterialTheme.typography.labelLarge,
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

/**
 * Apple Music-inspired structured liner-note panel: short human story + scannable moments.
 */
@Composable
fun LinerNotesPanel(
    story: String?,
    listenFor: String?,
    bestMoment: String?,
    recordedAt: String?,
    modifier: Modifier = Modifier,
    footer: (@Composable () -> Unit)? = null,
) {
    if (story.isNullOrBlank() && listenFor.isNullOrBlank() && bestMoment.isNullOrBlank() && recordedAt.isNullOrBlank()) {
        return
    }

    val spacing = MusicMindTheme.spacing
    GlassPanel(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(spacing.lg),
            verticalArrangement = Arrangement.spacedBy(spacing.md),
        ) {
            if (!story.isNullOrBlank()) {
                Text(
                    text = story,
                    style =
                        MaterialTheme.typography.bodyLarge.copy(
                            lineHeight = androidx.compose.ui.unit.TextUnit(24f, androidx.compose.ui.unit.TextUnitType.Sp),
                        ),
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }

            val highlights =
                listOfNotNull(
                    listenFor?.takeIf { it.isNotBlank() }?.let { "LISTEN FOR" to it },
                    bestMoment?.takeIf { it.isNotBlank() }?.let { "WHEN TO PLAY" to it },
                    recordedAt?.takeIf { it.isNotBlank() }?.let { "RECORDED" to it },
                )

            if (highlights.isNotEmpty()) {
                EditorialDivider()
                Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                    highlights.forEach { (label, value) ->
                        Column(verticalArrangement = Arrangement.spacedBy(spacing.xxs)) {
                            Text(
                                text = label,
                                style =
                                    MaterialTheme.typography.labelSmall.copy(
                                        letterSpacing = androidx.compose.ui.unit.TextUnit(0.8f, androidx.compose.ui.unit.TextUnitType.Sp),
                                    ),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = value,
                                style =
                                    MaterialTheme.typography.bodyMedium.copy(
                                        lineHeight = androidx.compose.ui.unit.TextUnit(20f, androidx.compose.ui.unit.TextUnitType.Sp),
                                    ),
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.90f),
                            )
                        }
                    }
                }
            }

            if (footer != null) {
                EditorialDivider()
                footer()
            }
        }
    }
}
