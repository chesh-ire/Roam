package com.example.roam.core.domain.usecase

import com.example.roam.core.domain.DomainError
import com.example.roam.core.domain.DomainResult
import com.example.roam.core.domain.repository.CollectionRepository
import com.example.roam.core.domain.repository.JournalEntryRepository
import kotlin.time.Clock

/**
 * Puts an entry in a collection, moves it to another, or removes it from one when [collectionId]
 * is null. Membership is always optional.
 */
class AssignEntryToCollection(
    private val entries: JournalEntryRepository,
    private val collections: CollectionRepository,
    private val clock: Clock = Clock.System,
) {
    suspend operator fun invoke(entryId: String, collectionId: String?): DomainResult<Unit> {
        val entry = entries.getById(entryId) ?: return DomainResult.Failure(DomainError.EntryNotFound)
        if (collectionId != null && collections.getById(collectionId) == null) {
            return DomainResult.Failure(DomainError.CollectionNotFound)
        }
        if (entry.collectionId == collectionId) return DomainResult.Success(Unit)
        entries.update(entry.copy(collectionId = collectionId, updatedAt = clock.now().toEpochMilliseconds()))
        return DomainResult.Success(Unit)
    }
}
