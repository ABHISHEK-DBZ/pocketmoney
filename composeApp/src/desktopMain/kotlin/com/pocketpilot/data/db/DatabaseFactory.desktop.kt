package com.pocketpilot.data.db

import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import java.io.File
import java.util.Properties

actual suspend fun createPlatformSqlDriver(): SqlDriver {
    val appDir = File(System.getProperty("user.home"), ".pocketpilot")
    if (!appDir.exists()) appDir.mkdirs()
    val dbFile = File(appDir, "pocketpilot.db")
    val props = Properties().apply { put("foreign_keys", "true") }
    return JdbcSqliteDriver(
        url = "jdbc:sqlite:${dbFile.absolutePath}",
        properties = props,
    )
}
