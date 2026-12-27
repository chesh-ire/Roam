package com.example.roam.platform.filesystem

import org.koin.android.ext.koin.androidContext
import org.koin.core.module.Module
import org.koin.dsl.module

actual val documentExporterModule: Module = module {
    single<DocumentExporter> { AndroidDocumentExporter(androidContext()) }
}
