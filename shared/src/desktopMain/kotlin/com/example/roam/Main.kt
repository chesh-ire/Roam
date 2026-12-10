package com.example.roam

import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import com.example.roam.di.initKoin

fun main() {
    initKoin()
    application {
        Window(onCloseRequest = ::exitApplication, title = "Roam") {
            App()
        }
    }
}
