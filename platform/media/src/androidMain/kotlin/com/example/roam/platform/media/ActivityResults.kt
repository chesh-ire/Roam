package com.example.roam.platform.media

import androidx.activity.result.contract.ActivityResultContract
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** No activity is attached, so the picker cannot be shown. */
class NoActivityException : IllegalStateException("No foreground activity to launch media selection")

/**
 * Launches an activity-result [contract] from the current activity and suspends until it returns.
 * Registers directly with the activity's result registry (not the lifecycle-scoped API) so it can be
 * called on demand from a coroutine, and unregisters as soon as the result arrives.
 *
 * The activity may be recreated while the other app is in front, for instance by rotating the
 * device to take a photo. The result then goes to the new activity, which restores what was launched
 * by [key], so the same key is registered there too.
 */
internal suspend fun <I, O> awaitResult(
    key: String,
    contract: ActivityResultContract<I, O>,
    input: I,
): O = withContext(Dispatchers.Main.immediate) {
    var activity = MediaHost.activity ?: throw NoActivityException()
    val result = CompletableDeferred<O>()
    var launcher = activity.activityResultRegistry.register(key, contract) { result.complete(it) }
    val recreation = launch {
        MediaHost.activities.collect { current ->
            if (current != null && current !== activity) {
                activity = current
                // Delivers at once if the result is already there.
                launcher = current.activityResultRegistry.register(key, contract) { result.complete(it) }
            }
        }
    }
    try {
        launcher.launch(input)
        result.await()
    } finally {
        recreation.cancel()
        launcher.unregister()
    }
}

/** A unique, stable-per-call key for the activity result registry. */
internal fun registryKey(prefix: String): String = "$prefix-${kotlin.uuid.Uuid.random()}"
