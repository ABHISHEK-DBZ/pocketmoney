package com.pocketpilot.feature.dashboard

import com.pocketpilot.core.money.CurrencyCode
import com.pocketpilot.core.money.Money
import com.pocketpilot.core.ui.charts.CashFlowPoint
import com.pocketpilot.domain.budget.BudgetAlertLevel

enum class DashboardWidget(val title: String) {
    CASH_FLOW("Cash Flow"),
    EXPENSE_BREAKDOWN("Expense Breakdown"),
    BUDGET_PROGRESS("Budget Progress"),
    RECENT_TRANSACTIONS("Recent Transactions"),
    UPCOMING_BILLS("Upcoming Bills"),
    SAVINGS_GOALS("Savings Goals"),
    AI_SUMMARY("PocketPilot AI Summary"),
}

data class DashboardTransactionItem(
    val id: String,
    val title: String,
    val category: String,
    val dateLabel: String,
    val amount: Money,
    val isIncome: Boolean,
)

data class DashboardBudgetItem(
    val id: String,
    val category: String,
    val spent: Money,
    val limit: Money,
    val alertLevel: BudgetAlertLevel = BudgetAlertLevel.OK,
) {
    val utilizationFraction: Float
        get() = if (limit.minorUnits <= 0L) 0f else (spent.minorUnits.toFloat() / limit.minorUnits.toFloat())
}

data class DashboardBillItem(
    val id: String,
    val title: String,
    val dueLabel: String,
    val amount: Money,
)

data class DashboardGoalItem(
    val id: String,
    val title: String,
    val saved: Money,
    val target: Money,
    val targetDateLabel: String,
) {
    val progressFraction: Float
        get() = if (target.minorUnits <= 0L) 0f else (saved.minorUnits.toFloat() / target.minorUnits.toFloat())
}

data class DashboardExpenseCategory(
    val name: String,
    val amount: Money,
    val colorHex: Long,
)

data class DashboardUiState(
    val currency: CurrencyCode = CurrencyCode.INR,
    val netWorth: Money,
    val availableBalance: Money,
    val monthlyIncome: Money,
    val monthlyExpenses: Money,
    val monthlySavings: Money,
    val savingsRatePercent: Int,
    val cashFlowHistory: List<CashFlowPoint>,
    val expenseBreakdown: List<DashboardExpenseCategory>,
    val recentTransactions: List<DashboardTransactionItem>,
    val budgets: List<DashboardBudgetItem>,
    val overallBudgetUtilizationPercent: Int = 0,
    val remainingBudget: Money = Money.zero(currency),
    val overspendingAlertCount: Int = 0,
    val recentImportSummary: String? = null,
    val wellnessScore: Int = 0,
    val wellnessBand: String = "Building Habits",
    val wellnessTopAction: String = "",
    val upcomingBills: List<DashboardBillItem>,
    val overdueBillsCount: Int = 0,
    val monthlyRecurringTotal: Money = Money.zero(currency),
    val nextSubscriptionLabel: String? = null,
    val recentBillPaymentLabel: String? = null,
    val savingsGoals: List<DashboardGoalItem>,
    val aiSummary: String,
    val isSensitiveHidden: Boolean = false,
    val visibleWidgets: Set<DashboardWidget> = DashboardWidget.entries.toSet(),
    val isCustomizingWidgets: Boolean = false,
)
