package com.example.roam.platform.media

import org.koin.core.module.Module
import org.koin.dsl.module

actual val mediaModule: Module = module {
    single<ImagePicker> { DesktopImagePicker() }
    single<CameraCapture> { DesktopCameraCapture() }
}
