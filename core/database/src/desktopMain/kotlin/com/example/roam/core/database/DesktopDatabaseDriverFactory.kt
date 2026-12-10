package com.example.roam.core.database

import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import java.io.File
import java.util.Properties

/** Stores the database as [DATABASE_FILE_NAME] in [directory], creating the directory if needed. */
class DesktopDatabaseDriverFactory(
    private val directory: File = defaultDataDirectory(),
) : DatabaseDriverFactory {
    override fun createDriver(schema: RoamSqlSchema): SqlDriver {
        directory.mkdirs()
        val url = "jdbc:sqlite:${File(directory, DATABASE_FILE_NAME).absolutePath}"
        // The JDBC driver creates or migrates the schema using PRAGMA user_version.
        return JdbcSqliteDriver(url, Properties().apply { put("foreign_keys", "true") }, schema)
    }

    companion object {
        /** The per-user application data directory for each desktop OS. */
        fun defaultDataDirectory(): File {
            val home = System.getProperty("user.home")
            val os = System.getProperty("os.name").lowercase()
            return when {
                "mac" in os -> File(home, "Library/Application Support/Roam")
                "win" in os -> File(System.getenv("APPDATA") ?: home, "Roam")
                else -> File(System.getenv("XDG_DATA_HOME") ?: "$home/.local/share", "Roam")
            }
        }
    }
}
