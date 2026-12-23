package com.example.roam.core.data

import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.native.NativeSqliteDriver
import com.example.roam.core.database.RoamDatabase
import kotlin.uuid.Uuid

// In-memory databases are shared by name, so each test needs its own.
actual fun createInMemoryDriver(): SqlDriver = NativeSqliteDriver(
    schema = RoamDatabase.Schema,
    name = "test-${Uuid.random()}",
    onConfiguration = { config ->
        config.copy(
            inMemory = true,
            extendedConfig = config.extendedConfig.copy(foreignKeyConstraints = true),
        )
    },
)
