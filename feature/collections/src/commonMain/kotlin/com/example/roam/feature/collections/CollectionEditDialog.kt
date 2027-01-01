package com.example.roam.feature.collections

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.input.ImeAction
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
    var name by rememberSaveable { mutableStateOf(initialName) }
    var description by rememberSaveable { mutableStateOf(initialDescription) }
    // Land focus on the name field when the dialog opens so a keyboard user can type at once;
    // Escape dismisses it (handled by the dialog itself).
    val nameFocus = remember { FocusRequester() }
    LaunchedEffect(Unit) { nameFocus.requestFocus() }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, style = RoamTheme.typography.title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(RoamTheme.spacing.md)) {
                RoamTextField(
                    value = name,
                    onValueChange = { name = it },
                    modifier = Modifier.focusRequester(nameFocus),
                    label = "Name",
                    placeholder = "Lisbon in winter",
                    isError = errorText != null,
                    supportingText = errorText,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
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
