package com.example.roam.core.domain.usecase

import com.example.roam.core.domain.DomainError
import com.example.roam.core.domain.DomainResult
import com.example.roam.core.domain.model.EntryTag
import com.example.roam.core.domain.repository.JournalEntryRepository
import com.example.roam.core.domain.repository.TagRepository

/** Removes a tag from one entry. The tag itself stays available for others. */
class RemoveTagFromEntry(
    private val entries: JournalEntryRepository,
    private val tags: TagRepository,
) {
    suspend operator fun invoke(entryId: String, tagId: String): DomainResult<Unit> {
        if (entries.getById(entryId) == null) return DomainResult.Failure(DomainError.EntryNotFound)
        tags.removeFromEntry(EntryTag(entryId = entryId, tagId = tagId))
        return DomainResult.Success(Unit)
    }
}
