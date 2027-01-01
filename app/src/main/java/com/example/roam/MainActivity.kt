package com.example.roam

import android.app.UiModeManager
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.roam.platform.media.MediaHost

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // The media pickers launch from the foreground activity.
        MediaHost.activity = this
        enableEdgeToEdge()
        setContent {
            App(onThemeChanged = ::matchTheme)
        }
    }

    /**
     * The theme chosen in Settings can differ from the system's, which the bar icons and the window
     * follow by default. Android 12 and higher also remember it, so that the next launch opens in it.
     */
    private fun matchTheme(isDark: Boolean, isChosen: Boolean) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { isDark },
            navigationBarStyle = SystemBarStyle.auto(LightScrim, DarkScrim) { isDark },
        )
        window.setBackgroundDrawableResource(if (isDark) R.color.night else R.color.paper)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            getSystemService(UiModeManager::class.java).setApplicationNightMode(
                when {
                    !isChosen -> UiModeManager.MODE_NIGHT_AUTO // follows the system
                    isDark -> UiModeManager.MODE_NIGHT_YES
                    else -> UiModeManager.MODE_NIGHT_NO
                },
            )
        }
    }

    override fun onDestroy() {
        if (MediaHost.activity === this) MediaHost.activity = null
        super.onDestroy()
    }

    private companion object {
        // The defaults of enableEdgeToEdge, for button navigation on older versions.
        val LightScrim = Color.argb(0xe6, 0xFF, 0xFF, 0xFF)
        val DarkScrim = Color.argb(0x80, 0x1b, 0x1b, 0x1b)
    }
}
