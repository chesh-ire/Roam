package com.example.roam.core.database

import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.db.SqlSchema

internal const val DATABASE_FILE_NAME = "roam.db"

/** Synchronous SQLDelight schema, as generated for `RoamDatabase.Schema`. */
typealias RoamSqlSchema = SqlSchema<QueryResult.Value<Unit>>

/**
 * Creates the platform [SqlDriver] for Roam's local database.
 *
 * SQLDelight generates `RoamDatabase` from `.sq` files under `src/commonMain/sqldelight`.
 * Until the journal schema is added there, callers pass the schema explicitly.
 */
fun interface DatabaseDriverFactory {
    fun createDriver(schema: RoamSqlSchema): SqlDriver
}
