package com.example.roam

import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import com.example.roam.di.initKoin
import com.example.roam.feature.journal.editor.EntrySaves
import kotlin.system.exitProcess
import kotlinx.coroutines.runBlocking
import org.jetbrains.skia.Image

fun main() {
    val koin = initKoin().koin
    val icon = BitmapPainter(
        Thread.currentThread().contextClassLoader.getResourceAsStream("roam-icon.png")!!
            .use { Image.makeFromEncoded(it.readBytes()) }.toComposeImageBitmap(),
    )
    application(exitProcessOnExit = false) {
        Window(onCloseRequest = ::exitApplication, title = "Roam", icon = icon) {
            App()
        }
    }
    // Closing the window closes any open editor, which starts a last save.
    runBlocking { koin.get<EntrySaves>().awaitAll() }
    exitProcess(0)
}
