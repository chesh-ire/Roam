package com.example.roam

import androidx.compose.ui.window.ComposeUIViewController
import com.example.roam.di.initKoin
import org.koin.mp.KoinPlatform
import platform.UIKit.UIUserInterfaceStyle
import platform.UIKit.UIViewController

fun MainViewController(): UIViewController {
    // Swift may create the controller more than once; Koin must only start once.
    if (KoinPlatform.getKoinOrNull() == null) initKoin()
    lateinit var controller: UIViewController
    controller = ComposeUIViewController {
        App(
            onThemeChanged = { isDark, isChosen ->
                // Keeps the status bar legible when the theme chosen in Settings is not the system's.
                controller.overrideUserInterfaceStyle = when {
                    !isChosen -> UIUserInterfaceStyle.UIUserInterfaceStyleUnspecified
                    isDark -> UIUserInterfaceStyle.UIUserInterfaceStyleDark
                    else -> UIUserInterfaceStyle.UIUserInterfaceStyleLight
                }
            },
        )
    }
    return controller
}
