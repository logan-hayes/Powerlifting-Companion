package com.example.powerlifter_companion.ui.Components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/**
 * Edits a block or workout. Pass [initialNotes] to show a notes field too;
 * leave it null for things that have no notes. [extraContent] goes below.
 */
@Composable
fun EditNameDialog(
    title: String,
    initialName: String,
    onDismiss: () -> Unit,
    onSave: (name: String, notes: String) -> Unit,
    initialNotes: String? = null,
    extraContent: @Composable () -> Unit = {}
) {
    var name by rememberSaveable { mutableStateOf(initialName) }
    var notes by rememberSaveable { mutableStateOf(initialNotes.orEmpty()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Name") },
                    singleLine = true,
                    colors = darkFieldColors()
                )
                if (initialNotes != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Notes") },
                        colors = darkFieldColors()
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                extraContent()
            }
        },
        // Dark like the app's other sheets, so the white fields stay readable
        // even when the phone is in light mode.
        containerColor = Color(0xFF1E1E1E),
        titleContentColor = Color.White,
        confirmButton = {
            Button(
                onClick = {
                    onSave(name.trim(), notes.trim())
                    onDismiss()
                },
                enabled = name.isNotBlank()
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color.DarkGray,
                    contentColor = Color.White
                )
            ) {
                Text("Cancel")
            }
        }
    )
}
