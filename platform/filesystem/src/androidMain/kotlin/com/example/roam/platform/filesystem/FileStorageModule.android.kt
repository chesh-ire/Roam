package com.example.roam.platform.filesystem

import org.koin.android.ext.koin.androidContext
import org.koin.core.module.Module
import org.koin.dsl.module

actual val fileStorageModule: Module = module {
    single<FileStorage> { AndroidFileStorage(androidContext()) }
}
