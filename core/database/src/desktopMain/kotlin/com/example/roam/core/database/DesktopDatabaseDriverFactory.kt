package com.example.roam.core.database

import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import java.io.File
import java.util.Properties

class DesktopDatabaseDriverFactory(
    private val directory: File,
) : DatabaseDriverFactory {
    override fun createDriver(schema: RoamSqlSchema): SqlDriver {
        directory.mkdirs()
        val url = "jdbc:sqlite:${File(directory, DATABASE_FILE_NAME).absolutePath}"
        return JdbcSqliteDriver(url, Properties(), schema)
    }
}
