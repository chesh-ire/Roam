package com.example.roam.core.domain.usecase

import com.example.roam.core.domain.model.JournalEntry
import com.example.roam.core.domain.repository.JournalEntryRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

/** Entries matching a query. A blank query matches nothing rather than everything. */
class SearchEntries(private val entries: JournalEntryRepository) {
    operator fun invoke(query: String): Flow<List<JournalEntry>> {
        val trimmed = query.trim()
        return if (trimmed.isEmpty()) flowOf(emptyList()) else entries.search(trimmed)
    }
}
