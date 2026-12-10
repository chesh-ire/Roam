package com.example.roam.core.database

import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.native.NativeSqliteDriver

/**
 * Stores the database in `Library/Application Support/databases` inside the app container
 * (SQLiter's default): private to the app, backed up, and never shown in the Files app.
 */
class NativeDatabaseDriverFactory : DatabaseDriverFactory {
    override fun createDriver(schema: RoamSqlSchema): SqlDriver =
        NativeSqliteDriver(
            schema = schema,
            name = DATABASE_FILE_NAME,
            onConfiguration = { config ->
                config.copy(extendedConfig = config.extendedConfig.copy(foreignKeyConstraints = true))
            },
        )
}
