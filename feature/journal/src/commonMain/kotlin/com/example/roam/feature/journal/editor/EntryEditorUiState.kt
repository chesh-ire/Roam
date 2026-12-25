package com.example.roam.feature.journal.editor

import com.example.roam.core.domain.model.EntryType

data class EntryEditorUiState(
    val phase: Phase = Phase.Ready,
    val type: EntryType = EntryType.THOUGHT,
    /** False when the stored text cannot be read by this version of Roam. It is then left as it is. */
    val isBodyEditable: Boolean = true,
    val saveState: SaveState = SaveState.Idle,
    /** Set once the user is finished and everything is saved. */
    val result: EditorResult? = null,
) {
    enum class Phase { Loading, Ready, NotFound, Failed }
}

enum class SaveState {
    /** Nothing to save. */
    Idle,

    /** Changed, and waiting for a pause in typing. */
    Unsaved,
    Saving,
    Saved,

    /** Everything was erased from a saved entry. The last saved version is kept. */
    Empty,
    Failed,
}

/** @property entryId null if nothing was written, so there is no entry. */
data class EditorResult(val entryId: String?)
