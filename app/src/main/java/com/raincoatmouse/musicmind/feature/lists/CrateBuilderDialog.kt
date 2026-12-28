package com.raincoatmouse.musicmind.feature.lists

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.raincoatmouse.musicmind.domain.model.CrateBuilder
import com.raincoatmouse.musicmind.domain.model.EraFilter
import com.raincoatmouse.musicmind.domain.model.SeedAlbum
import com.raincoatmouse.musicmind.ui.theme.MusicMindTheme

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CrateBuilderDialog(
    catalog: List<SeedAlbum>,
    onBuild: (name: String, albums: List<SeedAlbum>) -> Unit,
    onDismiss: () -> Unit,
) {
    val spacing = MusicMindTheme.spacing
    val touch = MusicMindTheme.touch

    val tags = remember(catalog) { CrateBuilder.availableTags(catalog, maxTags = 10) }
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

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Text(
                text = "Build a crate",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
        },
        text = {
            Column(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(spacing.md),
            ) {
                Text(
                    text = "Mood or sound",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(spacing.xs),
                    verticalArrangement = Arrangement.spacedBy(spacing.xs),
                ) {
                    FilterChip(
                        selected = selectedTag == null,
                        onClick = { selectedTag = null },
                        label = { Text("Any") },
                        modifier = Modifier.heightIn(min = touch.min),
                    )
                    tags.forEach { tag ->
                        FilterChip(
                            selected = selectedTag == tag,
                            onClick = { selectedTag = if (selectedTag == tag) null else tag },
                            label = { Text(tag) },
                            modifier = Modifier.heightIn(min = touch.min),
                        )
                    }
                }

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
                        FilterChip(
                            selected = selectedEra == era,
                            onClick = { selectedEra = era },
                            label = { Text(era.label) },
                            modifier = Modifier.heightIn(min = touch.min),
                        )
                    }
                }

                Text(
                    text = "Crate size",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(spacing.xs)) {
                    listOf(5, 8, 12).forEach { count ->
                        FilterChip(
                            selected = selectedSize == count,
                            onClick = { selectedSize = count },
                            label = { Text("$count albums") },
                            modifier = Modifier.heightIn(min = touch.min),
                        )
                    }
                }

                OutlinedTextField(
                    value = customName,
                    onValueChange = { customName = it },
                    placeholder = { Text(suggestedName) },
                    label = { Text("Crate name (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )

                Text(
                    text =
                        if (matches.isEmpty()) {
                            "No albums match that combination — try broadening your choices."
                        } else {
                            "${matches.size} matching ${if (matches.size == 1) "record" else "records"} available."
                        },
                    style = MaterialTheme.typography.labelSmall,
                    color =
                        if (matches.isEmpty()) {
                            MaterialTheme.colorScheme.error
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val chosen = CrateBuilder.buildCrate(catalog, selectedTag, selectedEra, selectedSize)
                    val finalName = customName.trim().ifBlank { suggestedName }
                    onBuild(finalName, chosen)
                    onDismiss()
                },
                enabled = matches.isNotEmpty(),
            ) {
                Text("Build crate")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        },
    )
}
