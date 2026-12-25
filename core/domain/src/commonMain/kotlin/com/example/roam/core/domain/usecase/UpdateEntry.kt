package com.example.roam.core.domain.usecase

import com.example.roam.core.domain.DomainError
import com.example.roam.core.domain.DomainResult
import com.example.roam.core.domain.model.JournalEntry
import com.example.roam.core.domain.repository.AttachmentRepository
import com.example.roam.core.domain.repository.CollectionRepository
import com.example.roam.core.domain.repository.JournalEntryRepository
import kotlin.time.Clock

/**
 * Saves an edited copy of an entry. Timestamps on the copy are ignored: creation time is kept,
 * update time is now, and only [DeleteEntry] deletes.
 */
class UpdateEntry(
    private val entries: JournalEntryRepository,
    private val attachments: AttachmentRepository,
    private val collections: CollectionRepository,
    private val clock: Clock = Clock.System,
) {
    suspend operator fun invoke(entry: JournalEntry): DomainResult<JournalEntry> {
        val stored = entries.getById(entry.id) ?: return DomainResult.Failure(DomainError.EntryNotFound)

        val edited = entry.copy(
            createdAt = stored.createdAt,
            updatedAt = clock.now().toEpochMilliseconds(),
            deletedAt = stored.deletedAt,
        )
        val hasAttachments = attachments.getForEntry(entry.id).isNotEmpty()
        val updated = when (val result = edited.validated(hasAttachments, storedContent = stored.content)) {
            is DomainResult.Failure -> return result
            is DomainResult.Success -> result.value
        }
        if (updated.collectionId != null && collections.getById(updated.collectionId) == null) {
            return DomainResult.Failure(DomainError.CollectionNotFound)
        }
        entries.update(updated)
        return DomainResult.Success(updated)
    }
}
