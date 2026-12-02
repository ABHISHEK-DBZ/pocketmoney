package com.pocketpilot.domain.simulator

import com.pocketpilot.core.money.CurrencyCode
import com.pocketpilot.core.money.Money
import com.pocketpilot.core.ui.charts.CashFlowPoint
import com.pocketpilot.domain.goals.GoalContribution
import com.pocketpilot.domain.goals.SavingsGoal
import com.pocketpilot.domain.goals.SavingsGoalEngine

enum class ScenarioType(val label: String) {
    MONTHLY_SAVINGS("Monthly Savings"),
    EXPENSE_INCREASE("Expense Increase"),
    INCOME_REDUCTION("Income Reduction"),
    LARGE_PURCHASE("Large Purchase"),
    EMERGENCY_FUND("Emergency Fund"),
    GOAL_PROJECTION("Goal Projection"),
}

data class SimulatorBaseline(
    val currency: CurrencyCode,
    val availableBalance: Money,
    val monthlyIncome: Money,
    val monthlyExpenses: Money,
    val reserveBuffer: Money,
) {
    val monthlySavings: Money get() = monthlyIncome - monthlyExpenses
}

data class ScenarioResult(
    val scenarioType: ScenarioType,
    val title: String,
    val isEstimate: Boolean = true,
    val baselineSummary: String,
    val simulatedSummary: String,
    val baselineMetric: Money,
    val simulatedMetric: Money,
    val deltaMetric: Money,
    val warningMessage: String? = null,
    val explanation: String,
    val projectionChart: List<CashFlowPoint> = emptyList(),
)

object WhatIfSimulator {

    fun simulateMonthlySavings(
        baseline: SimulatorBaseline,
        proposedMonthlySavings: Money,
        targetAmount: Money,
    ): ScenarioResult {
        requireSameCurrency(baseline.currency, proposedMonthlySavings, targetAmount)
        require(!proposedMonthlySavings.isNegative) { "Monthly savings cannot be negative" }
        require(targetAmount.isPositive) { "Target amount must be positive" }

        val baseMonths = monthsToReach(targetAmount, baseline.monthlySavings)
        val simMonths = monthsToReach(targetAmount, proposedMonthlySavings)
        val delta = proposedMonthlySavings - baseline.monthlySavings

        val chart = (1..6).map { m ->
            CashFlowPoint(
                label = "M$m",
                incomeMinor = (proposedMonthlySavings * m.toLong()).minorUnits,
                expenseMinor = (baseline.monthlySavings.let { if (it.isPositive) it * m.toLong() else Money.zero(baseline.currency) }).minorUnits,
            )
        }

        val warning = if (proposedMonthlySavings > baseline.monthlyIncome) {
            "Proposed monthly savings exceed your baseline monthly income."
        } else null

        return ScenarioResult(
            scenarioType = ScenarioType.MONTHLY_SAVINGS,
            title = "Monthly Savings Projection (Estimate)",
            baselineSummary = "Current pace: ${baseline.monthlySavings.format()}/mo (${baseMonths?.let { "~$it mo" } ?: "N/A"})",
            simulatedSummary = "Simulated pace: ${proposedMonthlySavings.format()}/mo (${simMonths?.let { "~$it mo" } ?: "N/A"})",
            baselineMetric = baseline.monthlySavings,
            simulatedMetric = proposedMonthlySavings,
            deltaMetric = delta,
            warningMessage = warning,
            explanation = "Saving ${proposedMonthlySavings.format()}/mo toward ${targetAmount.format()} takes " +
                (simMonths?.let { "approximately $it month(s)." } ?: "indefinite time (0/mo)."),
            projectionChart = chart,
        )
    }

    fun simulateExpenseIncrease(
        baseline: SimulatorBaseline,
        increaseBasisPoints: Int, // 500 = 5%, 1000 = 10%, 2000 = 20%
    ): ScenarioResult {
        require(increaseBasisPoints >= 0) { "Increase percentage cannot be negative" }
        val extraExpense = baseline.monthlyExpenses.percentageBasisPoints(increaseBasisPoints)
        val newExpenses = baseline.monthlyExpenses + extraExpense
        val newMonthlySavings = baseline.monthlyIncome - newExpenses
        val delta = newMonthlySavings - baseline.monthlySavings

        val chart = (1..6).map { m ->
            CashFlowPoint(
                label = "M$m",
                incomeMinor = baseline.monthlyIncome.minorUnits,
                expenseMinor = newExpenses.minorUnits,
            )
        }

        val warning = if (newMonthlySavings.isNegative) {
            "A ${increaseBasisPoints / 100}% expense increase creates a monthly deficit of ${(-newMonthlySavings).format()}."
        } else null

        return ScenarioResult(
            scenarioType = ScenarioType.EXPENSE_INCREASE,
            title = "+${increaseBasisPoints / 100}% Expense Increase (Estimate)",
            baselineSummary = "Baseline expenses: ${baseline.monthlyExpenses.format()}/mo • Savings: ${baseline.monthlySavings.format()}/mo",
            simulatedSummary = "Simulated expenses: ${newExpenses.format()}/mo • Savings: ${newMonthlySavings.format()}/mo",
            baselineMetric = baseline.monthlySavings,
            simulatedMetric = newMonthlySavings,
            deltaMetric = delta,
            warningMessage = warning,
            explanation = "Expenses rise by ${extraExpense.format()}/mo, reducing monthly net savings by ${extraExpense.format()}.",
            projectionChart = chart,
        )
    }

    fun simulateIncomeReduction(
        baseline: SimulatorBaseline,
        reductionBasisPoints: Int,
    ): ScenarioResult {
        require(reductionBasisPoints in 0..10_000) { "Reduction must be between 0% and 100%" }
        val drop = baseline.monthlyIncome.percentageBasisPoints(reductionBasisPoints)
        val newIncome = baseline.monthlyIncome - drop
        val newSavings = newIncome - baseline.monthlyExpenses
        val delta = newSavings - baseline.monthlySavings

        val warning = if (newSavings.isNegative) {
            val deficit = -newSavings
            val runwayMonths = if (baseline.availableBalance.isPositive && deficit.isPositive) {
                baseline.availableBalance.minorUnits / deficit.minorUnits
            } else 0L
            "Monthly deficit of ${deficit.format()}. Current liquid balance covers ~$runwayMonths month(s) of shortfall."
        } else null

        val chart = (1..6).map { m ->
            CashFlowPoint(
                label = "M$m",
                incomeMinor = newIncome.minorUnits,
                expenseMinor = baseline.monthlyExpenses.minorUnits,
            )
        }

        return ScenarioResult(
            scenarioType = ScenarioType.INCOME_REDUCTION,
            title = "-${reductionBasisPoints / 100}% Income Reduction (Estimate)",
            baselineSummary = "Baseline income: ${baseline.monthlyIncome.format()}/mo • Savings: ${baseline.monthlySavings.format()}/mo",
            simulatedSummary = "Simulated income: ${newIncome.format()}/mo • Savings: ${newSavings.format()}/mo",
            baselineMetric = baseline.monthlyIncome,
            simulatedMetric = newIncome,
            deltaMetric = -drop,
            warningMessage = warning,
            explanation = "Income drops by ${drop.format()}/mo; monthly savings shift from ${baseline.monthlySavings.format()} to ${newSavings.format()}.",
            projectionChart = chart,
        )
    }

    fun simulateLargePurchase(
        baseline: SimulatorBaseline,
        purchaseAmount: Money,
    ): ScenarioResult {
        requireSameCurrency(baseline.currency, purchaseAmount)
        require(purchaseAmount.isPositive) { "Purchase amount must be positive" }

        val postPurchaseBalance = baseline.availableBalance - purchaseAmount
        val saveMonths = monthsToReach(purchaseAmount, baseline.monthlySavings)

        val warning = when {
            postPurchaseBalance.isNegative ->
                "Cash purchase exceeds available balance by ${(-postPurchaseBalance).format()}."
            postPurchaseBalance < baseline.reserveBuffer ->
                "Cash purchase drops liquid balance (${postPurchaseBalance.format()}) below your ${baseline.reserveBuffer.format()} reserve buffer."
            else -> null
        }

        val savingPlanText = saveMonths?.let { "or save for ~$it month(s) at ${baseline.monthlySavings.format()}/mo" }
            ?: "monthly savings are currently non-positive"

        return ScenarioResult(
            scenarioType = ScenarioType.LARGE_PURCHASE,
            title = "Large Purchase Affordability (Estimate)",
            baselineSummary = "Available balance: ${baseline.availableBalance.format()} (Reserve: ${baseline.reserveBuffer.format()})",
            simulatedSummary = "After ${purchaseAmount.format()} cash purchase: ${postPurchaseBalance.format()}",
            baselineMetric = baseline.availableBalance,
            simulatedMetric = postPurchaseBalance,
            deltaMetric = -purchaseAmount,
            warningMessage = warning,
            explanation = "Buying outright leaves ${postPurchaseBalance.format()}, $savingPlanText.",
        )
    }

    fun simulateEmergencyFund(
        baseline: SimulatorBaseline,
        targetMonths: Int,
        currentEmergencySaved: Money,
    ): ScenarioResult {
        require(targetMonths in 1..24) { "Target months must be between 1 and 24" }
        requireSameCurrency(baseline.currency, currentEmergencySaved)

        val targetFund = baseline.monthlyExpenses * targetMonths.toLong()
        val shortfall = (targetFund - currentEmergencySaved).let {
            if (it.isNegative) Money.zero(baseline.currency) else it
        }
        val monthlyFor12Mo = Money((shortfall.minorUnits + 11L) / 12L, baseline.currency)
        val coveredMonths = if (baseline.monthlyExpenses.isPositive) {
            currentEmergencySaved.minorUnits / baseline.monthlyExpenses.minorUnits
        } else 0L

        return ScenarioResult(
            scenarioType = ScenarioType.EMERGENCY_FUND,
            title = "Emergency Fund (${targetMonths}m Target, Estimate)",
            baselineSummary = "Current reserve: ${currentEmergencySaved.format()} (~$coveredMonths month(s) covered)",
            simulatedSummary = "Target (${targetMonths}m expenses): ${targetFund.format()} • Shortfall: ${shortfall.format()}",
            baselineMetric = currentEmergencySaved,
            simulatedMetric = targetFund,
            deltaMetric = shortfall,
            warningMessage = if (shortfall.isPositive && monthlyFor12Mo > baseline.monthlySavings) {
                "12-month target contribution (${monthlyFor12Mo.format()}/mo) exceeds current monthly savings."
            } else null,
            explanation = if (shortfall.isZero) {
                "Your emergency reserve already covers $targetMonths months of baseline expenses."
            } else {
                "Contribute ${monthlyFor12Mo.format()}/mo for 12 months to close the ${shortfall.format()} shortfall."
            },
        )
    }

    fun simulateGoalProjection(
        goal: SavingsGoal,
        contributions: List<GoalContribution>,
        simulatedMonthlyContribution: Money,
        nowEpochMs: Long,
    ): ScenarioResult {
        val currency = goal.targetAmount.currency
        requireSameCurrency(currency, simulatedMonthlyContribution)
        require(!simulatedMonthlyContribution.isNegative) { "Contribution cannot be negative" }

        val baselineEval = SavingsGoalEngine.evaluate(goal, contributions, nowEpochMs)
        val simulatedGoal = goal.copy(plannedContribution = simulatedMonthlyContribution)
        // Evaluate without historical pace override so simulated contribution drives projection
        val simulatedEval = SavingsGoalEngine.evaluate(simulatedGoal, emptyList(), nowEpochMs)

        val delta = simulatedMonthlyContribution - baselineEval.actualMonthlyPace

        return ScenarioResult(
            scenarioType = ScenarioType.GOAL_PROJECTION,
            title = "Goal Projection: ${goal.title} (Estimate)",
            baselineSummary = "Baseline: ${baselineEval.actualMonthlyPace.format()}/mo → ${baselineEval.estimatedCompletionLabel}",
            simulatedSummary = "Simulated: ${simulatedMonthlyContribution.format()}/mo → ${simulatedEval.estimatedCompletionLabel}",
            baselineMetric = baselineEval.actualMonthlyPace,
            simulatedMetric = simulatedMonthlyContribution,
            deltaMetric = delta,
            explanation = "Adjusting monthly contribution to ${simulatedMonthlyContribution.format()} estimates completion at: ${simulatedEval.estimatedCompletionLabel}.",
        )
    }

    private fun monthsToReach(target: Money, monthlyPace: Money): Int? {
        if (!monthlyPace.isPositive) return null
        return ((target.minorUnits + monthlyPace.minorUnits - 1L) / monthlyPace.minorUnits).toInt().coerceAtLeast(1)
    }

    private fun requireSameCurrency(expected: CurrencyCode, vararg values: Money) {
        values.forEach { v ->
            if (v.currency != expected) {
                throw IllegalArgumentException("Currency mismatch: expected ${expected.code}, got ${v.currency.code}")
            }
        }
    }
}
