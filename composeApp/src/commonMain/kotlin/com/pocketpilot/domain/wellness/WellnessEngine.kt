package com.pocketpilot.domain.wellness

import com.pocketpilot.core.money.CurrencyCode
import com.pocketpilot.core.money.Money
import com.pocketpilot.domain.analytics.AnalyticsReport
import com.pocketpilot.domain.budget.BudgetAlertLevel
import com.pocketpilot.domain.budget.BudgetOverview
import com.pocketpilot.domain.goals.GoalEvaluation
import com.pocketpilot.domain.goals.GoalStatus
import com.pocketpilot.domain.goals.GoalTemplate

data class WellnessFactor(
    val name: String,
    val score: Int,
    val maxScore: Int,
    val explanation: String,
)

data class WellnessMilestone(
    val title: String,
    val achieved: Boolean,
    val detail: String,
)

data class SavingChallenge(
    val title: String,
    val progressPercent: Int,
    val statusLabel: String,
)

data class WellnessReport(
    val totalScore: Int,
    val bandLabel: String,
    val factors: List<WellnessFactor>,
    val milestones: List<WellnessMilestone>,
    val challenges: List<SavingChallenge>,
    val recommendations: List<String>,
    val disclaimer: String,
)

object WellnessEngine {

    const val DISCLAIMER =
        "Educational habit indicator calculated transparently from your recorded budgets, savings, and goals. " +
            "Not a credit score, bank score, or official financial rating."

    fun evaluate(
        analytics: AnalyticsReport,
        budgetOverview: BudgetOverview,
        goalEvaluations: List<GoalEvaluation>,
        currency: CurrencyCode,
    ): WellnessReport {
        // Factor 1: Savings Rate (0..25)
        val savingsScore = when {
            analytics.totalIncome.isZero && analytics.totalExpenses.isZero -> 12
            analytics.savingsRatePercent >= 20 -> 25
            analytics.savingsRatePercent >= 10 -> 18
            analytics.savingsRatePercent > 0 -> 12
            else -> 5
        }
        val savingsFactor = WellnessFactor(
            name = "Monthly Savings Rate",
            score = savingsScore,
            maxScore = 25,
            explanation = if (analytics.totalIncome.isZero) {
                "No income recorded in this window yet; baseline habit points applied."
            } else {
                "Saving ${analytics.savingsRatePercent}% of recorded income (${analytics.netSavings.format()})."
            },
        )

        // Factor 2: Budget Consistency (0..25)
        val evals = budgetOverview.evaluations
        val budgetScore = if (evals.isEmpty()) {
            12
        } else {
            val okCount = evals.count { it.alertLevel == BudgetAlertLevel.OK }
            val warnCount = evals.count { it.alertLevel == BudgetAlertLevel.WARNING_80 }
            ((okCount * 25 + warnCount * 16) / evals.size).coerceIn(4, 25)
        }
        val budgetFactor = WellnessFactor(
            name = "Budget Consistency",
            score = budgetScore,
            maxScore = 25,
            explanation = if (evals.isEmpty()) {
                "Create category budgets to unlock full budget consistency tracking."
            } else {
                "${evals.count { it.alertLevel == BudgetAlertLevel.OK }} of ${evals.size} budgets are comfortably within limit."
            },
        )

        // Factor 3: Emergency Fund Progress (0..25)
        val emergencyGoal = goalEvaluations.firstOrNull {
            it.goal.template == GoalTemplate.EMERGENCY_FUND && it.goal.status != GoalStatus.ARCHIVED
        }
        val emergencyScore = if (emergencyGoal != null) {
            ((emergencyGoal.progressPercent * 25) / 100).coerceIn(5, 25)
        } else {
            if (analytics.netSavings.isPositive) 10 else 5
        }
        val emergencyFactor = WellnessFactor(
            name = "Emergency Cushion",
            score = emergencyScore,
            maxScore = 25,
            explanation = if (emergencyGoal != null) {
                "${emergencyGoal.goal.title} is ${emergencyGoal.progressPercent}% funded."
            } else {
                "Adding an Emergency Fund goal helps build resilience against irregular income."
            },
        )

        // Factor 4: Goal Habit & Spending Discipline (0..25)
        val activeGoals = goalEvaluations.filter { it.goal.status == GoalStatus.ACTIVE || it.goal.status == GoalStatus.COMPLETED }
        val hasContributions = activeGoals.any { it.contributions.isNotEmpty() || it.goal.currentSavedAmount.isPositive }
        val anomalyPenalty = if (analytics.spendingAnomalies.size >= 2) 4 else 0
        val habitScore = (
            (if (activeGoals.isNotEmpty()) 15 else 6) +
                (if (hasContributions) 10 else 0) -
                anomalyPenalty
            ).coerceIn(4, 25)
        val habitFactor = WellnessFactor(
            name = "Savings Habit & Discipline",
            score = habitScore,
            maxScore = 25,
            explanation = "${activeGoals.size} active/completed goals; ${analytics.spendingAnomalies.size} spending anomalies detected.",
        )

        val totalScore = (savingsScore + budgetScore + emergencyScore + habitScore).coerceIn(0, 100)
        val bandLabel = when {
            totalScore >= 80 -> "Strong Momentum"
            totalScore >= 60 -> "Steady Progress"
            totalScore >= 40 -> "Building Habits"
            else -> "Getting Started"
        }

        val milestones = listOf(
            WellnessMilestone(
                title = "Positive Monthly Cash Flow",
                achieved = analytics.netSavings.isPositive,
                detail = if (analytics.netSavings.isPositive) "Saved ${analytics.netSavings.format()} this period." else "Aim to keep expenses below income.",
            ),
            WellnessMilestone(
                title = "20% Savings Rate",
                achieved = analytics.savingsRatePercent >= 20,
                detail = "Current savings rate: ${analytics.savingsRatePercent}%.",
            ),
            WellnessMilestone(
                title = "Emergency Fund 50%+ Funded",
                achieved = (emergencyGoal?.progressPercent ?: 0) >= 50,
                detail = emergencyGoal?.let { "${it.progressPercent}% of ${it.goal.targetAmount.format()}." }
                    ?: "Create an Emergency Fund goal to track this milestone.",
            ),
            WellnessMilestone(
                title = "Zero Over-Limit Budgets",
                achieved = evals.isNotEmpty() && budgetOverview.exceededCount == 0,
                detail = if (evals.isEmpty()) "No budgets configured yet." else "${budgetOverview.exceededCount} budgets exceeded.",
            ),
        )

        val challenges = listOf(
            SavingChallenge(
                title = "20% Monthly Savings Challenge",
                progressPercent = ((analytics.savingsRatePercent.coerceAtLeast(0) * 100) / 20).coerceIn(0, 100),
                statusLabel = if (analytics.savingsRatePercent >= 20) "Completed" else "${analytics.savingsRatePercent}% / 20%",
            ),
            SavingChallenge(
                title = "Budget Discipline Streak",
                progressPercent = if (evals.isEmpty()) 0 else ((evals.count { it.alertLevel != BudgetAlertLevel.EXCEEDED_100 } * 100) / evals.size),
                statusLabel = if (evals.isEmpty()) "Add a budget" else "${evals.count { it.alertLevel != BudgetAlertLevel.EXCEEDED_100 }}/${evals.size} within cap",
            ),
        )

        val recommendations = buildList {
            if (analytics.savingsRatePercent < 20 && analytics.totalIncome.isPositive) {
                val targetSave = analytics.totalIncome.percentageBasisPoints(2_000)
                add("Aiming for a 20% savings rate means setting aside ${targetSave.format()} per period.")
            }
            if (budgetOverview.exceededCount > 0) {
                add("${budgetOverview.exceededCount} budget(s) exceeded 100%. Review top spending categories in Analytics.")
            }
            if (emergencyGoal == null) {
                add("Create an Emergency Fund goal using the built-in template to strengthen your safety net.")
            }
            if (isEmpty()) {
                add("Great consistency! Consider automating a monthly contribution to your highest-priority goal.")
            }
        }

        return WellnessReport(
            totalScore = totalScore,
            bandLabel = bandLabel,
            factors = listOf(savingsFactor, budgetFactor, emergencyFactor, habitFactor),
            milestones = milestones,
            challenges = challenges,
            recommendations = recommendations,
            disclaimer = DISCLAIMER,
        )
    }
}
