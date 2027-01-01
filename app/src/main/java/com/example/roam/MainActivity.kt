package com.example.roam

import android.graphics.Color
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
            App(onDarkThemeChanged = ::matchSystemBars)
        }
    }

    /** The theme chosen in Settings can differ from the system's, which the bar icons follow by default. */
    private fun matchSystemBars(darkTheme: Boolean) = enableEdgeToEdge(
        statusBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { darkTheme },
        navigationBarStyle = SystemBarStyle.auto(LightScrim, DarkScrim) { darkTheme },
    )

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
