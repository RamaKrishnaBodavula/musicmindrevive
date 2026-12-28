package com.raincoatmouse.musicmind.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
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
 * Picker dialog allowing users to save an album to any existing crate or create a new one inline.
 */
@Composable
fun SaveToListDialog(
    lists: List<UserList>,
    onSelectList: (Long) -> Unit,
    onCreateListAndSave: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val spacing = MusicMindTheme.spacing
    val touch = MusicMindTheme.touch
    var newListName by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Text(
                text = "Save to crate",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                lists.forEachIndexed { index, list ->
                    val count = if (list.itemCount == 1) "1 album" else "${list.itemCount} albums"
                    EditorialNavRow(
                        title = list.name,
                        leadingIcon = if (list.isDefault) Icons.Rounded.Bookmark else Icons.Rounded.LibraryMusic,
                        trailingText = count,
                        onClick = {
                            onSelectList(list.id)
                            onDismiss()
                        },
                    )
                    if (index < lists.lastIndex) {
                        EditorialDivider()
                    }
                }

                Spacer(modifier = Modifier.height(spacing.md))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(spacing.xs),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedTextField(
                        value = newListName,
                        onValueChange = { newListName = it },
                        placeholder = { Text("New crate name") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(modifier = Modifier.width(spacing.xxs))
                    Button(
                        onClick = {
                            val trimmed = newListName.trim()
                            if (trimmed.isNotEmpty()) {
                                onCreateListAndSave(trimmed)
                                onDismiss()
                            }
                        },
                        enabled = newListName.isNotBlank(),
                        modifier = Modifier.heightIn(min = touch.min),
                    ) {
                        Text("Add")
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        },
    )
}
