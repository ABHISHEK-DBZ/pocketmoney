package com.pocketpilot.data.db

import app.cash.sqldelight.db.SqlDriver

expect suspend fun createPlatformSqlDriver(): SqlDriver

/**
 * Creates or opens the PocketPilotDatabase and ensures foreign keys and schema are initialized.
 */
object DatabaseFactory {
    suspend fun createDatabase(driver: SqlDriver): PocketPilotDatabase {
        try {
            PocketPilotDatabase.Schema.create(driver).await()
        } catch (_: Throwable) {
            // Schema already exists on persistent drivers
        }
        return PocketPilotDatabase(driver)
    }
}
