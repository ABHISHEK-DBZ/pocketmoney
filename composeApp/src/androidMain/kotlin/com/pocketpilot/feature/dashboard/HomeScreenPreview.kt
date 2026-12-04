package com.pocketpilot.feature.dashboard

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.pocketpilot.core.money.CurrencyCode
import com.pocketpilot.core.money.Money
import com.pocketpilot.core.ui.charts.CashFlowPoint
import com.pocketpilot.core.ui.theme.PocketPilotTheme
import com.pocketpilot.domain.budget.BudgetAlertLevel
import com.pocketpilot.domain.model.AccountType
import com.pocketpilot.domain.model.FinancialAccount

private fun inr(major: Long): Money = Money(major * 100L, CurrencyCode.INR)

private fun previewAccounts(): List<FinancialAccount> = listOf(
    FinancialAccount(
        id = "acc-1",
        name = "HDFC Savings",
        type = AccountType.SAVINGS,
        openingBalance = inr(140_000L),
        currentBalance = inr(154_250L),
        isArchived = false,
        createdAtEpochMs = 0L,
    ),
    FinancialAccount(
        id = "acc-2",
        name = "Cash Wallet",
        type = AccountType.CASH,
        openingBalance = inr(10_000L),
        currentBalance = inr(8_500L),
        isArchived = false,
        createdAtEpochMs = 0L,
    ),
)

private fun previewDashboardState(): DashboardUiState = DashboardUiState(
    currency = CurrencyCode.INR,
    profileName = "Abhishek",
    hasAnyAccounts = true,
    hasAnyTransactions = true,
    totalAssets = inr(162_750L),
    totalLiabilities = Money.zero(CurrencyCode.INR),
    netWorth = inr(162_750L),
    availableBalance = inr(162_750L),
    netWorthDeltaPercent = 8.4,
    monthlyIncome = inr(65_000L),
    monthlyExpenses = inr(22_400L),
    monthlySavings = inr(42_600L),
    savingsRatePercent = 65,
    cashFlowHistory = listOf(
        CashFlowPoint("Sep", 58_000_00L, 26_000_00L),
        CashFlowPoint("Oct", 62_000_00L, 24_500_00L),
        CashFlowPoint("Nov", 65_000_00L, 22_400_00L),
    ),
    expenseBreakdown = listOf(
        DashboardExpenseCategory("Food & Dining", inr(9_200L), 0xFF183B2DL),
        DashboardExpenseCategory("Transport", inr(5_400L), 0xFFB5C982L),
        DashboardExpenseCategory("Bills & Utilities", inr(4_800L), 0xFF2A629AL),
        DashboardExpenseCategory("Shopping", inr(3_000L), 0xFFD98A1AL),
    ),
    recentTransactions = listOf(
        DashboardTransactionItem("tx-1", "Salary Credit", "Salary", "HDFC Savings", inr(65_000L), true),
        DashboardTransactionItem("tx-2", "Organic Groceries", "Food & Dining", "HDFC Savings", inr(2_450L), false),
        DashboardTransactionItem("tx-3", "Metro Pass", "Transport", "Cash Wallet", inr(850L), false),
    ),
    budgets = listOf(
        DashboardBudgetItem("b-1", "Food & Dining", inr(9_200L), inr(12_000L), BudgetAlertLevel.OK),
        DashboardBudgetItem("b-2", "Shopping", inr(3_000L), inr(3_500L), BudgetAlertLevel.WARNING_80),
    ),
    overallBudgetUtilizationPercent = 78,
    remainingBudget = inr(3_300L),
    overspendingAlertCount = 1,
    wellnessScore = 82,
    wellnessBand = "Strong Discipline",
    upcomingBills = listOf(
        DashboardBillItem("bill-1", "Electricity Bill", "Due Soon • Monthly", inr(1_450L)),
    ),
    savingsGoals = listOf(
        DashboardGoalItem("g-1", "Emergency Fund (6 Months)", inr(120_000L), inr(300_000L), "Mar 2027"),
    ),
)

@Preview(name = "HomeScreenPreview - Light (Warm Ivory)", showBackground = true, showSystemUi = true)
@Composable
fun HomeScreenPreview() {
    PocketPilotTheme(darkTheme = false) {
        DashboardScreen(
            state = previewDashboardState(),
            accounts = previewAccounts(),
            isWideLayout = false,
            onToggleSensitive = {},
            onToggleCustomize = {},
            onToggleWidget = { _, _ -> },
        )
    }
}

@Preview(name = "HomeScreenPreview - Dark (Deep Green)", showBackground = true, showSystemUi = true)
@Composable
fun HomeScreenDarkPreview() {
    PocketPilotTheme(darkTheme = true) {
        DashboardScreen(
            state = previewDashboardState(),
            accounts = previewAccounts(),
            isWideLayout = false,
            onToggleSensitive = {},
            onToggleCustomize = {},
            onToggleWidget = { _, _ -> },
        )
    }
}
