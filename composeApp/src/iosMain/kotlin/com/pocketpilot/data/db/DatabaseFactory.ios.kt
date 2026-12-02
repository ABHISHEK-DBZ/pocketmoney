package com.pocketpilot.data.db

import app.cash.sqldelight.async.coroutines.synchronous
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.native.NativeSqliteDriver

actual suspend fun createPlatformSqlDriver(): SqlDriver =
    NativeSqliteDriver(
        schema = PocketPilotDatabase.Schema.synchronous(),
        name = "pocketpilot.db",
    )
