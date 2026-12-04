package com.pocketpilot.domain.goals

import com.pocketpilot.core.money.CurrencyCode
import com.pocketpilot.core.money.Money
import com.pocketpilot.core.money.sumOrZero
import kotlinx.datetime.Instant
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

enum class GoalTemplate(
    val label: String,
    val defaultTitle: String,
    val defaultDescription: String,
    val suggestedTargetMajor: Long,
) {
    EMERGENCY_FUND("Emergency Fund", "Emergency Fund (6 Months)", "Liquid safety net for unexpected expenses", 300_000L),
    LAPTOP("New Laptop", "Workstation Laptop", "Upgrade work machine without taking debt", 110_000L),
    PHONE("New Phone", "Smartphone Upgrade", "Dedicated fund for next phone upgrade", 65_000L),
    EDUCATION("Education", "Course & Certification", "Upskilling and learning fund", 50_000L),
    TRAVEL("Travel", "Annual Trip", "Planned travel & flights fund", 75_000L),
    CAR("New Car", "Vehicle Fund", "Down payment or car purchase fund", 500_000L),
    HOUSE("House", "Home Down Payment", "Long-term housing reserve", 1_500_000L),
    CUSTOM("Custom", "", "", 25_000L);

    companion object {
        fun fromString(raw: String): GoalTemplate =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: CUSTOM
    }
}

enum class GoalPriority(val rank: Int, val label: String) {
    HIGH(1, "High"),
    MEDIUM(2, "Medium"),
    LOW(3, "Low");

    companion object {
        fun fromRank(rank: Int): GoalPriority =
            entries.firstOrNull { it.rank == rank } ?: MEDIUM
    }
}

enum class GoalStatus(val label: String) {
    ACTIVE("Active"),
    PAUSED("Paused"),
    COMPLETED("Completed"),
    ARCHIVED("Archived");

    companion object {
        fun fromString(raw: String): GoalStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: ACTIVE
    }
}

enum class ContributionFrequency(val label: String) {
    MONTHLY("Monthly"),
    WEEKLY("Weekly");

    companion object {
        fun fromString(raw: String): ContributionFrequency =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: MONTHLY
    }
}

enum class GoalMilestone(val label: String, val thresholdBps: Int) {
    STARTED_25("25% Milestone", 2_500),
    HALFWAY_50("50% Halfway", 5_000),
    ALMOST_75("75% Almost There", 7_500),
    COMPLETED_100("100% Goal Reached", 10_000),
}

data class SavingsGoal(
    val id: String,
    val title: String,
    val description: String = "",
    val template: GoalTemplate = GoalTemplate.CUSTOM,
    val targetAmount: Money,
    val currentSavedAmount: Money,
    val targetDateEpochMs: Long? = null,
    val contributionFrequency: ContributionFrequency = ContributionFrequency.MONTHLY,
    val plannedContribution: Money,
    val priority: GoalPriority = GoalPriority.MEDIUM,
    val status: GoalStatus = GoalStatus.ACTIVE,
    val createdAtEpochMs: Long = 0L,
)

data class GoalContribution(
    val id: String,
    val goalId: String,
    val accountId: String,
    val accountName: String,
    val amount: Money,
    val note: String = "",
    val contributedAtEpochMs: Long,
)

data class GoalEvaluation(
    val goal: SavingsGoal,
    val progressBasisPoints: Int,
    val remainingAmount: Money,
    val actualMonthlyPace: Money,
    val estimatedMonthsRemaining: Int?,
    val estimatedCompletionEpochMs: Long?,
    val estimatedCompletionLabel: String,
    val highestMilestone: GoalMilestone?,
    val contributions: List<GoalContribution>,
) {
    val progressPercent: Int get() = (progressBasisPoints / 100).coerceIn(0, 100)
}

object SavingsGoalEngine {

    private const val DAY_MS = 86_400_000L
    private const val MONTH_MS = 30L * DAY_MS

    fun evaluate(
        goal: SavingsGoal,
        contributions: List<GoalContribution>,
        nowEpochMs: Long,
        timeZone: TimeZone = TimeZone.UTC,
    ): GoalEvaluation {
        val currency = goal.targetAmount.currency
        val goalContribs = contributions
            .filter { it.goalId == goal.id && it.amount.currency == currency }
            .sortedByDescending { it.contributedAtEpochMs }

        val remaining = (goal.targetAmount - goal.currentSavedAmount).let {
            if (it.isNegative) Money.zero(currency) else it
        }

        val progressBps = if (goal.targetAmount.isPositive) {
            goal.currentSavedAmount.ratioBasisPointsOf(goal.targetAmount).coerceIn(0, 10_000)
        } else {
            0
        }

        val milestone = GoalMilestone.entries
            .filter { progressBps >= it.thresholdBps }
            .maxByOrNull { it.thresholdBps }

        // Compute actual monthly pace from recorded contributions; fallback to planned target if none yet
        val totalContributed = goalContribs.map { it.amount }.sumOrZero(currency)
        val actualMonthlyPace = if (goalContribs.isNotEmpty()) {
            val earliest = goalContribs.minOf { it.contributedAtEpochMs }
            val elapsedDays = ((nowEpochMs - earliest) / DAY_MS).coerceAtLeast(30L)
            val monthsElapsed = (elapsedDays / 30L).coerceAtLeast(1L)
            Money(totalContributed.minorUnits / monthsElapsed, currency)
        } else {
            when (goal.contributionFrequency) {
                ContributionFrequency.MONTHLY -> goal.plannedContribution
                ContributionFrequency.WEEKLY -> goal.plannedContribution * 4L
            }
        }

        val (monthsRemaining, estCompletionMs, estLabel) = when {
            remaining.isZero || goal.status == GoalStatus.COMPLETED -> Triple(0, nowEpochMs, "Completed")
            goal.status == GoalStatus.PAUSED -> Triple(null, null, "Paused")
            goal.status == GoalStatus.ARCHIVED -> Triple(null, null, "Archived")
            actualMonthlyPace.minorUnits <= 0L -> Triple(null, null, "Set a contribution target")
            else -> {
                val months = ((remaining.minorUnits + actualMonthlyPace.minorUnits - 1L) / actualMonthlyPace.minorUnits)
                    .toInt()
                    .coerceAtLeast(1)
                val estMs = nowEpochMs + months.toLong() * MONTH_MS
                val estDate = Instant.fromEpochMilliseconds(estMs).toLocalDateTime(timeZone).date
                val label = "${estDate.month.name.take(3).lowercase().replaceFirstChar { it.uppercase() }} ${estDate.year} (~$months mo)"
                Triple(months, estMs, label)
            }
        }

        return GoalEvaluation(
            goal = goal,
            progressBasisPoints = progressBps,
            remainingAmount = remaining,
            actualMonthlyPace = actualMonthlyPace,
            estimatedMonthsRemaining = monthsRemaining,
            estimatedCompletionEpochMs = estCompletionMs,
            estimatedCompletionLabel = estLabel,
            highestMilestone = milestone,
            contributions = goalContribs,
        )
    }

    fun totalSavedAcrossActiveGoals(
        goals: List<SavingsGoal>,
        currency: CurrencyCode,
    ): Money = goals
        .filter { it.status != GoalStatus.ARCHIVED && it.currentSavedAmount.currency == currency }
        .map { it.currentSavedAmount }
        .sumOrZero(currency)
}
