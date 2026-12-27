package com.example.roam.core.data

import com.example.roam.core.data.repository.SqlSearchHistoryRepository
import com.example.roam.core.database.RoamDatabase
import kotlin.coroutines.ContinuationInterceptor
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Instant
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest

class SearchHistoryTest {
    @Test
    fun `records recents newest first then dedupes and limits to ten and clears`() = runTest {
        val driver = createInMemoryDriver()
        try {
            var now = 0L
            val clock = object : Clock { override fun now() = Instant.fromEpochMilliseconds(now) }
            val history = SqlSearchHistoryRepository(
                RoamDatabase(driver), coroutineContext[ContinuationInterceptor]!!, clock,
            )

            now = 1; history.record("tide")
            now = 2; history.record("harbour")
            now = 3; history.record("tide") // re-recording moves it to the top, no duplicate
            assertEquals(listOf("tide", "harbour"), history.observeRecent().first())

            repeat(12) { now = 10L + it; history.record("q$it") }
            val recent = history.observeRecent().first()
            assertEquals(10, recent.size) // limited
            assertTrue("q11" in recent && "q0" !in recent) // oldest trimmed

            history.clear()
            assertTrue(history.observeRecent().first().isEmpty())
        } finally {
            driver.close()
        }
    }
}
