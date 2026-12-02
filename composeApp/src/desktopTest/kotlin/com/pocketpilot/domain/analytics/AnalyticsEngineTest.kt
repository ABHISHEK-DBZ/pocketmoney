package com.pocketpilot.domain.analytics

import com.pocketpilot.core.money.CurrencyCode
import com.pocketpilot.core.money.Money
import com.pocketpilot.domain.model.TransactionItem
import com.pocketpilot.domain.model.TransactionKind
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlin.test.Test
import kotlin.test.assertEquals

class AnalyticsEngineTest {

    private fun epochMs(year: Int, month: Int, day: Int): Long =
        LocalDate(year, month, day).atStartOfDayIn(TimeZone.UTC).toEpochMilliseconds() + 43_200_000L

    private fun tx(
        id: String,
        kind: TransactionKind,
        amountMajor: Long,
        currency: CurrencyCode,
        occurredAtMs: Long,
        categoryId: String = "cat-food",
        title: String = "Item",
        tags: List<String> = emptyList(),
    ): TransactionItem = TransactionItem(
        id = id,
        accountId = "acc-1",
        accountName = "Primary",
        categoryId = categoryId,
        categoryName = categoryId,
        categoryColorHex = 0xFF10B981,
        kind = kind,
        amount = Money.ofMajor(amountMajor, currency),
        title = title,
        tags = tags,
        occurredAtEpochMs = occurredAtMs,
    )

    @Test
    fun computesIncomeExpensesSavingsRateAndExcludesTransfersAndOtherCurrencies() {
        val nowMs = epochMs(2026, 12, 10)
        val txs = listOf(
            tx("t1", TransactionKind.INCOME, 100_000, CurrencyCode.INR, epochMs(2026, 12, 2)),
            tx("t2", TransactionKind.EXPENSE, 40_000, CurrencyCode.INR, epochMs(2026, 12, 5), "cat-food", "Groceries"),
            // Credit card settlement must be excluded
            tx("t3", TransactionKind.EXPENSE, 15_000, CurrencyCode.INR, epochMs(2026, 12, 6), "cat-food", "Credit Card Payment", listOf("credit-card-payment")),
            // Last month transaction excluded from THIS_MONTH
            tx("t4", TransactionKind.EXPENSE, 20_000, CurrencyCode.INR, epochMs(2026, 11, 15), "cat-food", "Old"),
            // USD transaction excluded when analyzing INR
            tx("t5", TransactionKind.EXPENSE, 500, CurrencyCode.USD, epochMs(2026, 12, 7), "cat-food", "USD SaaS"),
        )

        val report = AnalyticsEngine.analyze(
            transactions = txs,
            budgetEvaluations = emptyList(),
            filter = AnalyticsFilter(dateRange = AnalyticsDateRange.THIS_MONTH, currency = CurrencyCode.INR),
            nowEpochMs = nowMs,
        )

        assertEquals(Money.ofMajor(100_000, CurrencyCode.INR), report.totalIncome)
        assertEquals(Money.ofMajor(40_000, CurrencyCode.INR), report.totalExpenses)
        assertEquals(Money.ofMajor(60_000, CurrencyCode.INR), report.netSavings)
        assertEquals(60, report.savingsRatePercent)
        assertEquals(1, report.excludedOtherCurrencyCount)
        assertEquals(1, report.categoryBreakdown.size)
    }

    @Test
    fun zeroIncomeAndZeroExpensesReturnZeroMetricsSafely() {
        val nowMs = epochMs(2026, 12, 10)
        val report = AnalyticsEngine.analyze(
            transactions = emptyList(),
            budgetEvaluations = emptyList(),
            filter = AnalyticsFilter(dateRange = AnalyticsDateRange.THIS_MONTH, currency = CurrencyCode.INR),
            nowEpochMs = nowMs,
        )

        assertEquals(Money.zero(CurrencyCode.INR), report.totalIncome)
        assertEquals(Money.zero(CurrencyCode.INR), report.totalExpenses)
        assertEquals(0, report.savingsRatePercent)
        assertEquals(Money.zero(CurrencyCode.INR), report.projectedMonthlySavings)
    }

    @Test
    fun detectsSpendingAnomaliesRecurringExpensesAndAccountFilters() {
        val nowMs = epochMs(2026, 12, 15)
        val txs = listOf(
            tx("t1", TransactionKind.EXPENSE, 500, CurrencyCode.INR, epochMs(2026, 12, 2), "cat-food", "Cafe"),
            tx("t2", TransactionKind.EXPENSE, 500, CurrencyCode.INR, epochMs(2026, 12, 5), "cat-food", "Cafe"),
            // > 1.5x average triggers anomaly
            tx("t3", TransactionKind.EXPENSE, 4_000, CurrencyCode.INR, epochMs(2026, 12, 8), "cat-food", "Big Dinner"),
        )

        val report = AnalyticsEngine.analyze(
            transactions = txs,
            budgetEvaluations = emptyList(),
            filter = AnalyticsFilter(dateRange = AnalyticsDateRange.THIS_MONTH, accountId = "acc-1", currency = CurrencyCode.INR),
            nowEpochMs = nowMs,
        )

        assertEquals(1, report.spendingAnomalies.size)
        assertEquals("Big Dinner", report.spendingAnomalies.first().title)
        assertEquals(1, report.recurringExpenses.size)
        assertEquals("Cafe", report.recurringExpenses.first().title)
        assertEquals(2, report.recurringExpenses.first().occurrences)
    }
}
