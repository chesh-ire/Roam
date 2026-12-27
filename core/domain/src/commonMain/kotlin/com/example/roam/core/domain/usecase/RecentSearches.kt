package com.example.roam.core.domain.usecase

import com.example.roam.core.domain.repository.SearchHistoryRepository
import kotlinx.coroutines.flow.Flow

/** Observes recent search terms. */
class ObserveRecentSearches(private val history: SearchHistoryRepository) {
    operator fun invoke(): Flow<List<String>> = history.observeRecent()
}

/** Records a search term once the user commits to it. */
class RecordSearch(private val history: SearchHistoryRepository) {
    suspend operator fun invoke(query: String) {
        val trimmed = query.trim()
        if (trimmed.isNotEmpty()) history.record(trimmed)
    }
}

/** Clears the local search history. */
class ClearSearchHistory(private val history: SearchHistoryRepository) {
    suspend operator fun invoke() = history.clear()
}
