package com.example.roam.feature.collections.tags

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.roam.core.common.LoadState
import com.example.roam.core.common.asLoadState
import com.example.roam.core.domain.DomainError
import com.example.roam.core.domain.DomainResult
import com.example.roam.core.domain.usecase.CreateTag
import com.example.roam.core.domain.usecase.DeleteTag
import com.example.roam.core.domain.usecase.ObserveTags
import com.example.roam.core.domain.usecase.RenameTag
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class TagItem(val id: String, val name: String)

data class TagsUiState(
    val tags: LoadState<List<TagItem>> = LoadState.Loading,
    val error: String? = null,
)

class TagsViewModel(
    observeTags: ObserveTags,
    private val createTag: CreateTag,
    private val renameTag: RenameTag,
    private val deleteTag: DeleteTag,
) : ViewModel() {
    private val errors = MutableStateFlow<String?>(null)

    val uiState: StateFlow<TagsUiState> = combine(
        observeTags().map { tags -> tags.map { TagItem(it.id, it.name) } }.asLoadState(),
        errors,
    ) { tags, error -> TagsUiState(tags, error) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TagsUiState())

    // onDone is called only on success, so that a dialog stays open to show what was wrong.
    fun create(name: String, onDone: () -> Unit = {}) = run(createMessage, onDone) { createTag(name) }
    fun rename(id: String, name: String, onDone: () -> Unit = {}) = run(renameMessage, onDone) { renameTag(id, name) }
    fun delete(id: String, onDone: () -> Unit = {}) = run({ "The tag couldn't be deleted. Try again." }, onDone) {
        DomainResult.Success(deleteTag(id))
    }

    /** Forgets the last error, so that the next dialog does not open with it. */
    fun clearError() {
        errors.value = null
    }

    private fun run(onError: (DomainError?) -> String, onDone: () -> Unit, block: suspend () -> DomainResult<*>) {
        errors.value = null
        viewModelScope.launch {
            val result = try {
                block()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                null
            }
            if (result is DomainResult.Success) onDone() else errors.value = onError((result as? DomainResult.Failure)?.error)
        }
    }

    private val createMessage = { error: DomainError? ->
        if (error == DomainError.BlankName) "A tag needs a name." else "The tag couldn't be created."
    }
    private val renameMessage = { error: DomainError? ->
        when (error) {
            DomainError.BlankName -> "A tag needs a name."
            DomainError.DuplicateName -> "A tag with that name already exists."
            else -> "The tag couldn't be renamed."
        }
    }
}
