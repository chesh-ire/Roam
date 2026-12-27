package com.example.roam.core.domain.repository

import kotlinx.coroutines.flow.Flow

/** Stores the user's recent search terms locally. Never stores entry content. */
interface SearchHistoryRepository {
    /** The most recent queries, newest first. */
    fun observeRecent(): Flow<List<String>>

    /** Records a query, moving it to the top and keeping only a small number of recents. */
    suspend fun record(query: String)

    suspend fun clear()
}
