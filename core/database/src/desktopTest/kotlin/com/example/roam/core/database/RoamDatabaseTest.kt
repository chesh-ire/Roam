package com.example.roam.core.database

import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import java.io.File
import kotlin.io.path.createTempDirectory
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class RoamDatabaseTest {
    private val directory: File = createTempDirectory("roam-db-test").toFile()
    private val factory = RoamDatabaseFactory(DesktopDatabaseDriverFactory(directory))
    private val drivers = mutableListOf<SqlDriver>()

    private fun openDriver(): SqlDriver = factory.createDriver().also(drivers::add)

    @AfterTest
    fun tearDown() {
        drivers.forEach(SqlDriver::close)
        directory.deleteRecursively()
    }

    @Test
    fun `schema version is 2`() {
        assertEquals(2L, RoamDatabase.Schema.version)
    }

    @Test
    fun `fresh database is created at the current schema version`() {
        assertEquals(RoamDatabase.Schema.version, openDriver().pragmaLong("user_version"))
    }

    @Test
    fun `foreign key constraints are enabled`() {
        assertEquals(1L, openDriver().pragmaLong("foreign_keys"))
    }

    @Test
    fun `metadata round trips`() {
        val queries = factory.createDatabase(openDriver()).metadataQueries

        queries.upsert("created_at", "1")
        queries.upsert("created_at", "2")
        assertEquals("2", queries.selectValue("created_at").executeAsOne())
        assertEquals(listOf(Metadata("created_at", "2")), queries.selectAll().executeAsList())

        queries.delete("created_at")
        assertNull(queries.selectValue("created_at").executeAsOneOrNull())
    }

    @Test
    fun `data survives reopening the file`() {
        factory.createDatabase(openDriver()).metadataQueries.upsert("k", "v")
        drivers.removeLast().close()

        val reopened = factory.createDatabase(openDriver())
        assertEquals("v", reopened.metadataQueries.selectValue("k").executeAsOne())
    }

    @Test
    fun `version 1 database is migrated and keeps its data`() {
        JdbcSqliteDriver("jdbc:sqlite:${File(directory, DATABASE_FILE_NAME)}").use { driver ->
            driver.execute(null, "CREATE TABLE metadata (key TEXT NOT NULL PRIMARY KEY, value TEXT NOT NULL)", 0)
            driver.execute(null, "INSERT INTO metadata VALUES ('k', 'v')", 0)
            driver.execute(null, "PRAGMA user_version = 1", 0)
        }

        val driver = openDriver()
        val database = factory.createDatabase(driver)
        assertEquals(2L, driver.pragmaLong("user_version"))
        assertEquals("v", database.metadataQueries.selectValue("k").executeAsOne())
        assertEquals(emptyList(), database.journalEntryQueries.selectAll().executeAsList())
    }

    private fun SqlDriver.pragmaLong(name: String): Long =
        executeQuery(null, "PRAGMA $name", { cursor ->
            cursor.next()
            QueryResult.Value(cursor.getLong(0)!!)
        }, 0).value
}
