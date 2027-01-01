package com.example.roam.platform.media

import androidx.activity.ComponentActivity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Holds the foreground [ComponentActivity] the pickers launch from. The app sets it from
 * `MainActivity` and clears it when that activity is destroyed, so no activity is leaked.
 */
object MediaHost {
    private val current = MutableStateFlow<ComponentActivity?>(null)

    /** Follows the activity as it is recreated, e.g. when the device rotates. */
    internal val activities: StateFlow<ComponentActivity?> = current.asStateFlow()

    var activity: ComponentActivity?
        get() = current.value
        set(value) {
            current.value = value
        }
}
