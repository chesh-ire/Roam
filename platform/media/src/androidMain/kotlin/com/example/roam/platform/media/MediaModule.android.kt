package com.example.roam.platform.media

import org.koin.android.ext.koin.androidContext
import org.koin.core.module.Module
import org.koin.dsl.module

actual val mediaModule: Module = module {
    single<ImagePicker> { AndroidImagePicker(androidContext()) }
    single<CameraCapture> { AndroidCameraCapture(androidContext()) }
}
