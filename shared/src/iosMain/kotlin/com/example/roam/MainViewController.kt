package com.example.roam

import androidx.compose.ui.window.ComposeUIViewController
import com.example.roam.di.initKoin
import org.koin.mp.KoinPlatform
import platform.UIKit.UIViewController

fun MainViewController(): UIViewController {
    // Swift may create the controller more than once; Koin must only start once.
    if (KoinPlatform.getKoinOrNull() == null) initKoin()
    return ComposeUIViewController { App() }
}
