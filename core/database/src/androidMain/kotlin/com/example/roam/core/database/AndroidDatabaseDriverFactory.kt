package com.example.roam.core.database

import android.content.Context
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.android.AndroidSqliteDriver

class AndroidDatabaseDriverFactory(private val context: Context) : DatabaseDriverFactory {
    override fun createDriver(schema: RoamSqlSchema): SqlDriver =
        AndroidSqliteDriver(schema, context, DATABASE_FILE_NAME)
}
