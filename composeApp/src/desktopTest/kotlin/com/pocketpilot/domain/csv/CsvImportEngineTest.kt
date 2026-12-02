package com.pocketpilot.domain.csv

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.pocketpilot.core.money.CurrencyCode
import com.pocketpilot.core.money.Money
import com.pocketpilot.data.db.DatabaseFactory
import com.pocketpilot.data.repository.SqlDelightFinanceRepository
import com.pocketpilot.domain.model.AccountType
import com.pocketpilot.domain.model.TransactionKind
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import java.util.Properties
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class CsvImportEngineTest {

    private suspend fun createSeededRepo(): SqlDelightFinanceRepository {
        val props = Properties().apply { put("foreign_keys", "true") }
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, props)
        val db = DatabaseFactory.createDatabase(driver)
        val repo = SqlDelightFinanceRepository(db)
        repo.seedStarterDataIfEmpty()
        return repo
    }

    @Test
    fun columnDetectionAndManualMappingWorkCorrectly() {
        val headers = listOf("Txn Date", "Narration", "Debit", "Credit", "Category")
        val detected = CsvImportEngine.detectMapping(headers)
        assertEquals(0, detected.dateColumn)
        assertEquals(1, detected.titleColumn)
        assertEquals(2, detected.debitColumn)
        assertEquals(3, detected.creditColumn)
        assertEquals(4, detected.categoryColumn)
        assertTrue(detected.hasRequiredColumns)
    }

    @Test
    fun dateParsingSupportsMultipleFormatsAndRejectsInvalidDates() {
        assertNotNull(CsvImportEngine.parseDateEpochMs("2026-12-01", CsvDateFormat.ISO_YYYY_MM_DD))
        assertNotNull(CsvImportEngine.parseDateEpochMs("01/12/2026", CsvDateFormat.DMY_SLASH))
        assertNotNull(CsvImportEngine.parseDateEpochMs("12/01/2026", CsvDateFormat.MDY_SLASH))
        assertNotNull(CsvImportEngine.parseDateEpochMs("01-12-2026", CsvDateFormat.DMY_DASH))
        assertNull(CsvImportEngine.parseDateEpochMs("2026-02-30", CsvDateFormat.AUTO))
        assertNull(CsvImportEngine.parseDateEpochMs("not-a-date", CsvDateFormat.AUTO))
    }

    @Test
    fun previewDetectsInvalidRowsAndDuplicatesWithoutMutatingDatabase() = runTest {
        val repo = createSeededRepo()
        val inr = CurrencyCode.INR
        val account = repo.createAccount("Import Target", AccountType.SAVINGS, Money.ofMajor(10_000, inr))

        // Existing transaction to trigger DB duplicate detection
        val existingDateMs = CsvImportEngine.parseDateEpochMs("2026-12-01", CsvDateFormat.ISO_YYYY_MM_DD)!!
        repo.addTransaction(
            accountId = account.id,
            categoryId = "cat-food",
            kind = TransactionKind.EXPENSE,
            amount = Money.ofMajor(500, inr),
            title = "Cafe Latte",
            occurredAtEpochMs = existingDateMs,
        )
        val balanceBeforePreview = repo.observeAccounts().first().first { it.id == account.id }.currentBalance

        val csv = """
            Date,Description,Amount,Dr/Cr
            2026-12-01,Cafe Latte,500.00,DR
            2026-12-02,Freelance Design,15000.00,CR
            2026-12-02,Freelance Design,15000.00,CR
            bad-date,Broken Row,100.00,DR
            2026-12-02,Zero Amount,0.00,DR
        """.trimIndent()

        val preview = CsvImportEngine.buildPreview(
            fileName = "test.csv",
            rawText = csv,
            config = CsvImportConfig(dateFormat = CsvDateFormat.ISO_YYYY_MM_DD, currency = inr),
            targetAccountId = account.id,
            repository = repo,
        )

        assertEquals(1, preview.validRows.size)
        assertEquals(2, preview.duplicateRows.size) // 1 DB duplicate + 1 in-batch duplicate
        assertEquals(2, preview.rejectedRows.size) // bad-date + zero amount

        // Preview/cancellation must never mutate account balance
        val balanceAfterPreview = repo.observeAccounts().first().first { it.id == account.id }.currentBalance
        assertEquals(balanceBeforePreview, balanceAfterPreview)
    }

    @Test
    fun confirmedImportUpdatesAccountBalanceAccurately() = runTest {
        val repo = createSeededRepo()
        val inr = CurrencyCode.INR
        val account = repo.createAccount("Checking", AccountType.CURRENT, Money.ofMajor(10_000, inr))
        val categories = repo.observeCategories().first()

        val csv = """
            Date,Description,Debit,Credit
            2026-12-01,Swiggy Lunch,450.50,
            2026-12-01,Client Retainer,,5000.00
        """.trimIndent()

        val preview = CsvImportEngine.buildPreview(
            fileName = "bank.csv",
            rawText = csv,
            config = CsvImportConfig(currency = inr),
            targetAccountId = account.id,
            repository = repo,
        )
        assertEquals(2, preview.validRows.size)

        val result = CsvImportEngine.commitImport(
            preview = preview,
            targetAccountId = account.id,
            categories = categories,
            repository = repo,
        )
        assertEquals(2, result.importedCount)
        assertEquals(Money.ofMajor(5_000, inr), result.totalIncome)
        assertEquals(Money.parse("450.50", inr), result.totalExpense)

        val updatedBalance = repo.observeAccounts().first().first { it.id == account.id }.currentBalance
        // 10,000 + 5,000 - 450.50 = 14,549.50
        assertEquals(Money.parse("14549.50", inr), updatedBalance)
    }
}
