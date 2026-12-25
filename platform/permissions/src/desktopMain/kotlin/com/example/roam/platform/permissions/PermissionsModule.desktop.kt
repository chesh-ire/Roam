package com.example.roam.platform.permissions

import org.koin.core.module.Module
import org.koin.dsl.module

actual val permissionsModule: Module = module {
    single<PermissionController> { DesktopPermissionController() }
}
