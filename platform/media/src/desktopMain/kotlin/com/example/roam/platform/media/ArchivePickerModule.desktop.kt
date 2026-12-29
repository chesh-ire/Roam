package com.example.roam.platform.media

import org.koin.core.module.Module
import org.koin.dsl.module

actual val archivePickerModule: Module = module {
    single<ArchivePicker> { DesktopArchivePicker() }
}
