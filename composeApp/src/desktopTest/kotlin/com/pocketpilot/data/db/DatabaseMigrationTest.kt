package com.pocketpilot.data.db

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import kotlinx.coroutines.test.runTest
import java.util.Properties
import kotlin.test.Test
import kotlin.test.assertEquals

class DatabaseMigrationTest {

    @Test
    fun schemaMigrationFromV1ToLatestPreservesExistingData() = runTest {
        val props = Properties().apply { put("foreign_keys", "true") }
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, props)

        // Simulate a v1/v2 SavingsGoal table + FinancialAccount before 2.sqm ran
        driver.execute(
            null,
            """
            CREATE TABLE FinancialAccount (
                id TEXT NOT NULL PRIMARY KEY,
                name TEXT NOT NULL,
                account_type TEXT NOT NULL,
                currency_code TEXT NOT NULL,
                opening_balance_minor INTEGER NOT NULL,
                current_balance_minor INTEGER NOT NULL,
                credit_limit_minor INTEGER,
                is_archived INTEGER NOT NULL DEFAULT 0,
                created_at_epoch_ms INTEGER NOT NULL,
                updated_at_epoch_ms INTEGER NOT NULL
            );
            """.trimIndent(),
            0,
        ).await()

        driver.execute(
            null,
            """
            CREATE TABLE TransactionRecord (
                id TEXT NOT NULL PRIMARY KEY,
                account_id TEXT NOT NULL,
                category_id TEXT NOT NULL,
                subcategory TEXT,
                kind TEXT NOT NULL,
                amount_minor INTEGER NOT NULL,
                currency_code TEXT NOT NULL,
                title TEXT NOT NULL,
                notes TEXT NOT NULL DEFAULT '',
                tags_csv TEXT NOT NULL DEFAULT '',
                occurred_at_epoch_ms INTEGER NOT NULL,
                recurring_rule_id TEXT,
                receipt_id TEXT,
                duplicate_fingerprint TEXT NOT NULL,
                created_at_epoch_ms INTEGER NOT NULL,
                updated_at_epoch_ms INTEGER NOT NULL
            );
            """.trimIndent(),
            0,
        ).await()

        driver.execute(
            null,
            """
            CREATE TABLE SavingsGoal (
                id TEXT NOT NULL PRIMARY KEY,
                title TEXT NOT NULL,
                target_minor INTEGER NOT NULL,
                current_saved_minor INTEGER NOT NULL,
                currency_code TEXT NOT NULL,
                target_date_epoch_ms INTEGER NOT NULL,
                monthly_contribution_minor INTEGER NOT NULL DEFAULT 0,
                created_at_epoch_ms INTEGER NOT NULL
            );
            """.trimIndent(),
            0,
        ).await()

        driver.execute(
            null,
            """
            CREATE TABLE Bill (
                id TEXT NOT NULL PRIMARY KEY,
                title TEXT NOT NULL,
                amount_minor INTEGER NOT NULL,
                currency_code TEXT NOT NULL,
                due_at_epoch_ms INTEGER NOT NULL,
                recurring_rule_id TEXT,
                is_paid INTEGER NOT NULL DEFAULT 0
            );
            """.trimIndent(),
            0,
        ).await()

        driver.execute(
            null,
            """
            CREATE TABLE Subscription (
                id TEXT NOT NULL PRIMARY KEY,
                name TEXT NOT NULL,
                amount_minor INTEGER NOT NULL,
                currency_code TEXT NOT NULL,
                billing_cycle TEXT NOT NULL,
                next_billing_epoch_ms INTEGER NOT NULL,
                is_active INTEGER NOT NULL DEFAULT 1
            );
            """.trimIndent(),
            0,
        ).await()

        driver.execute(
            null,
            """
            CREATE TABLE AIConsent (
                id TEXT NOT NULL PRIMARY KEY,
                cloud_ai_enabled INTEGER NOT NULL DEFAULT 0,
                redact_sensitive_amounts INTEGER NOT NULL DEFAULT 1,
                updated_at_epoch_ms INTEGER NOT NULL
            );
            """.trimIndent(),
            0,
        ).await()

        driver.execute(
            null,
            """
            CREATE TABLE SyncOperation (
                id TEXT NOT NULL PRIMARY KEY,
                entity_type TEXT NOT NULL,
                entity_id TEXT NOT NULL,
                operation_type TEXT NOT NULL,
                payload_json TEXT NOT NULL,
                idempotency_key TEXT NOT NULL UNIQUE,
                status TEXT NOT NULL,
                retry_count INTEGER NOT NULL DEFAULT 0,
                created_at_epoch_ms INTEGER NOT NULL,
                updated_at_epoch_ms INTEGER NOT NULL
            );
            """.trimIndent(),
            0,
        ).await()

        driver.execute(
            null,
            "INSERT INTO FinancialAccount VALUES ('acc-1', 'Primary', 'SAVINGS', 'INR', 500000, 500000, NULL, 0, 1000, 1000);",
            0,
        ).await()
        driver.execute(
            null,
            "INSERT INTO SavingsGoal VALUES ('g-1', 'Old Goal', 1000000, 250000, 'INR', 2000000, 50000, 1000);",
            0,
        ).await()

        // Run migrations 1 -> latest
        PocketPilotDatabase.Schema.migrate(driver, 1L, PocketPilotDatabase.Schema.version).await()
        val db = PocketPilotDatabase(driver)

        val accounts = db.pocketPilotQueries.selectAllAccounts().executeAsList()
        val goals = db.pocketPilotQueries.selectAllGoals().executeAsList()

        assertEquals(1, accounts.size)
        assertEquals("Primary", accounts.first().name)
        assertEquals(500_000L, accounts.first().current_balance_minor)

        assertEquals(1, goals.size)
        assertEquals("Old Goal", goals.first().title)
        assertEquals(250_000L, goals.first().current_saved_minor)
        assertEquals("ACTIVE", goals.first().status)
    }
}
