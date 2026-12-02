package com.pocketpilot.domain.budget

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.pocketpilot.core.money.CurrencyCode
import com.pocketpilot.core.money.Money
import com.pocketpilot.data.db.DatabaseFactory
import com.pocketpilot.data.repository.SqlDelightFinanceRepository
import com.pocketpilot.domain.model.AccountType
import com.pocketpilot.domain.model.TransactionItem
import com.pocketpilot.domain.model.TransactionKind
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import java.util.Properties
import kotlin.test.Test
import kotlin.test.assertEquals

class BudgetEngineTest {

    private fun epochMs(year: Int, month: Int, day: Int): Long =
        LocalDate(year, month, day).atStartOfDayIn(TimeZone.UTC).toEpochMilliseconds() + 43_200_000L

    private fun tx(
        id: String,
        categoryId: String,
        amountMajor: Long,
        occurredAtMs: Long,
        title: String = "Expense",
        tags: List<String> = emptyList(),
    ): TransactionItem = TransactionItem(
        id = id,
        accountId = "acc-1",
        accountName = "Primary",
        categoryId = categoryId,
        categoryName = categoryId,
        categoryColorHex = 0xFF10B981,
        kind = TransactionKind.EXPENSE,
        amount = Money.ofMajor(amountMajor, CurrencyCode.INR),
        title = title,
        tags = tags,
        occurredAtEpochMs = occurredAtMs,
    )

    @Test
    fun monthlyAndWeeklyThresholdsTrigger80And100PercentAlerts() {
        val inr = CurrencyCode.INR
        val nowMs = epochMs(2026, 12, 10) // Thursday Dec 10, 2026

        val monthlyFood = BudgetDefinition(
            id = "b-food",
            name = "Food",
            categoryId = "cat-food",
            categoryName = "Food",
            categoryColorHex = null,
            period = BudgetPeriod.MONTHLY,
            baseLimit = Money.ofMajor(10_000, inr),
            rolloverEnabled = false,
            createdAtEpochMs = nowMs,
        )
        val weeklyTransport = BudgetDefinition(
            id = "b-trans",
            name = "Transport",
            categoryId = "cat-transport",
            categoryName = "Transport",
            categoryColorHex = null,
            period = BudgetPeriod.WEEKLY,
            baseLimit = Money.ofMajor(1_000, inr),
            rolloverEnabled = false,
            createdAtEpochMs = nowMs,
        )

        val transactions = listOf(
            // 8,500 / 10,000 = 85% -> WARNING_80
            tx("t1", "cat-food", 8_500, epochMs(2026, 12, 5)),
            // 1,100 / 1,000 = 110% -> EXCEEDED_100 (Dec 8 is in same Mon-Sun week as Dec 10)
            tx("t2", "cat-transport", 1_100, epochMs(2026, 12, 8)),
            // Last week's transport (Dec 1) should not count toward current weekly budget
            tx("t3", "cat-transport", 500, epochMs(2026, 12, 1)),
        )

        val overview = BudgetEngine.evaluateAll(
            budgets = listOf(monthlyFood, weeklyTransport),
            transactions = transactions,
            nowEpochMs = nowMs,
            currency = inr,
        )

        val foodEval = overview.evaluations.first { it.definition.id == "b-food" }
        val transEval = overview.evaluations.first { it.definition.id == "b-trans" }

        assertEquals(85, foodEval.utilizationPercent)
        assertEquals(BudgetAlertLevel.WARNING_80, foodEval.alertLevel)
        assertEquals(Money.ofMajor(1_500, inr), foodEval.remaining)

        assertEquals(110, transEval.utilizationPercent)
        assertEquals(BudgetAlertLevel.EXCEEDED_100, transEval.alertLevel)
        assertEquals(Money.ofMajor(-100, inr), transEval.remaining)
    }

    @Test
    fun rolloverCarriesUnspentSurplusFromPreviousPeriod() {
        val inr = CurrencyCode.INR
        val nowMs = epochMs(2026, 12, 10)

        val budget = BudgetDefinition(
            id = "b-roll",
            name = "Dining",
            categoryId = "cat-food",
            categoryName = "Food",
            categoryColorHex = null,
            period = BudgetPeriod.MONTHLY,
            baseLimit = Money.ofMajor(10_000, inr),
            rolloverEnabled = true,
            createdAtEpochMs = nowMs,
        )

        val transactions = listOf(
            // November spent 7,000 -> 3,000 surplus rolls over into December (effective limit = 13,000)
            tx("t-nov", "cat-food", 7_000, epochMs(2026, 11, 15)),
            tx("t-dec", "cat-food", 9_000, epochMs(2026, 12, 5)),
        )

        val overview = BudgetEngine.evaluateAll(listOf(budget), transactions, nowMs, inr)
        val eval = overview.evaluations.single()

        assertEquals(Money.ofMajor(3_000, inr), eval.rolloverBonus)
        assertEquals(Money.ofMajor(13_000, inr), eval.effectiveLimit)
        assertEquals(Money.ofMajor(4_000, inr), eval.remaining)
        assertEquals(BudgetAlertLevel.OK, eval.alertLevel)
    }

    @Test
    fun internalTransfersAndCreditCardPaymentsAreExcludedFromExpenses() = runTest {
        val props = Properties().apply { put("foreign_keys", "true") }
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, props)
        val db = DatabaseFactory.createDatabase(driver)
        val repo = SqlDelightFinanceRepository(db)
        repo.seedStarterDataIfEmpty()

        val inr = CurrencyCode.INR
        val savings = repo.createAccount("Savings", AccountType.SAVINGS, Money.ofMajor(50_000, inr))
        val credit = repo.createAccount("Card", AccountType.CREDIT, Money.ofMajor(0, inr))

        val nowMs = epochMs(2026, 12, 10)
        // Actual purchase on credit card: 2,000
        val purchase = repo.addTransaction(
            accountId = credit.id,
            categoryId = "cat-food",
            kind = TransactionKind.EXPENSE,
            amount = Money.ofMajor(2_000, inr),
            title = "Dinner",
            occurredAtEpochMs = nowMs,
        )
        // Credit card payment via internal transfer: 2,000 (must NOT count as expense)
        repo.createTransfer(
            fromAccountId = savings.id,
            toAccountId = credit.id,
            amount = Money.ofMajor(2_000, inr),
            note = "Card settlement",
            occurredAtEpochMs = nowMs,
        )
        // Even if someone imported a card settlement row tagged as credit-card-payment, it is excluded
        val taggedSettlement = tx(
            id = "t-cc-pay",
            categoryId = "cat-food",
            amountMajor = 2_000,
            occurredAtMs = nowMs,
            title = "Credit Card Payment",
            tags = listOf("credit-card-payment"),
        )

        val budget = repo.createBudget(
            name = "Food Budget",
            categoryId = "cat-food",
            period = BudgetPeriod.MONTHLY,
            limit = Money.ofMajor(5_000, inr),
            rolloverEnabled = false,
        )

        val overview = BudgetEngine.evaluateAll(
            budgets = listOf(budget),
            transactions = listOf(purchase, taggedSettlement),
            nowEpochMs = nowMs,
            currency = inr,
        )

        // Only the 2,000 purchase counts, not the 2,000 transfer or 2,000 card settlement
        assertEquals(Money.ofMajor(2_000, inr), overview.evaluations.single().spent)
    }
}
