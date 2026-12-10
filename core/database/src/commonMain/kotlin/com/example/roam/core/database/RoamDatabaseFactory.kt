package com.example.roam.core.database

import app.cash.sqldelight.db.SqlDriver

/**
 * Opens Roam's database. The only place a [RoamDatabase] is constructed, so column adapters
 * added with the journal schema are wired here once.
 *
 * Do not call this from UI code: [databaseModule] holds the single open driver and database.
 */
class RoamDatabaseFactory(private val driverFactory: DatabaseDriverFactory) {
    /** Opens the database file, creating or migrating it to [RoamDatabase.Schema]'s version. */
    fun createDriver(): SqlDriver = driverFactory.createDriver(RoamDatabase.Schema)

    fun createDatabase(driver: SqlDriver): RoamDatabase = RoamDatabase(driver)
}
