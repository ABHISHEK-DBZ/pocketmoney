package com.pocketpilot.data.db

import android.content.Context
import androidx.sqlite.db.SupportSQLiteDatabase
import app.cash.sqldelight.async.coroutines.synchronous
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.android.AndroidSqliteDriver

object AndroidDatabaseContext {
    private var appContext: Context? = null

    fun init(context: Context) {
        appContext = context.applicationContext
    }

    fun requireContext(): Context =
        requireNotNull(appContext) { "AndroidDatabaseContext.init(context) must be called before creating the database" }
}

actual suspend fun createPlatformSqlDriver(): SqlDriver {
    val context = AndroidDatabaseContext.requireContext()
    return AndroidSqliteDriver(
        schema = PocketPilotDatabase.Schema.synchronous(),
        context = context,
        name = "pocketpilot.db",
        callback = object : AndroidSqliteDriver.Callback(PocketPilotDatabase.Schema.synchronous()) {
            override fun onConfigure(db: SupportSQLiteDatabase) {
                super.onConfigure(db)
                db.setForeignKeyConstraintsEnabled(true)
            }
        },
    )
}
