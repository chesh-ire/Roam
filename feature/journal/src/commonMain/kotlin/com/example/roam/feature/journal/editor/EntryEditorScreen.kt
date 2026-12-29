package com.example.roam.feature.journal.editor

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.roam.core.designsystem.component.MessageScreen
import com.example.roam.core.designsystem.component.RoamButton
import com.example.roam.core.designsystem.component.RoamButtonStyle
import com.example.roam.core.designsystem.component.RoamDivider
import com.example.roam.core.designsystem.component.RoamDividerStyle
import com.example.roam.core.designsystem.theme.RoamTheme
import com.example.roam.core.domain.model.EntryType
import com.example.roam.feature.journal.attachment.AttachmentsEditorUi
import com.example.roam.feature.journal.attachment.AttachmentsState
import com.example.roam.feature.journal.editor.EntryEditorUiState.Phase
import com.example.roam.core.domain.model.label
import com.example.roam.feature.journal.richtext.RichTextDraft
import com.example.roam.feature.journal.richtext.RichTextField
import com.example.roam.feature.journal.richtext.RichTextToolbar
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

internal val PageWidth = 680.dp

/**
 * @param entryId the entry to edit, or null to write a new one.
 * @param onDone called when the user is finished, with the saved entry or null if nothing was written.
 */
@Composable
fun EntryEditorScreen(
    entryId: String?,
    onDone: (String?) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: EntryEditorViewModel = koinViewModel { parametersOf(entryId) },
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val attachments by viewModel.attachments.collectAsStateWithLifecycle()
    val tags by viewModel.tags.collectAsStateWithLifecycle()
    val collections by viewModel.collections.collectAsStateWithLifecycle()

    LaunchedEffect(uiState.result) { uiState.result?.let { onDone(it.entryId) } }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { viewModel.flush() }

    when (uiState.phase) {
        Phase.Loading -> Unit
        Phase.NotFound -> MessageScreen("Not found", "This entry is no longer in your journal.", modifier)
        Phase.Failed -> MessageScreen("Not opened", "This entry couldn't be read. Go back and try again.", modifier)
        Phase.Ready -> EntryEditor(
            uiState = uiState,
            title = viewModel.title,
            body = viewModel.body,
            attachments = attachments,
            isCameraAvailable = viewModel.isCameraAvailable,
            onTitleChange = viewModel::onTitleChange,
            onBodyChange = viewModel::onBodyChange,
            onTypeChange = viewModel::onTypeChange,
            onAddPhotos = viewModel::onAddPhotos,
            onCapture = viewModel::onCapturePhoto,
            onCaptionChange = viewModel::onCaptionChange,
            onMovePhoto = viewModel::onMovePhoto,
            onRemovePhoto = viewModel::onRemovePhoto,
            collections = collections,
            collectionId = viewModel.collectionId,
            tags = tags,
            onCollectionChange = viewModel::onCollectionChange,
            onAddTag = viewModel::onAddTag,
            onRemoveTag = viewModel::onRemoveTag,
            onDone = viewModel::done,
            modifier = modifier,
        )
    }
}

@Composable
internal fun EntryEditor(
    uiState: EntryEditorUiState,
    title: String,
    body: RichTextDraft,
    attachments: AttachmentsState,
    isCameraAvailable: Boolean,
    onTitleChange: (String) -> Unit,
    onBodyChange: (RichTextDraft) -> Unit,
    onTypeChange: (EntryType) -> Unit,
    onAddPhotos: () -> Unit,
    onCapture: () -> Unit,
    onCaptionChange: (String, String) -> Unit,
    onMovePhoto: (Int, Int) -> Unit,
    onRemovePhoto: (String) -> Unit,
    collections: List<com.example.roam.core.domain.model.Collection>,
    collectionId: String?,
    tags: List<com.example.roam.feature.journal.tag.TagChip>,
    onCollectionChange: (String?) -> Unit,
    onAddTag: (String) -> Unit,
    onRemoveTag: (String) -> Unit,
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = RoamTheme.spacing
    val bodyFocus = remember { FocusRequester() }
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(RoamTheme.colors.background)
            .windowInsetsPadding(WindowInsets.safeDrawing), // includes the keyboard
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(
            modifier = Modifier.widthIn(max = PageWidth).fillMaxWidth().padding(start = spacing.lg, end = spacing.md),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SaveStatus(uiState.saveState, Modifier.weight(1f))
            RoamButton("Done", onClick = onDone, style = RoamButtonStyle.Quiet)
        }
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .widthIn(max = PageWidth)
                .fillMaxWidth()
                .padding(horizontal = spacing.lg, vertical = spacing.md),
            verticalArrangement = Arrangement.spacedBy(spacing.md),
        ) {
            TypePicker(uiState.type, onTypeChange)
            TitleField(title, onTitleChange, onNext = { if (uiState.isBodyEditable) bodyFocus.requestFocus() })
            RoamDivider(style = RoamDividerStyle.Stitched)
            if (uiState.isBodyEditable) {
                RichTextField(
                    draft = body,
                    onDraftChange = onBodyChange,
                    placeholder = "Begin with a thought.",
                    label = "Entry text",
                    modifier = Modifier.fillMaxWidth().heightIn(min = 240.dp).focusRequester(bodyFocus),
                )
            } else {
                UnreadableText("It can't be edited here, and will be kept as it is.")
            }
            AttachmentsEditorUi(
                state = attachments,
                isCameraAvailable = isCameraAvailable,
                onAddPhotos = onAddPhotos,
                onCapture = onCapture,
                onCaptionChange = onCaptionChange,
                onMove = onMovePhoto,
                onRemove = onRemovePhoto,
            )
            OrganizeEditorUi(
                collections = collections,
                collectionId = collectionId,
                tags = tags,
                onCollectionChange = onCollectionChange,
                onAddTag = onAddTag,
                onRemoveTag = onRemoveTag,
            )
        }
        if (uiState.isBodyEditable) {
            // Keep the formatting controls aligned with the capped editing column rather than
            // letting them span a wide desktop window.
            Column(Modifier.widthIn(max = PageWidth).fillMaxWidth()) {
                RoamDivider()
                RichTextToolbar(body, onBodyChange, Modifier.padding(spacing.xs))
            }
        }
    }
}

@Composable
internal fun UnreadableText(consequence: String) {
    Text(
        text = "This version of Roam can't read this entry's text. $consequence",
        style = RoamTheme.typography.body,
        color = RoamTheme.colors.textSecondary,
    )
}

@Composable
private fun TitleField(title: String, onTitleChange: (String) -> Unit, onNext: () -> Unit) {
    val style = RoamTheme.typography.display
    BasicTextField(
        value = title,
        // Titles wrap but have no line breaks: Enter moves on to the text.
        onValueChange = { if (it == title + "\n") onNext() else onTitleChange(it) },
        modifier = Modifier.fillMaxWidth().semantics { contentDescription = "Title" },
        textStyle = style.copy(color = RoamTheme.colors.textPrimary),
        cursorBrush = SolidColor(RoamTheme.colors.secondary),
        keyboardOptions = KeyboardOptions(
            capitalization = KeyboardCapitalization.Sentences,
            imeAction = ImeAction.Next,
        ),
        decorationBox = { innerTextField ->
            Box {
                if (title.isEmpty()) Text("Untitled", style = style, color = RoamTheme.colors.textDisabled)
                innerTextField()
            }
        },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TypePicker(selected: EntryType, onSelect: (EntryType) -> Unit) {
    // Photo entries need attachments, which come later; an existing one still shows its type.
    val types = EntryType.entries.filter { it != EntryType.PHOTO || it == selected }
    FlowRow(
        modifier = Modifier.selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(RoamTheme.spacing.lg),
    ) {
        for (type in types) {
            val isSelected = type == selected
            Column(
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .selectable(isSelected, role = Role.RadioButton, onClick = { onSelect(type) }),
                verticalArrangement = Arrangement.spacedBy(RoamTheme.spacing.xs, Alignment.CenterVertically),
            ) {
                Text(
                    text = type.label,
                    style = RoamTheme.typography.label,
                    color = if (isSelected) RoamTheme.colors.textPrimary else RoamTheme.colors.textSecondary,
                )
                Box(
                    Modifier
                        .size(width = RoamTheme.spacing.md, height = RoamTheme.borders.emphasis)
                        .background(if (isSelected) RoamTheme.colors.secondary else Color.Transparent),
                )
            }
        }
    }
}

@Composable
private fun SaveStatus(state: SaveState, modifier: Modifier) {
    val isProblem = state == SaveState.Failed || state == SaveState.Empty
    Text(
        text = when (state) {
            SaveState.Idle -> ""
            SaveState.Unsaved -> "Not saved yet"
            SaveState.Saving -> "Saving"
            SaveState.Saved -> "Saved"
            SaveState.Empty -> "An entry needs a title or text. Your last version is kept."
            SaveState.Failed -> "Couldn't save. Tap Done to try again."
        },
        modifier = modifier.semantics { if (isProblem) liveRegion = LiveRegionMode.Polite },
        style = RoamTheme.typography.caption,
        color = if (isProblem) RoamTheme.colors.error else RoamTheme.colors.textSecondary,
    )
}
