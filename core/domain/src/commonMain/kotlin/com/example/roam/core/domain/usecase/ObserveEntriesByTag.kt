package com.example.roam.core.domain.usecase

import com.example.roam.core.domain.model.JournalEntry
import com.example.roam.core.domain.repository.JournalEntryRepository
import kotlinx.coroutines.flow.Flow

/** Entries carrying a given tag, newest first. */
class ObserveEntriesByTag(private val entries: JournalEntryRepository) {
    operator fun invoke(tagId: String): Flow<List<JournalEntry>> = entries.observeByTag(tagId)
}
