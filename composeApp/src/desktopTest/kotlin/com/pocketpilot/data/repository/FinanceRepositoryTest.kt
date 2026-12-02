package com.pocketpilot.data.repository

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.pocketpilot.core.money.CurrencyCode
import com.pocketpilot.core.money.Money
import com.pocketpilot.data.db.DatabaseFactory
import com.pocketpilot.domain.model.AccountType
import com.pocketpilot.domain.model.TransactionKind
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import java.util.Properties
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class FinanceRepositoryTest {

    private suspend fun createInMemoryRepository(): SqlDelightFinanceRepository {
        val props = Properties().apply { put("foreign_keys", "true") }
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, props)
        val db = DatabaseFactory.createDatabase(driver)
        return SqlDelightFinanceRepository(db)
    }

    @Test
    fun assetsAndCreditLiabilitiesTrackSeparatelyInNetWorth() = runTest {
        val repo = createInMemoryRepository()
        val inr = CurrencyCode.INR

        repo.createAccount("Savings", AccountType.SAVINGS, Money.ofMajor(100_000, inr))
        repo.createAccount("Cash", AccountType.CASH, Money.ofMajor(10_000, inr))
        repo.createAccount(
            name = "Credit Card",
            type = AccountType.CREDIT,
            openingBalance = Money.ofMajor(25_000, inr),
            creditLimit = Money.ofMajor(100_000, inr),
        )

        val summary = repo.observeAccountSummary(inr).first()
        assertEquals(Money.ofMajor(110_000, inr), summary.totalAssets)
        assertEquals(Money.ofMajor(25_000, inr), summary.totalLiabilities)
        assertEquals(Money.ofMajor(85_000, inr), summary.netWorth)
    }

    @Test
    fun internalTransfersDoNotInflateIncomeOrExpenses() = runTest {
        val repo = createInMemoryRepository()
        repo.seedStarterDataIfEmpty()
        val inr = CurrencyCode.INR

        val savings = repo.createAccount("Test Savings", AccountType.SAVINGS, Money.ofMajor(50_000, inr))
        val credit = repo.createAccount("Test Credit", AccountType.CREDIT, Money.ofMajor(15_000, inr))
        val txCountBefore = repo.observeTransactions().first().size

        repo.createTransfer(
            fromAccountId = savings.id,
            toAccountId = credit.id,
            amount = Money.ofMajor(10_000, inr),
            note = "Credit card bill payment",
        )

        val accounts = repo.observeAccounts().first()
        val updatedSavings = accounts.first { it.id == savings.id }
        val updatedCredit = accounts.first { it.id == credit.id }

        assertEquals(Money.ofMajor(40_000, inr), updatedSavings.currentBalance)
        assertEquals(Money.ofMajor(5_000, inr), updatedCredit.currentBalance)

        // Transfers must never create income/expense TransactionRecord rows
        val txCountAfter = repo.observeTransactions().first().size
        assertEquals(txCountBefore, txCountAfter)
    }

    @Test
    fun addUpdateAndDeleteTransactionAdjustAccountBalanceAtomically() = runTest {
        val repo = createInMemoryRepository()
        repo.seedStarterDataIfEmpty()
        val inr = CurrencyCode.INR

        val wallet = repo.createAccount("Wallet", AccountType.WALLET, Money.ofMajor(5_000, inr))
        val tx = repo.addTransaction(
            accountId = wallet.id,
            categoryId = "cat-food",
            kind = TransactionKind.EXPENSE,
            amount = Money.ofMajor(1_200, inr),
            title = "Lunch",
            tags = listOf("dining"),
        )

        var current = repo.observeAccounts().first().first { it.id == wallet.id }.currentBalance
        assertEquals(Money.ofMajor(3_800, inr), current)

        // Update expense from 1200 -> 2000
        repo.updateTransaction(
            transactionId = tx.id,
            accountId = wallet.id,
            categoryId = "cat-food",
            kind = TransactionKind.EXPENSE,
            amount = Money.ofMajor(2_000, inr),
            title = "Team Lunch",
            occurredAtEpochMs = tx.occurredAtEpochMs,
        )
        current = repo.observeAccounts().first().first { it.id == wallet.id }.currentBalance
        assertEquals(Money.ofMajor(3_000, inr), current)

        // Delete reverts back to 5000
        repo.deleteTransaction(tx.id)
        current = repo.observeAccounts().first().first { it.id == wallet.id }.currentBalance
        assertEquals(Money.ofMajor(5_000, inr), current)
    }

    @Test
    fun currencyMismatchInTransactionOrTransferIsRejected() = runTest {
        val repo = createInMemoryRepository()
        repo.seedStarterDataIfEmpty()

        val inrAcc = repo.createAccount("INR Acc", AccountType.SAVINGS, Money.ofMajor(10_000, CurrencyCode.INR))
        val usdAcc = repo.createAccount("USD Acc", AccountType.SAVINGS, Money.ofMajor(500, CurrencyCode.USD))

        assertFailsWith<IllegalArgumentException> {
            repo.addTransaction(
                accountId = inrAcc.id,
                categoryId = "cat-food",
                kind = TransactionKind.EXPENSE,
                amount = Money.ofMajor(20, CurrencyCode.USD),
                title = "Coffee",
            )
        }

        assertFailsWith<IllegalArgumentException> {
            repo.createTransfer(
                fromAccountId = inrAcc.id,
                toAccountId = usdAcc.id,
                amount = Money.ofMajor(100, CurrencyCode.INR),
            )
        }
    }

    @Test
    fun duplicateDetectionAndCsvExportWorkCorrectly() = runTest {
        val repo = createInMemoryRepository()
        repo.seedStarterDataIfEmpty()
        val inr = CurrencyCode.INR
        val acc = repo.createAccount("Checking", AccountType.CURRENT, Money.ofMajor(20_000, inr))

        val tx = repo.addTransaction(
            accountId = acc.id,
            categoryId = "cat-food",
            kind = TransactionKind.EXPENSE,
            amount = Money.ofMajor(450, inr),
            title = "Cafe Coffee",
            occurredAtEpochMs = 1_700_000_000_000L,
        )

        val dupes = repo.findPotentialDuplicates(
            accountId = acc.id,
            kind = TransactionKind.EXPENSE,
            amount = Money.ofMajor(450, inr),
            title = "cafe coffee",
            occurredAtEpochMs = 1_700_000_010_000L,
        )
        assertEquals(1, dupes.size)
        assertEquals(tx.id, dupes.first().id)

        val csv = repo.exportTransactionsCsv(listOf(tx))
        assertTrue(csv.contains("id,title,kind,amount,currency"))
        assertTrue(csv.contains("\"Cafe Coffee\""))
        assertTrue(csv.contains("45000,INR"))
    }
}
