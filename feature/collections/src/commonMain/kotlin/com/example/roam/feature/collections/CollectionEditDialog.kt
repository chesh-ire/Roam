package com.example.roam.feature.collections

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.example.roam.core.designsystem.component.RoamButton
import com.example.roam.core.designsystem.component.RoamButtonStyle
import com.example.roam.core.designsystem.component.RoamTextField
import com.example.roam.core.designsystem.theme.RoamTheme

@Composable
internal fun CollectionEditDialog(
    title: String,
    initialName: String,
    initialDescription: String,
    errorText: String?,
    onConfirm: (String, String?) -> Unit,
    onDismiss: () -> Unit,
) {
    var name by remember { mutableStateOf(initialName) }
    var description by remember { mutableStateOf(initialDescription) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, style = RoamTheme.typography.title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(RoamTheme.spacing.md)) {
                RoamTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = "Name",
                    placeholder = "Lisbon in winter",
                    isError = errorText != null,
                    supportingText = errorText,
                )
                RoamTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = "Description",
                    placeholder = "What ties these entries together",
                    singleLine = false,
                    minLines = 2,
                )
            }
        },
        confirmButton = { RoamButton("Save", onClick = { onConfirm(name, description.ifBlank { null }) }) },
        dismissButton = { RoamButton("Cancel", onClick = onDismiss, style = RoamButtonStyle.Quiet) },
        shape = RoamTheme.shapes.lg,
    )
}
