package com.example.roam.feature.journal.editor

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import com.example.roam.core.designsystem.component.RoamSectionHeader
import com.example.roam.core.designsystem.component.RoamTag
import com.example.roam.core.designsystem.component.RoamTextField
import com.example.roam.core.designsystem.theme.RoamTheme
import com.example.roam.core.domain.model.Collection
import com.example.roam.feature.journal.tag.TagChip

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun OrganizeEditorUi(
    collections: List<Collection>,
    collectionId: String?,
    tags: List<TagChip>,
    onCollectionChange: (String?) -> Unit,
    onAddTag: (String) -> Unit,
    onRemoveTag: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = RoamTheme.spacing
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(spacing.md)) {
        RoamSectionHeader("Organize")

        if (collections.isNotEmpty()) {
            Text("Collection", style = RoamTheme.typography.label, color = RoamTheme.colors.textSecondary)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(spacing.sm), verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                RoamTag(
                    label = "None",
                    selected = collectionId == null,
                    onClick = { onCollectionChange(null) },
                )
                collections.forEach { collection ->
                    RoamTag(
                        label = collection.name,
                        selected = collection.id == collectionId,
                        onClick = { onCollectionChange(collection.id) },
                    )
                }
            }
        }

        Text("Tags", style = RoamTheme.typography.label, color = RoamTheme.colors.textSecondary)
        if (tags.isNotEmpty()) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(spacing.sm), verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                tags.forEach { tag ->
                    RoamTag(label = tag.name, onRemove = { onRemoveTag(tag.normalized) })
                }
            }
        }
        TagInput(onAddTag)
    }
}

@Composable
private fun TagInput(onAddTag: (String) -> Unit) {
    var text by remember { mutableStateOf("") }
    val submit = {
        if (text.isNotBlank()) {
            onAddTag(text)
            text = ""
        }
    }
    Row(Modifier.fillMaxWidth()) {
        RoamTextField(
            value = text,
            onValueChange = { text = it.replace("\n", "") },
            placeholder = "Add a tag",
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { submit() }),
        )
    }
}
