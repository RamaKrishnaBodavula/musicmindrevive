package com.raincoatmouse.musicmind.feature.lists

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.raincoatmouse.musicmind.domain.model.CrateBuilder
import com.raincoatmouse.musicmind.domain.model.EraFilter
import com.raincoatmouse.musicmind.domain.model.SeedAlbum
import com.raincoatmouse.musicmind.ui.theme.MusicMindTheme

/**
 * In-window bottom sheet for building a smart crate by mood, era, and size.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CrateBuilderDialog(
    catalog: List<SeedAlbum>,
    onBuild: (name: String, albums: List<SeedAlbum>) -> Unit,
    onDismiss: () -> Unit,
) {
    val spacing = MusicMindTheme.spacing
    val radius = MusicMindTheme.radius
    val touch = MusicMindTheme.touch

    val tags = remember(catalog) { CrateBuilder.availableTags(catalog, maxTags = 8) }
    var selectedTag by remember { mutableStateOf<String?>(null) }
    var selectedEra by remember { mutableStateOf(EraFilter.ANY) }
    var selectedSize by remember { mutableIntStateOf(8) }
    var customName by remember { mutableStateOf("") }

    val matches =
        remember(catalog, selectedTag, selectedEra) {
            CrateBuilder.matchingAlbums(catalog, selectedTag, selectedEra)
        }
    val suggestedName =
        remember(selectedTag, selectedEra) {
            CrateBuilder.suggestName(selectedTag, selectedEra)
        }
    val buildCount = matches.size.coerceAtMost(selectedSize)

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
                    text = "Build a crate",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(modifier = Modifier.height(spacing.md))

                Column(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false)
                            .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(spacing.md),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
                        Text(
                            text = "Mood or sound",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(spacing.xs),
                            verticalArrangement = Arrangement.spacedBy(spacing.xs),
                        ) {
                            CrateOptionPill(
                                label = "Any",
                                selected = selectedTag == null,
                                onClick = { selectedTag = null },
                            )
                            tags.forEach { tag ->
                                CrateOptionPill(
                                    label = tag,
                                    selected = selectedTag == tag,
                                    onClick = { selectedTag = if (selectedTag == tag) null else tag },
                                )
                            }
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
                        Text(
                            text = "Era",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(spacing.xs),
                            verticalArrangement = Arrangement.spacedBy(spacing.xs),
                        ) {
                            EraFilter.entries.forEach { era ->
                                CrateOptionPill(
                                    label = era.label,
                                    selected = selectedEra == era,
                                    onClick = { selectedEra = era },
                                )
                            }
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
                        Text(
                            text = "Size",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(spacing.xs)) {
                            listOf(5, 8, 12).forEach { count ->
                                CrateOptionPill(
                                    label = "$count",
                                    selected = selectedSize == count,
                                    onClick = { selectedSize = count },
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = customName,
                        onValueChange = { customName = it },
                        placeholder = { Text(suggestedName) },
                        label = { Text("Name (optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )

                    if (matches.isEmpty()) {
                        Text(
                            text = "No albums match that combination — try broadening your choices.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }

                Spacer(modifier = Modifier.height(spacing.md))

                Button(
                    onClick = {
                        val chosen = CrateBuilder.buildCrate(catalog, selectedTag, selectedEra, selectedSize)
                        val finalName = customName.trim().ifBlank { suggestedName }
                        onBuild(finalName, chosen)
                        onDismiss()
                    },
                    enabled = matches.isNotEmpty(),
                    shape = RoundedCornerShape(radius.pill),
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .heightIn(min = touch.primaryButtonHeight),
                ) {
                    Text(
                        text =
                            if (buildCount == 1) {
                                "Build 1 album"
                            } else {
                                "Build $buildCount albums"
                            },
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    )
                }
            }
        }
    }
}

@Composable
private fun CrateOptionPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val container =
        if (selected) {
            MaterialTheme.colorScheme.onSurface
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f)
        }
    val content =
        if (selected) {
            MaterialTheme.colorScheme.surface
        } else {
            MaterialTheme.colorScheme.onSurface
        }
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(MusicMindTheme.radius.pill),
        color = container,
        modifier = Modifier.heightIn(min = 40.dp),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = MusicMindTheme.spacing.md),
        ) {
            Text(
                text = label,
                style =
                    MaterialTheme.typography.labelLarge.copy(
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                    ),
                color = content,
                maxLines = 1,
            )
        }
    }
}
