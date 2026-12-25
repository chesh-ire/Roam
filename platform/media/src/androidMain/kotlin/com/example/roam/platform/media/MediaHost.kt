package com.example.roam.platform.media

import androidx.activity.ComponentActivity

/**
 * Holds the foreground [ComponentActivity] the pickers launch from. The app sets it from
 * `MainActivity` and clears it when that activity is destroyed, so no activity is leaked.
 */
object MediaHost {
    @Volatile
    var activity: ComponentActivity? = null
}
