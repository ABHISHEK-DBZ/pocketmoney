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
    val profileName: String = "",
    val demoModeEnabled: Boolean = false,
    val hasAnyAccounts: Boolean = false,
    val hasAnyTransactions: Boolean = false,
    val totalAssets: Money = Money.zero(CurrencyCode.INR),
    val totalLiabilities: Money = Money.zero(CurrencyCode.INR),
    val netWorth: Money = Money.zero(CurrencyCode.INR),
    val availableBalance: Money = Money.zero(CurrencyCode.INR),
    val netWorthDeltaPercent: Double? = null,
    val monthlyIncome: Money = Money.zero(CurrencyCode.INR),
    val monthlyExpenses: Money = Money.zero(CurrencyCode.INR),
    val monthlySavings: Money = Money.zero(CurrencyCode.INR),
    val savingsRatePercent: Int = 0,
    val cashFlowHistory: List<CashFlowPoint> = emptyList(),
    val expenseBreakdown: List<DashboardExpenseCategory> = emptyList(),
    val recentTransactions: List<DashboardTransactionItem> = emptyList(),
    val budgets: List<DashboardBudgetItem> = emptyList(),
    val overallBudgetUtilizationPercent: Int = 0,
    val remainingBudget: Money = Money.zero(CurrencyCode.INR),
    val overspendingAlertCount: Int = 0,
    val recentImportSummary: String? = null,
    val wellnessScore: Int = 0,
    val wellnessBand: String = "No Data Yet",
    val wellnessTopAction: String = "",
    val upcomingBills: List<DashboardBillItem> = emptyList(),
    val overdueBillsCount: Int = 0,
    val monthlyRecurringTotal: Money = Money.zero(CurrencyCode.INR),
    val nextSubscriptionLabel: String? = null,
    val recentBillPaymentLabel: String? = null,
    val savingsGoals: List<DashboardGoalItem> = emptyList(),
    val unreadNotificationsCount: Int = 0,
    val aiSummary: String = "Add accounts or transactions to unlock offline PocketPilot AI insights.",
    val isSensitiveHidden: Boolean = false,
    val visibleWidgets: Set<DashboardWidget> = DashboardWidget.entries.toSet(),
    val isCustomizingWidgets: Boolean = false,
)
