package com.example.roam

import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import com.example.roam.di.initKoin
import com.example.roam.feature.journal.editor.EntrySaves
import kotlin.system.exitProcess
import kotlinx.coroutines.runBlocking

fun main() {
    val koin = initKoin().koin
    application(exitProcessOnExit = false) {
        Window(onCloseRequest = ::exitApplication, title = "Roam") {
            App()
        }
    }
    // Closing the window closes any open editor, which starts a last save.
    runBlocking { koin.get<EntrySaves>().awaitAll() }
    exitProcess(0)
}
