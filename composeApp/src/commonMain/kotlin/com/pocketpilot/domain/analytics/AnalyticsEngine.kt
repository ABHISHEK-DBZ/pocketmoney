package com.pocketpilot.domain.analytics

import com.pocketpilot.core.money.CurrencyCode
import com.pocketpilot.core.money.Money
import com.pocketpilot.core.money.sumOrZero
import com.pocketpilot.core.ui.charts.CashFlowPoint
import com.pocketpilot.domain.budget.BudgetEngine
import com.pocketpilot.domain.budget.BudgetEvaluation
import com.pocketpilot.domain.model.TransactionItem
import com.pocketpilot.domain.model.TransactionKind
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime

enum class AnalyticsDateRange(val label: String) {
    THIS_WEEK("This Week"),
    THIS_MONTH("This Month"),
    LAST_MONTH("Last Month"),
    LAST_3_MONTHS("Last 3 Months"),
    LAST_6_MONTHS("Last 6 Months"),
    THIS_YEAR("This Year"),
    CUSTOM("Custom"),
}

data class AnalyticsFilter(
    val dateRange: AnalyticsDateRange = AnalyticsDateRange.THIS_MONTH,
    val customStartEpochMs: Long? = null,
    val customEndEpochMs: Long? = null,
    val accountId: String? = null,
    val categoryId: String? = null,
    val currency: CurrencyCode = CurrencyCode.INR,
)

data class CategoryAnalyticsItem(
    val categoryId: String,
    val categoryName: String,
    val colorHex: Long,
    val amount: Money,
    val sharePercent: Int,
)

data class AccountAnalyticsItem(
    val accountId: String,
    val accountName: String,
    val inflow: Money,
    val outflow: Money,
    val net: Money,
)

data class SpendingAnomaly(
    val transactionId: String,
    val title: String,
    val categoryName: String,
    val amount: Money,
    val categoryAverage: Money,
    val reason: String,
)

data class RecurringExpenseInsight(
    val title: String,
    val categoryName: String,
    val occurrences: Int,
    val averageAmount: Money,
    val estimatedMonthlyCost: Money,
)

data class AnalyticsReport(
    val currency: CurrencyCode,
    val totalIncome: Money,
    val totalExpenses: Money,
    val netSavings: Money,
    val savingsRatePercent: Int,
    val monthlyCashFlow: List<CashFlowPoint>,
    val weeklyCashFlow: List<CashFlowPoint>,
    val categoryBreakdown: List<CategoryAnalyticsItem>,
    val accountBreakdown: List<AccountAnalyticsItem>,
    val spendingAnomalies: List<SpendingAnomaly>,
    val recurringExpenses: List<RecurringExpenseInsight>,
    val budgetComparisons: List<BudgetEvaluation>,
    val projectedMonthlyIncome: Money,
    val projectedMonthlyExpense: Money,
    val projectedMonthlySavings: Money,
    val excludedOtherCurrencyCount: Int,
)

object AnalyticsEngine {

    fun analyze(
        transactions: List<TransactionItem>,
        budgetEvaluations: List<BudgetEvaluation>,
        filter: AnalyticsFilter,
        nowEpochMs: Long,
        timeZone: TimeZone = TimeZone.UTC,
    ): AnalyticsReport {
        val currency = filter.currency
        val (startMs, endMs) = resolveDateWindow(filter, nowEpochMs, timeZone)

        // Exclude internal transfers / credit card payment settlements to avoid double counting
        val nonTransferTx = transactions.filter { !BudgetEngine.isTransferOrCardPayment(it) }
        val otherCurrencyCount = nonTransferTx.count { it.amount.currency != currency }

        val currencyMatchingTx = nonTransferTx.filter { it.amount.currency == currency }

        val filtered = currencyMatchingTx.filter { tx ->
            val inWindow = tx.occurredAtEpochMs in startMs until endMs
            val matchesAcc = filter.accountId == null || tx.accountId == filter.accountId
            val matchesCat = filter.categoryId == null || tx.categoryId == filter.categoryId
            inWindow && matchesAcc && matchesCat
        }

        val totalIncome = filtered.filter { it.kind == TransactionKind.INCOME }.map { it.amount }.sumOrZero(currency)
        val totalExpenses = filtered.filter { it.kind == TransactionKind.EXPENSE }.map { it.amount }.sumOrZero(currency)
        val netSavings = totalIncome - totalExpenses
        val savingsRate = if (totalIncome.isPositive) {
            (netSavings.ratioBasisPointsOf(totalIncome) / 100).coerceIn(-100, 100)
        } else {
            0
        }

        val categoryBreakdown = buildCategoryBreakdown(filtered, totalExpenses, currency)
        val accountBreakdown = buildAccountBreakdown(filtered, currency)
        val monthlyCashFlow = buildMonthlyCashFlow(currencyMatchingTx, filter, nowEpochMs, timeZone)
        val weeklyCashFlow = buildWeeklyCashFlow(currencyMatchingTx, filter, nowEpochMs, timeZone)
        val anomalies = detectAnomalies(filtered, currency)
        val recurring = detectRecurringExpenses(currencyMatchingTx, currency)

        // Projections based on historical monthly averages (explicitly labeled as estimates in UI)
        val activeMonths = monthlyCashFlow.filter { it.incomeMinor > 0L || it.expenseMinor > 0L }
        val monthCount = activeMonths.size.coerceAtLeast(1).toLong()
        val projIncome = Money(activeMonths.sumOf { it.incomeMinor } / monthCount, currency)
        val projExpense = Money(activeMonths.sumOf { it.expenseMinor } / monthCount, currency)

        return AnalyticsReport(
            currency = currency,
            totalIncome = totalIncome,
            totalExpenses = totalExpenses,
            netSavings = netSavings,
            savingsRatePercent = savingsRate,
            monthlyCashFlow = monthlyCashFlow,
            weeklyCashFlow = weeklyCashFlow,
            categoryBreakdown = categoryBreakdown,
            accountBreakdown = accountBreakdown,
            spendingAnomalies = anomalies,
            recurringExpenses = recurring,
            budgetComparisons = budgetEvaluations,
            projectedMonthlyIncome = projIncome,
            projectedMonthlyExpense = projExpense,
            projectedMonthlySavings = projIncome - projExpense,
            excludedOtherCurrencyCount = otherCurrencyCount,
        )
    }

    private fun buildCategoryBreakdown(
        filtered: List<TransactionItem>,
        totalExpenses: Money,
        currency: CurrencyCode,
    ): List<CategoryAnalyticsItem> = filtered
        .filter { it.kind == TransactionKind.EXPENSE }
        .groupBy { Triple(it.categoryId, it.categoryName, it.categoryColorHex) }
        .map { (key, list) ->
            val sum = list.map { it.amount }.sumOrZero(currency)
            val share = if (totalExpenses.isPositive) (sum.ratioBasisPointsOf(totalExpenses) / 100) else 0
            CategoryAnalyticsItem(
                categoryId = key.first,
                categoryName = key.second,
                colorHex = key.third,
                amount = sum,
                sharePercent = share,
            )
        }
        .sortedByDescending { it.amount.minorUnits }

    private fun buildAccountBreakdown(
        filtered: List<TransactionItem>,
        currency: CurrencyCode,
    ): List<AccountAnalyticsItem> = filtered
        .groupBy { it.accountId to it.accountName }
        .map { (acc, list) ->
            val inflow = list.filter { it.kind == TransactionKind.INCOME }.map { it.amount }.sumOrZero(currency)
            val outflow = list.filter { it.kind == TransactionKind.EXPENSE }.map { it.amount }.sumOrZero(currency)
            AccountAnalyticsItem(
                accountId = acc.first,
                accountName = acc.second,
                inflow = inflow,
                outflow = outflow,
                net = inflow - outflow,
            )
        }
        .sortedByDescending { it.outflow.minorUnits }

    private fun buildMonthlyCashFlow(
        allCurrencyTx: List<TransactionItem>,
        filter: AnalyticsFilter,
        nowEpochMs: Long,
        timeZone: TimeZone,
    ): List<CashFlowPoint> {
        val today = Instant.fromEpochMilliseconds(nowEpochMs).toLocalDateTime(timeZone).date
        val firstOfCurrentMonth = LocalDate(today.year, today.monthNumber, 1)
        return (5 downTo 0).map { offset ->
            val start = firstOfCurrentMonth.minus(offset, DateTimeUnit.MONTH)
            val end = start.plus(1, DateTimeUnit.MONTH)
            val startMs = start.atStartOfDayIn(timeZone).toEpochMilliseconds()
            val endMs = end.atStartOfDayIn(timeZone).toEpochMilliseconds()
            val bucketTx = allCurrencyTx.filter { tx ->
                tx.occurredAtEpochMs in startMs until endMs &&
                    (filter.accountId == null || tx.accountId == filter.accountId) &&
                    (filter.categoryId == null || tx.categoryId == filter.categoryId)
            }
            val inc = bucketTx.filter { it.kind == TransactionKind.INCOME }.sumOf { it.amount.minorUnits }
            val exp = bucketTx.filter { it.kind == TransactionKind.EXPENSE }.sumOf { it.amount.minorUnits }
            val label = start.month.name.take(3).lowercase().replaceFirstChar { it.uppercase() }
            CashFlowPoint(label = label, incomeMinor = inc, expenseMinor = exp)
        }
    }

    private fun buildWeeklyCashFlow(
        allCurrencyTx: List<TransactionItem>,
        filter: AnalyticsFilter,
        nowEpochMs: Long,
        timeZone: TimeZone,
    ): List<CashFlowPoint> {
        val today = Instant.fromEpochMilliseconds(nowEpochMs).toLocalDateTime(timeZone).date
        val currentMonday = today.minus(today.dayOfWeek.ordinal, DateTimeUnit.DAY)
        return (3 downTo 0).map { offset ->
            val start = currentMonday.minus(offset * 7, DateTimeUnit.DAY)
            val end = start.plus(7, DateTimeUnit.DAY)
            val startMs = start.atStartOfDayIn(timeZone).toEpochMilliseconds()
            val endMs = end.atStartOfDayIn(timeZone).toEpochMilliseconds()
            val bucketTx = allCurrencyTx.filter { tx ->
                tx.occurredAtEpochMs in startMs until endMs &&
                    (filter.accountId == null || tx.accountId == filter.accountId) &&
                    (filter.categoryId == null || tx.categoryId == filter.categoryId)
            }
            val inc = bucketTx.filter { it.kind == TransactionKind.INCOME }.sumOf { it.amount.minorUnits }
            val exp = bucketTx.filter { it.kind == TransactionKind.EXPENSE }.sumOf { it.amount.minorUnits }
            val label = "W-${offset.let { if (it == 0) "Now" else "${it}w" }}"
            CashFlowPoint(label = label, incomeMinor = inc, expenseMinor = exp)
        }
    }

    private fun detectAnomalies(
        filtered: List<TransactionItem>,
        currency: CurrencyCode,
    ): List<SpendingAnomaly> {
        val expenses = filtered.filter { it.kind == TransactionKind.EXPENSE }
        val byCategory = expenses.groupBy { it.categoryId }
        val anomalies = mutableListOf<SpendingAnomaly>()

        for ((_, list) in byCategory) {
            if (list.size < 2) continue
            val avgMinor = list.sumOf { it.amount.minorUnits } / list.size.toLong()
            if (avgMinor <= 0L) continue
            for (tx in list) {
                // Flag when transaction is > 1.5x the category average using integer math (2 * amount > 3 * avg)
                if (tx.amount.minorUnits * 2L > avgMinor * 3L) {
                    val avgMoney = Money(avgMinor, currency)
                    anomalies.add(
                        SpendingAnomaly(
                            transactionId = tx.id,
                            title = tx.title,
                            categoryName = tx.categoryName,
                            amount = tx.amount,
                            categoryAverage = avgMoney,
                            reason = "${tx.amount.format()} is >50% above ${tx.categoryName} average (${avgMoney.format()}).",
                        ),
                    )
                }
            }
        }
        return anomalies.sortedByDescending { it.amount.minorUnits }.take(5)
    }

    private fun detectRecurringExpenses(
        allCurrencyTx: List<TransactionItem>,
        currency: CurrencyCode,
    ): List<RecurringExpenseInsight> = allCurrencyTx
        .filter { it.kind == TransactionKind.EXPENSE }
        .groupBy { it.title.trim().lowercase() }
        .filter { (_, list) -> list.size >= 2 }
        .map { (_, list) ->
            val avgMinor = list.sumOf { it.amount.minorUnits } / list.size.toLong()
            val avg = Money(avgMinor, currency)
            RecurringExpenseInsight(
                title = list.first().title,
                categoryName = list.first().categoryName,
                occurrences = list.size,
                averageAmount = avg,
                estimatedMonthlyCost = avg,
            )
        }
        .sortedByDescending { it.averageAmount.minorUnits }
        .take(6)

    fun resolveDateWindow(
        filter: AnalyticsFilter,
        nowEpochMs: Long,
        timeZone: TimeZone,
    ): Pair<Long, Long> {
        val today = Instant.fromEpochMilliseconds(nowEpochMs).toLocalDateTime(timeZone).date
        val tomorrowStartMs = today.plus(1, DateTimeUnit.DAY).atStartOfDayIn(timeZone).toEpochMilliseconds()

        return when (filter.dateRange) {
            AnalyticsDateRange.THIS_WEEK -> {
                val monday = today.minus(today.dayOfWeek.ordinal, DateTimeUnit.DAY)
                monday.atStartOfDayIn(timeZone).toEpochMilliseconds() to tomorrowStartMs
            }
            AnalyticsDateRange.THIS_MONTH -> {
                val start = LocalDate(today.year, today.monthNumber, 1)
                start.atStartOfDayIn(timeZone).toEpochMilliseconds() to tomorrowStartMs
            }
            AnalyticsDateRange.LAST_MONTH -> {
                val thisMonthStart = LocalDate(today.year, today.monthNumber, 1)
                val lastMonthStart = thisMonthStart.minus(1, DateTimeUnit.MONTH)
                lastMonthStart.atStartOfDayIn(timeZone).toEpochMilliseconds() to
                    thisMonthStart.atStartOfDayIn(timeZone).toEpochMilliseconds()
            }
            AnalyticsDateRange.LAST_3_MONTHS -> {
                val start = LocalDate(today.year, today.monthNumber, 1).minus(2, DateTimeUnit.MONTH)
                start.atStartOfDayIn(timeZone).toEpochMilliseconds() to tomorrowStartMs
            }
            AnalyticsDateRange.LAST_6_MONTHS -> {
                val start = LocalDate(today.year, today.monthNumber, 1).minus(5, DateTimeUnit.MONTH)
                start.atStartOfDayIn(timeZone).toEpochMilliseconds() to tomorrowStartMs
            }
            AnalyticsDateRange.THIS_YEAR -> {
                val start = LocalDate(today.year, 1, 1)
                start.atStartOfDayIn(timeZone).toEpochMilliseconds() to tomorrowStartMs
            }
            AnalyticsDateRange.CUSTOM -> {
                val s = filter.customStartEpochMs ?: LocalDate(today.year, today.monthNumber, 1)
                    .atStartOfDayIn(timeZone).toEpochMilliseconds()
                val e = filter.customEndEpochMs ?: tomorrowStartMs
                if (s <= e) s to e else e to s
            }
        }
    }
}
