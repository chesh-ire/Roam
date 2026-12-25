package com.example.roam.platform.media

import org.koin.core.module.Module

/** Binds [ImagePicker] and [CameraCapture] to the platform implementations. */
expect val mediaModule: Module
