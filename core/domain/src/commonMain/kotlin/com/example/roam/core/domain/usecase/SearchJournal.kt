package com.example.roam.core.domain.usecase

import com.example.roam.core.domain.model.JournalEntry
import com.example.roam.core.domain.repository.JournalEntryRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

/** Runs a filtered journal search. An inactive criteria (no query, no filters) matches nothing. */
class SearchJournal(private val entries: JournalEntryRepository) {
    operator fun invoke(criteria: SearchCriteria): Flow<List<JournalEntry>> =
        if (!criteria.isActive) flowOf(emptyList()) else entries.searchFiltered(criteria)
}
