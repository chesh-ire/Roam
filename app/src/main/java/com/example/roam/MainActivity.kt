package com.example.roam

import android.os.Bundle
import androidx.activity.ComponentActivity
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
            App()
        }
    }

    override fun onDestroy() {
        if (MediaHost.activity === this) MediaHost.activity = null
        super.onDestroy()
    }
}
