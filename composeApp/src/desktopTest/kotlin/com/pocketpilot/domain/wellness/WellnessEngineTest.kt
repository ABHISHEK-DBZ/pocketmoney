package com.pocketpilot.domain.wellness

import com.pocketpilot.core.money.CurrencyCode
import com.pocketpilot.core.money.Money
import com.pocketpilot.domain.analytics.AnalyticsReport
import com.pocketpilot.domain.budget.BudgetOverview
import com.pocketpilot.domain.goals.GoalEvaluation
import com.pocketpilot.domain.goals.GoalStatus
import com.pocketpilot.domain.goals.GoalTemplate
import com.pocketpilot.domain.goals.SavingsGoal
import com.pocketpilot.domain.goals.SavingsGoalEngine
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class WellnessEngineTest {

    @Test
    fun wellnessScoreIsExplainableAndIncludesNonCreditScoreDisclaimer() {
        val inr = CurrencyCode.INR
        val analytics = AnalyticsReport(
            currency = inr,
            totalIncome = Money.ofMajor(100_000, inr),
            totalExpenses = Money.ofMajor(65_000, inr),
            netSavings = Money.ofMajor(35_000, inr),
            savingsRatePercent = 35,
            monthlyCashFlow = emptyList(),
            weeklyCashFlow = emptyList(),
            categoryBreakdown = emptyList(),
            accountBreakdown = emptyList(),
            spendingAnomalies = emptyList(),
            recurringExpenses = emptyList(),
            budgetComparisons = emptyList(),
            projectedMonthlyIncome = Money.ofMajor(100_000, inr),
            projectedMonthlyExpense = Money.ofMajor(65_000, inr),
            projectedMonthlySavings = Money.ofMajor(35_000, inr),
            excludedOtherCurrencyCount = 0,
        )
        val budgets = BudgetOverview(
            currency = inr,
            totalEffectiveLimit = Money.ofMajor(50_000, inr),
            totalSpent = Money.ofMajor(30_000, inr),
            totalRemaining = Money.ofMajor(20_000, inr),
            overallUtilizationBasisPoints = 6_000,
            warningCount = 0,
            exceededCount = 0,
            evaluations = emptyList(),
        )
        val goal = SavingsGoal(
            id = "g-emg",
            title = "Emergency Fund",
            template = GoalTemplate.EMERGENCY_FUND,
            targetAmount = Money.ofMajor(100_000, inr),
            currentSavedAmount = Money.ofMajor(80_000, inr),
            plannedContribution = Money.ofMajor(10_000, inr),
            status = GoalStatus.ACTIVE,
        )
        val goalEval: GoalEvaluation = SavingsGoalEngine.evaluate(goal, emptyList(), 1_700_000_000_000L)

        val report = WellnessEngine.evaluate(analytics, budgets, listOf(goalEval), inr)

        assertTrue(report.totalScore in 0..100)
        assertEquals(4, report.factors.size)
        assertEquals(100, report.factors.sumOf { it.maxScore })
        assertTrue(report.milestones.any { it.title == "20% Savings Rate" && it.achieved })
        assertTrue(report.milestones.any { it.title == "Emergency Fund 50%+ Funded" && it.achieved })
        assertTrue(report.disclaimer.contains("Not a credit score", ignoreCase = true))
    }

    @Test
    fun lowSavingsAndMissingEmergencyGoalGenerateSupportiveRecommendations() {
        val inr = CurrencyCode.INR
        val analytics = AnalyticsReport(
            currency = inr,
            totalIncome = Money.ofMajor(40_000, inr),
            totalExpenses = Money.ofMajor(39_000, inr),
            netSavings = Money.ofMajor(1_000, inr),
            savingsRatePercent = 2,
            monthlyCashFlow = emptyList(),
            weeklyCashFlow = emptyList(),
            categoryBreakdown = emptyList(),
            accountBreakdown = emptyList(),
            spendingAnomalies = emptyList(),
            recurringExpenses = emptyList(),
            budgetComparisons = emptyList(),
            projectedMonthlyIncome = Money.ofMajor(40_000, inr),
            projectedMonthlyExpense = Money.ofMajor(39_000, inr),
            projectedMonthlySavings = Money.ofMajor(1_000, inr),
            excludedOtherCurrencyCount = 0,
        )
        val budgets = BudgetOverview(
            currency = inr,
            totalEffectiveLimit = Money.ofMajor(20_000, inr),
            totalSpent = Money.ofMajor(22_000, inr),
            totalRemaining = Money.ofMajor(-2_000, inr),
            overallUtilizationBasisPoints = 11_000,
            warningCount = 0,
            exceededCount = 1,
            evaluations = emptyList(),
        )

        val report = WellnessEngine.evaluate(analytics, budgets, emptyList(), inr)
        assertTrue(report.recommendations.any { it.contains("20% savings rate") })
        assertTrue(report.recommendations.any { it.contains("Emergency Fund") })
        assertTrue(report.recommendations.any { it.contains("exceeded 100%") })
    }
}
