package com.pocketpilot.domain.budget

import com.pocketpilot.core.money.CurrencyCode
import com.pocketpilot.core.money.Money
import com.pocketpilot.core.money.sumOrZero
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

enum class BudgetPeriod(val label: String) {
    MONTHLY("Monthly"),
    WEEKLY("Weekly");

    companion object {
        fun fromString(raw: String): BudgetPeriod =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: MONTHLY
    }
}

enum class BudgetAlertLevel {
    OK,
    WARNING_80,
    EXCEEDED_100,
}

data class BudgetDefinition(
    val id: String,
    val name: String,
    val categoryId: String?,
    val categoryName: String?,
    val categoryColorHex: Long?,
    val period: BudgetPeriod,
    val baseLimit: Money,
    val rolloverEnabled: Boolean,
    val createdAtEpochMs: Long,
)

data class BudgetEvaluation(
    val definition: BudgetDefinition,
    val effectiveLimit: Money,
    val rolloverBonus: Money,
    val spent: Money,
    val remaining: Money,
    val previousPeriodSpent: Money,
    val utilizationBasisPoints: Int, // 8000 = 80.00%, 10000 = 100.00%
    val alertLevel: BudgetAlertLevel,
    val recommendation: String,
) {
    val utilizationPercent: Int get() = utilizationBasisPoints / 100
}

data class BudgetOverview(
    val currency: CurrencyCode,
    val totalEffectiveLimit: Money,
    val totalSpent: Money,
    val totalRemaining: Money,
    val overallUtilizationBasisPoints: Int,
    val warningCount: Int,
    val exceededCount: Int,
    val evaluations: List<BudgetEvaluation>,
)

object BudgetEngine {

    private val excludedTags = setOf("internal-transfer", "credit-card-payment", "card-settlement")

    /**
     * Evaluates all budgets deterministically using integer minor units.
     * Excludes internal transfers and credit-card payment settlements to prevent double counting.
     */
    fun evaluateAll(
        budgets: List<BudgetDefinition>,
        transactions: List<TransactionItem>,
        nowEpochMs: Long,
        currency: CurrencyCode,
        timeZone: TimeZone = TimeZone.UTC,
    ): BudgetOverview {
        val eligibleExpenses = transactions.filter { tx ->
            tx.kind == TransactionKind.EXPENSE &&
                tx.amount.currency == currency &&
                !isTransferOrCardPayment(tx)
        }

        val evaluations = budgets
            .filter { it.baseLimit.currency == currency }
            .map { budget ->
                evaluateSingle(budget, eligibleExpenses, nowEpochMs, timeZone)
            }

        val totalLimit = evaluations.map { it.effectiveLimit }.sumOrZero(currency)
        val totalSpent = evaluations.map { it.spent }.sumOrZero(currency)
        val totalRemaining = totalLimit - totalSpent
        val overallBps = if (totalLimit.isPositive) totalSpent.ratioBasisPointsOf(totalLimit) else 0

        return BudgetOverview(
            currency = currency,
            totalEffectiveLimit = totalLimit,
            totalSpent = totalSpent,
            totalRemaining = totalRemaining,
            overallUtilizationBasisPoints = overallBps,
            warningCount = evaluations.count { it.alertLevel == BudgetAlertLevel.WARNING_80 },
            exceededCount = evaluations.count { it.alertLevel == BudgetAlertLevel.EXCEEDED_100 },
            evaluations = evaluations,
        )
    }

    fun evaluateSingle(
        budget: BudgetDefinition,
        eligibleExpenses: List<TransactionItem>,
        nowEpochMs: Long,
        timeZone: TimeZone = TimeZone.UTC,
    ): BudgetEvaluation {
        val currency = budget.baseLimit.currency
        val (currentStart, currentEnd, prevStart, prevEnd) = periodWindows(budget.period, nowEpochMs, timeZone)

        val categoryMatches: (TransactionItem) -> Boolean = { tx ->
            budget.categoryId == null || tx.categoryId == budget.categoryId
        }

        val currentSpent = eligibleExpenses
            .filter { it.occurredAtEpochMs in currentStart until currentEnd && categoryMatches(it) }
            .map { it.amount }
            .sumOrZero(currency)

        val previousSpent = eligibleExpenses
            .filter { it.occurredAtEpochMs in prevStart until prevEnd && categoryMatches(it) }
            .map { it.amount }
            .sumOrZero(currency)

        val rolloverBonus = if (budget.rolloverEnabled) {
            val surplus = budget.baseLimit - previousSpent
            if (surplus.isPositive) surplus else Money.zero(currency)
        } else {
            Money.zero(currency)
        }

        val effectiveLimit = budget.baseLimit + rolloverBonus
        val remaining = effectiveLimit - currentSpent
        val utilizationBps = if (effectiveLimit.isPositive) {
            currentSpent.ratioBasisPointsOf(effectiveLimit)
        } else {
            0
        }

        val alertLevel = when {
            utilizationBps >= 10_000 -> BudgetAlertLevel.EXCEEDED_100
            utilizationBps >= 8_000 -> BudgetAlertLevel.WARNING_80
            else -> BudgetAlertLevel.OK
        }

        val recommendation = buildRecommendation(
            budget = budget,
            spent = currentSpent,
            effectiveLimit = effectiveLimit,
            previousSpent = previousSpent,
            utilizationBps = utilizationBps,
            alertLevel = alertLevel,
        )

        return BudgetEvaluation(
            definition = budget,
            effectiveLimit = effectiveLimit,
            rolloverBonus = rolloverBonus,
            spent = currentSpent,
            remaining = remaining,
            previousPeriodSpent = previousSpent,
            utilizationBasisPoints = utilizationBps,
            alertLevel = alertLevel,
            recommendation = recommendation,
        )
    }

    fun isTransferOrCardPayment(tx: TransactionItem): Boolean {
        if (tx.tags.any { it.lowercase() in excludedTags }) return true
        val lower = tx.title.lowercase()
        return lower.contains("credit card payment") ||
            lower.contains("cc bill payment") ||
            lower.contains("internal transfer")
    }

    private fun buildRecommendation(
        budget: BudgetDefinition,
        spent: Money,
        effectiveLimit: Money,
        previousSpent: Money,
        utilizationBps: Int,
        alertLevel: BudgetAlertLevel,
    ): String = when (alertLevel) {
        BudgetAlertLevel.EXCEEDED_100 -> {
            val over = spent - effectiveLimit
            "Exceeded ${budget.name} by ${over.format()}. Pause non-essential spending or raise limit."
        }
        BudgetAlertLevel.WARNING_80 -> {
            val rem = effectiveLimit - spent
            "At ${utilizationBps / 100}% of ${budget.name}. ${rem.format()} remaining for this ${budget.period.label.lowercase()}."
        }
        BudgetAlertLevel.OK -> when {
            previousSpent.isPositive && spent > previousSpent ->
                "On track (${utilizationBps / 100}%), though trending above last period (${previousSpent.format()})."
            utilizationBps < 4_000 && previousSpent.isPositive && previousSpent < budget.baseLimit.percentageBasisPoints(6_000) ->
                "Consistently under budget. Consider moving surplus to a savings goal."
            else ->
                "Healthy pace at ${utilizationBps / 100}% utilization."
        }
    }

    private data class PeriodWindows(
        val currentStartMs: Long,
        val currentEndMs: Long,
        val previousStartMs: Long,
        val previousEndMs: Long,
    )

    private fun periodWindows(
        period: BudgetPeriod,
        nowEpochMs: Long,
        timeZone: TimeZone,
    ): PeriodWindows {
        val today = Instant.fromEpochMilliseconds(nowEpochMs).toLocalDateTime(timeZone).date
        return when (period) {
            BudgetPeriod.MONTHLY -> {
                val curStart = LocalDate(today.year, today.monthNumber, 1)
                val curEnd = curStart.plus(1, DateTimeUnit.MONTH)
                val prevStart = curStart.minus(1, DateTimeUnit.MONTH)
                PeriodWindows(
                    currentStartMs = curStart.atStartOfDayIn(timeZone).toEpochMilliseconds(),
                    currentEndMs = curEnd.atStartOfDayIn(timeZone).toEpochMilliseconds(),
                    previousStartMs = prevStart.atStartOfDayIn(timeZone).toEpochMilliseconds(),
                    previousEndMs = curStart.atStartOfDayIn(timeZone).toEpochMilliseconds(),
                )
            }
            BudgetPeriod.WEEKLY -> {
                val daysFromMonday = today.dayOfWeek.ordinal // Monday = 0
                val curStart = today.minus(daysFromMonday, DateTimeUnit.DAY)
                val curEnd = curStart.plus(7, DateTimeUnit.DAY)
                val prevStart = curStart.minus(7, DateTimeUnit.DAY)
                PeriodWindows(
                    currentStartMs = curStart.atStartOfDayIn(timeZone).toEpochMilliseconds(),
                    currentEndMs = curEnd.atStartOfDayIn(timeZone).toEpochMilliseconds(),
                    previousStartMs = prevStart.atStartOfDayIn(timeZone).toEpochMilliseconds(),
                    previousEndMs = curStart.atStartOfDayIn(timeZone).toEpochMilliseconds(),
                )
            }
        }
    }
}
