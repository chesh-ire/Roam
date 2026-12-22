package com.example.roam.core.domain.usecase

import com.example.roam.core.domain.DomainError
import com.example.roam.core.domain.DomainResult
import com.example.roam.core.domain.model.EntryTag
import com.example.roam.core.domain.model.IdGenerator
import com.example.roam.core.domain.model.Tag
import com.example.roam.core.domain.repository.JournalEntryRepository
import com.example.roam.core.domain.repository.TagRepository

/**
 * Tags an entry by name, reusing an existing tag that differs only in case or whitespace.
 * Adding a tag the entry already has succeeds without effect.
 */
class AddTagToEntry(
    private val entries: JournalEntryRepository,
    private val tags: TagRepository,
    private val ids: IdGenerator = IdGenerator.Uuids,
) {
    suspend operator fun invoke(entryId: String, tagName: String): DomainResult<Tag> {
        if (tagName.isBlank()) return DomainResult.Failure(DomainError.BlankName)
        if (entries.getById(entryId) == null) return DomainResult.Failure(DomainError.EntryNotFound)

        val tag = tags.getOrCreate(
            Tag(id = ids.newId(), name = Tag.displayName(tagName), normalizedName = Tag.normalize(tagName)),
        )
        tags.addToEntry(EntryTag(entryId = entryId, tagId = tag.id))
        return DomainResult.Success(tag)
    }
}
