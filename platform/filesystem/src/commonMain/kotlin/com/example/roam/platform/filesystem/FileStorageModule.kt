package com.example.roam.platform.filesystem

import org.koin.core.module.Module

/** Binds [FileStorage] to the platform implementation. */
expect val fileStorageModule: Module
