package com.example.roam.core.data.repository

import com.example.roam.core.database.RoamDatabase
import com.example.roam.core.domain.repository.SearchHistoryRepository
import kotlin.coroutines.CoroutineContext
import kotlin.time.Clock
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

private const val HISTORY_LIMIT = 10L

internal class SqlSearchHistoryRepository(
    database: RoamDatabase,
    private val context: CoroutineContext,
    private val clock: Clock,
) : SearchHistoryRepository {
    private val queries = database.searchQueryQueries

    override fun observeRecent(): Flow<List<String>> =
        queries.selectRecent(HISTORY_LIMIT).observeList(context) { it }

    override suspend fun record(query: String) {
        withContext(context) {
            queries.transaction {
                queries.record(query, clock.now().toEpochMilliseconds())
                queries.trim(HISTORY_LIMIT)
            }
        }
    }

    override suspend fun clear() {
        withContext(context) { queries.clear() }
    }
}
