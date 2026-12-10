package com.example.roam.core.database

import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.db.SqlSchema

internal const val DATABASE_FILE_NAME = "roam.db"

/** Synchronous SQLDelight schema, as generated for [RoamDatabase.Schema]. */
typealias RoamSqlSchema = SqlSchema<QueryResult.Value<Unit>>

/**
 * Creates the platform [SqlDriver] for Roam's local database file.
 *
 * Every implementation must, when it opens the file, create the schema on a fresh database and
 * run [RoamSqlSchema.migrate] on an older one (tracked through SQLite's `user_version`), and
 * enable foreign key constraints.
 */
fun interface DatabaseDriverFactory {
    fun createDriver(schema: RoamSqlSchema): SqlDriver
}
