package com.example.roam.feature.journal.attachment

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.example.roam.core.designsystem.component.RoamButton
import com.example.roam.core.designsystem.component.RoamButtonStyle
import com.example.roam.core.designsystem.component.RoamImage
import com.example.roam.core.designsystem.component.RoamSectionHeader
import com.example.roam.core.designsystem.component.RoamTextField
import com.example.roam.core.designsystem.theme.RoamTheme

/** The photographs section of the editor: add, caption, reorder and remove. */
@Composable
internal fun AttachmentsEditorUi(
    state: AttachmentsState,
    isCameraAvailable: Boolean,
    onAddPhotos: () -> Unit,
    onCapture: () -> Unit,
    onCaptionChange: (String, String) -> Unit,
    onMove: (Int, Int) -> Unit,
    onRemove: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(RoamTheme.spacing.md)) {
        RoamSectionHeader(
            title = "Photographs",
            supportingText = if (state.importFailed) "Some photos couldn't be added." else null,
        )
        state.images.forEachIndexed { index, image ->
            AttachmentRow(
                image = image,
                isFirst = index == 0,
                isLast = index == state.images.lastIndex,
                onCaptionChange = { onCaptionChange(image.id, it) },
                onMoveUp = { onMove(index, index - 1) },
                onMoveDown = { onMove(index, index + 1) },
                onRemove = { onRemove(image.id) },
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(RoamTheme.spacing.sm)) {
            RoamButton("Add photos", onClick = onAddPhotos, style = RoamButtonStyle.Secondary, enabled = !state.isWorking)
            if (isCameraAvailable) {
                RoamButton("Camera", onClick = onCapture, style = RoamButtonStyle.Secondary, enabled = !state.isWorking)
            }
        }
    }
}

@Composable
private fun AttachmentRow(
    image: DraftAttachment,
    isFirst: Boolean,
    isLast: Boolean,
    onCaptionChange: (String) -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onRemove: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(RoamTheme.spacing.md),
    ) {
        RoamImage(
            path = image.absolutePath,
            contentDescription = image.caption.ifBlank { "Photograph" },
            modifier = Modifier.size(84.dp).clip(RoamTheme.shapes.md),
        )
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(RoamTheme.spacing.xs)) {
            RoamTextField(
                value = image.caption,
                onValueChange = onCaptionChange,
                placeholder = "Add a caption",
                singleLine = false,
                maxLines = 2,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(RoamTheme.spacing.sm)) {
                if (!isFirst) RoamButton("Up", onMoveUp, style = RoamButtonStyle.Quiet)
                if (!isLast) RoamButton("Down", onMoveDown, style = RoamButtonStyle.Quiet)
                RoamButton("Remove", onRemove, style = RoamButtonStyle.Quiet)
            }
        }
    }
}
