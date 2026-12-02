package com.pocketpilot.data.db

import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.db.SqlDriver

expect suspend fun createPlatformSqlDriver(): SqlDriver

/**
 * Creates or migrates the PocketPilotDatabase to the latest schema version.
 */
object DatabaseFactory {
    suspend fun createDatabase(driver: SqlDriver): PocketPilotDatabase {
        val currentVersion = readUserVersion(driver)
        val targetVersion = PocketPilotDatabase.Schema.version
        if (currentVersion == 0L) {
            PocketPilotDatabase.Schema.create(driver).await()
            writeUserVersion(driver, targetVersion)
        } else if (currentVersion < targetVersion) {
            PocketPilotDatabase.Schema.migrate(driver, currentVersion, targetVersion).await()
            writeUserVersion(driver, targetVersion)
        }
        return PocketPilotDatabase(driver)
    }

    private suspend fun readUserVersion(driver: SqlDriver): Long = runCatching {
        driver.executeQuery(
            identifier = null,
            sql = "PRAGMA user_version;",
            mapper = { cursor ->
                val nextResult = cursor.next()
                if (nextResult is QueryResult.AsyncValue) {
                    QueryResult.AsyncValue {
                        if (nextResult.await()) cursor.getLong(0) ?: 0L else 0L
                    }
                } else {
                    QueryResult.Value(if (nextResult.value) cursor.getLong(0) ?: 0L else 0L)
                }
            },
            parameters = 0,
        ).await()
    }.getOrDefault(0L)

    private suspend fun writeUserVersion(driver: SqlDriver, version: Long) {
        runCatching {
            driver.execute(null, "PRAGMA user_version = $version;", 0).await()
        }
    }
}
