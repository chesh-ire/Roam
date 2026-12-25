package com.example.roam.platform.media

import androidx.activity.ComponentActivity
import androidx.activity.result.ActivityResultCallback
import androidx.activity.result.contract.ActivityResultContract
import kotlin.coroutines.resume
import kotlinx.coroutines.suspendCancellableCoroutine

/** No activity is attached, so the picker cannot be shown. */
class NoActivityException : IllegalStateException("No foreground activity to launch media selection")

/**
 * Launches an activity-result [contract] and suspends until it returns. Registers directly with the
 * activity's result registry (not the lifecycle-scoped API) so it can be called on demand from a
 * coroutine, and unregisters as soon as the result arrives.
 */
internal suspend fun <I, O> ComponentActivity.awaitResult(
    key: String,
    contract: ActivityResultContract<I, O>,
    input: I,
): O = suspendCancellableCoroutine { continuation ->
    var launcher: androidx.activity.result.ActivityResultLauncher<I>? = null
    launcher = activityResultRegistry.register(key, contract, ActivityResultCallback { output ->
        launcher?.unregister()
        if (continuation.isActive) continuation.resume(output)
    })
    continuation.invokeOnCancellation { launcher.unregister() }
    launcher.launch(input)
}

/** A unique, stable-per-call key for the activity result registry. */
internal fun registryKey(prefix: String): String = "$prefix-${kotlin.uuid.Uuid.random()}"
