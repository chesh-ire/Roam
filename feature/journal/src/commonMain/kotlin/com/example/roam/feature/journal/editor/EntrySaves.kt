package com.example.roam.feature.journal.editor

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.job
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.launch

/**
 * Runs saves to completion even when the editor that started them has already closed.
 *
 * @param scope where saves run. The default outlives any one editor; tests pass a scope tied to
 * their scheduler.
 */
class EntrySaves(
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate),
) {
    internal fun launch(save: suspend () -> Unit) {
        scope.launch { save() }
    }

    /** Waits for saves in progress. For use before the process exits. */
    suspend fun awaitAll() = scope.coroutineContext.job.children.toList().joinAll()
}
