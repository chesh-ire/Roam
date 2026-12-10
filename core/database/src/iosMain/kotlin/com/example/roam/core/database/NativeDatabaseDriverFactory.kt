package com.example.roam.core.database

import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.native.NativeSqliteDriver

class NativeDatabaseDriverFactory : DatabaseDriverFactory {
    override fun createDriver(schema: RoamSqlSchema): SqlDriver =
        NativeSqliteDriver(schema, DATABASE_FILE_NAME)
}
