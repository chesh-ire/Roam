package com.example.roam.core.domain.usecase

import com.example.roam.core.domain.DomainError
import com.example.roam.core.domain.DomainResult
import com.example.roam.core.domain.repository.JournalEntryRepository
import kotlin.time.Clock

/** Soft-deletes an entry: it disappears from every list, but its data is kept. */
class DeleteEntry(
    private val entries: JournalEntryRepository,
    private val clock: Clock = Clock.System,
) {
    suspend operator fun invoke(id: String): DomainResult<Unit> {
        if (entries.getById(id) == null) return DomainResult.Failure(DomainError.EntryNotFound)
        entries.softDelete(id, deletedAt = clock.now().toEpochMilliseconds())
        return DomainResult.Success(Unit)
    }
}
