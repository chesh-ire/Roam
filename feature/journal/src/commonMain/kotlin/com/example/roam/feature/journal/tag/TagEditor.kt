package com.example.roam.feature.journal.tag

import com.example.roam.core.domain.DomainResult
import com.example.roam.core.domain.model.Tag
import com.example.roam.core.domain.repository.TagRepository
import com.example.roam.core.domain.usecase.AddTagToEntry
import com.example.roam.core.domain.usecase.RemoveTagFromEntry
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update

/** One tag on the entry being edited. [persisted] is true once it has a link in the database. */
data class TagChip(val name: String, val normalized: String, val id: String?, val persisted: Boolean)

/**
 * Holds the tags being edited for one entry. Normalizes names so "Slow Travel" and "slow  travel"
 * are the same tag, and never lets a duplicate onto the entry. Changes are written once the entry
 * exists, through the existing tag use cases.
 */
class TagEditor(
    private val addTag: AddTagToEntry,
    private val removeTag: RemoveTagFromEntry,
    private val tags: TagRepository,
) {
    private val _state = MutableStateFlow<List<TagChip>>(emptyList())
    val state: StateFlow<List<TagChip>> = _state.asStateFlow()

    suspend fun load(entryId: String) {
        _state.value = tags.observeForEntry(entryId).first()
            .map { TagChip(it.name, it.normalizedName, it.id, persisted = true) }
    }

    /** Adds a tag by name. A blank name, or one already on the entry, is ignored. */
    fun add(name: String) {
        val normalized = Tag.normalize(name)
        if (normalized.isEmpty() || _state.value.any { it.normalized == normalized }) return
        _state.update { it + TagChip(Tag.displayName(name), normalized, id = null, persisted = false) }
    }

    fun remove(normalized: String) = _state.update { it.filterNot { chip -> chip.normalized == normalized } }

    /**
     * Applies the editor's tags to [entryId]: adds the new ones and removes those taken off. Tags the
     * user adds or removes meanwhile are left for the next save.
     */
    suspend fun persist(entryId: String) {
        val stored = tags.observeForEntry(entryId).first()
        val current = _state.value
        val saved = stored.associateByTo(mutableMapOf()) { it.normalizedName }
        current.filterNot { it.normalized in saved }.forEach { chip ->
            (addTag(entryId, chip.name) as? DomainResult.Success)?.let { saved[chip.normalized] = it.value }
        }
        stored.filter { row -> current.none { it.normalized == row.normalizedName } }
            .forEach { removeTag(entryId, it.id) }
        _state.update { chips ->
            chips.map { chip ->
                // A new tag may have matched an existing one that is written differently.
                saved[chip.normalized]?.let { TagChip(it.name, it.normalizedName, it.id, persisted = true) } ?: chip
            }
        }
    }
}
