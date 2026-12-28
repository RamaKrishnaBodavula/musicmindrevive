package com.raincoatmouse.musicmind.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.raincoatmouse.musicmind.domain.model.UserList
import com.raincoatmouse.musicmind.ui.theme.MusicMindTheme

/**
 * Multi-select picker dialog allowing users to check/uncheck any crates
 * and commit all changes with a single Save tap.
 */
@Composable
fun SaveToListDialog(
    lists: List<UserList>,
    initialSelectedIds: Set<Long>,
    onConfirmSave: (selectedIds: Set<Long>, newListName: String?) -> Unit,
    onDismiss: () -> Unit,
) {
    val spacing = MusicMindTheme.spacing
    val touch = MusicMindTheme.touch
    var selectedIds by remember(initialSelectedIds) { mutableStateOf(initialSelectedIds) }
    var newListName by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Text(
                text = "Save to lists",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                lists.forEachIndexed { index, list ->
                    val checked = list.id in selectedIds
                    val count = if (list.itemCount == 1) "1 album" else "${list.itemCount} albums"
                    Row(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .heightIn(min = touch.listRowMin)
                                .clickable {
                                    selectedIds =
                                        if (checked) {
                                            selectedIds - list.id
                                        } else {
                                            selectedIds + list.id
                                        }
                                }.padding(vertical = spacing.xxs),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Checkbox(
                            checked = checked,
                            onCheckedChange = { nowChecked ->
                                selectedIds =
                                    if (nowChecked) {
                                        selectedIds + list.id
                                    } else {
                                        selectedIds - list.id
                                    }
                            },
                        )
                        Spacer(modifier = Modifier.width(spacing.xs))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = list.name,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = count,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    if (index < lists.lastIndex) {
                        EditorialDivider()
                    }
                }

                Spacer(modifier = Modifier.height(spacing.md))
                OutlinedTextField(
                    value = newListName,
                    onValueChange = { newListName = it },
                    label = { Text("Or create a new list") },
                    placeholder = { Text("Late night favorites") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmed = newListName.trim().takeIf { it.isNotEmpty() }
                    onConfirmSave(selectedIds, trimmed)
                    onDismiss()
                },
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        },
    )
}
