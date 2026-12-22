package com.example.roam.core.domain.usecase

import com.example.roam.core.domain.model.JournalEntry
import com.example.roam.core.domain.repository.JournalEntryRepository
import kotlinx.coroutines.flow.Flow

/** Live entries, pinned first and then newest first: all of them, or those in one collection. */
class ObserveEntries(private val entries: JournalEntryRepository) {
    operator fun invoke(collectionId: String? = null): Flow<List<JournalEntry>> =
        if (collectionId == null) entries.observeAll() else entries.observeByCollection(collectionId)
}
