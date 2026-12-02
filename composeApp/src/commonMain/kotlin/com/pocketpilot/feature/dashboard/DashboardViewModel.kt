package com.pocketpilot.feature.dashboard

import com.pocketpilot.core.money.CurrencyCode
import com.pocketpilot.core.money.Money
import com.pocketpilot.core.money.sumOrZero
import com.pocketpilot.core.ui.charts.CashFlowPoint
import com.pocketpilot.data.repository.FinanceRepository
import com.pocketpilot.domain.analytics.AnalyticsDateRange
import com.pocketpilot.domain.analytics.AnalyticsEngine
import com.pocketpilot.domain.analytics.AnalyticsFilter
import com.pocketpilot.domain.bills.BillDisplayStatus
import com.pocketpilot.domain.bills.BillsSubscriptionsEngine
import com.pocketpilot.domain.budget.BudgetEngine
import com.pocketpilot.domain.csv.CsvImportResult
import com.pocketpilot.domain.goals.SavingsGoalEngine
import com.pocketpilot.domain.wellness.WellnessEngine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.Clock

class DashboardViewModel(
    private val repository: FinanceRepository? = null,
    scope: CoroutineScope? = null,
) {
    private val _uiState = MutableStateFlow(createInitialDemoState())
    val uiState: StateFlow<DashboardUiState> = _uiState.asStateFlow()

    init {
        if (repository != null && scope != null) {
            scope.launch {
                val currency = CurrencyCode.INR
                combine(
                    repository.observeAccountSummary(currency),
                    repository.observeTransactions(),
                    repository.observeBudgets(),
                    repository.observeSavingsGoals(),
                    repository.observeAllGoalContributions(),
                    repository.observeBills(),
                    repository.observeSubscriptions(),
                    repository.observeBillPayments(),
                ) { values ->
                    @Suppress("UNCHECKED_CAST")
                    val summary = values[0] as com.pocketpilot.domain.model.AccountSummary
                    @Suppress("UNCHECKED_CAST")
                    val transactions = values[1] as List<com.pocketpilot.domain.model.TransactionItem>
                    @Suppress("UNCHECKED_CAST")
                    val budgets = values[2] as List<com.pocketpilot.domain.budget.BudgetDefinition>
                    @Suppress("UNCHECKED_CAST")
                    val goals = values[3] as List<com.pocketpilot.domain.goals.SavingsGoal>
                    @Suppress("UNCHECKED_CAST")
                    val contributions = values[4] as List<com.pocketpilot.domain.goals.GoalContribution>
                    @Suppress("UNCHECKED_CAST")
                    val bills = values[5] as List<com.pocketpilot.domain.bills.BillItem>
                    @Suppress("UNCHECKED_CAST")
                    val subscriptions = values[6] as List<com.pocketpilot.domain.bills.SubscriptionItem>
                    @Suppress("UNCHECKED_CAST")
                    val billPayments = values[7] as List<com.pocketpilot.domain.bills.BillPaymentRecord>

                    val nowMs = Clock.System.now().toEpochMilliseconds()
                    val budgetOverview = BudgetEngine.evaluateAll(
                        budgets = budgets,
                        transactions = transactions,
                        nowEpochMs = nowMs,
                        currency = currency,
                    )
                    val analytics = AnalyticsEngine.analyze(
                        transactions = transactions,
                        budgetEvaluations = budgetOverview.evaluations,
                        filter = AnalyticsFilter(dateRange = AnalyticsDateRange.THIS_MONTH, currency = currency),
                        nowEpochMs = nowMs,
                    )
                    val goalEvaluations = goals.map { goal ->
                        SavingsGoalEngine.evaluate(goal, contributions, nowMs)
                    }
                    val wellness = WellnessEngine.evaluate(
                        analytics = analytics,
                        budgetOverview = budgetOverview,
                        goalEvaluations = goalEvaluations,
                        currency = currency,
                    )
                    val subSummary = BillsSubscriptionsEngine.summarizeSubscriptions(subscriptions, currency, nowMs)
                    val monthlyRecurring = BillsSubscriptionsEngine.totalMonthlyRecurringBills(bills, currency) + subSummary.monthlyEquivalent
                    val overdueCount = bills.count { BillsSubscriptionsEngine.computeBillStatus(it, nowMs) == BillDisplayStatus.OVERDUE }

                    val recent = transactions
                        .filter { it.amount.currency == currency }
                        .take(5)
                        .map { tx ->
                            DashboardTransactionItem(
                                id = tx.id,
                                title = tx.title,
                                category = tx.categoryName,
                                dateLabel = tx.accountName,
                                amount = tx.amount,
                                isIncome = tx.kind == com.pocketpilot.domain.model.TransactionKind.INCOME,
                            )
                        }

                    val mappedBills = bills.filter { !it.isPaid }.take(4).map { b ->
                        val status = BillsSubscriptionsEngine.computeBillStatus(b, nowMs)
                        DashboardBillItem(
                            id = b.id,
                            title = b.title,
                            dueLabel = "${status.label} • ${b.frequency.label}",
                            amount = b.amount,
                        )
                    }

                    val nextSub = subscriptions
                        .firstOrNull { it.status == com.pocketpilot.domain.bills.SubscriptionStatus.ACTIVE }
                        ?.let { "${it.name} (${it.amount.format()})" }
                    val recentPay = billPayments.firstOrNull()?.let { "Paid ${it.billTitle} (${it.amount.format()})" }

                    _uiState.update { current ->
                        current.copy(
                            netWorth = summary.netWorth,
                            availableBalance = summary.availableBalance,
                            monthlyIncome = analytics.totalIncome,
                            monthlyExpenses = analytics.totalExpenses,
                            monthlySavings = analytics.netSavings,
                            savingsRatePercent = analytics.savingsRatePercent,
                            cashFlowHistory = analytics.monthlyCashFlow,
                            expenseBreakdown = analytics.categoryBreakdown.map {
                                DashboardExpenseCategory(
                                    name = it.categoryName,
                                    amount = it.amount,
                                    colorHex = it.colorHex,
                                )
                            },
                            recentTransactions = recent,
                            budgets = budgetOverview.evaluations.map { eval ->
                                DashboardBudgetItem(
                                    id = eval.definition.id,
                                    category = eval.definition.name,
                                    spent = eval.spent,
                                    limit = eval.effectiveLimit,
                                    alertLevel = eval.alertLevel,
                                )
                            },
                            overallBudgetUtilizationPercent = budgetOverview.overallUtilizationBasisPoints / 100,
                            remainingBudget = budgetOverview.totalRemaining,
                            overspendingAlertCount = budgetOverview.warningCount + budgetOverview.exceededCount,
                            savingsGoals = goalEvaluations.map { eval ->
                                DashboardGoalItem(
                                    id = eval.goal.id,
                                    title = eval.goal.title,
                                    saved = eval.goal.currentSavedAmount,
                                    target = eval.goal.targetAmount,
                                    targetDateLabel = eval.estimatedCompletionLabel,
                                )
                            },
                            upcomingBills = mappedBills,
                            overdueBillsCount = overdueCount,
                            monthlyRecurringTotal = monthlyRecurring,
                            nextSubscriptionLabel = nextSub,
                            recentBillPaymentLabel = recentPay,
                            wellnessScore = wellness.totalScore,
                            wellnessBand = wellness.bandLabel,
                            wellnessTopAction = wellness.recommendations.firstOrNull() ?: "",
                            aiSummary = "Savings rate: ${analytics.savingsRatePercent}% (${analytics.netSavings.format()}). " +
                                "Habit Wellness: ${wellness.totalScore}/100 (${wellness.bandLabel}). " +
                                "Recurring commitments: ${monthlyRecurring.format()}/mo.",
                        )
                    }
                }.collect {}
            }
        }
    }

    fun recordImportActivity(result: CsvImportResult) {
        _uiState.update {
            it.copy(
                recentImportSummary = "Imported ${result.importedCount} rows from ${result.fileName} " +
                    "(${result.duplicateCount} duplicates skipped, ${result.rejectedCount} rejected)",
            )
        }
    }

    fun toggleSensitiveVisibility() {
        _uiState.update { it.copy(isSensitiveHidden = !it.isSensitiveHidden) }
    }

    fun toggleWidgetCustomization() {
        _uiState.update { it.copy(isCustomizingWidgets = !it.isCustomizingWidgets) }
    }

    fun setWidgetVisible(widget: DashboardWidget, visible: Boolean) {
        _uiState.update { state ->
            val updated = if (visible) {
                state.visibleWidgets + widget
            } else {
                state.visibleWidgets - widget
            }
            state.copy(visibleWidgets = updated)
        }
    }

    private fun createInitialDemoState(): DashboardUiState {
        val currency = CurrencyCode.INR
        val income = Money.ofMajor(92_000, currency)
        val expenses = Money.ofMajor(48_350, currency)
        val savings = income - expenses
        val savingsRate = (savings.ratioBasisPointsOf(income) / 100).coerceIn(0, 100)

        return DashboardUiState(
            currency = currency,
            netWorth = Money.ofMajor(4_86_500, currency),
            availableBalance = Money.ofMajor(1_42_800, currency),
            monthlyIncome = income,
            monthlyExpenses = expenses,
            monthlySavings = savings,
            savingsRatePercent = savingsRate,
            cashFlowHistory = listOf(
                CashFlowPoint("Jul", 78_000_00L, 51_200_00L),
                CashFlowPoint("Aug", 84_500_00L, 49_800_00L),
                CashFlowPoint("Sep", 80_000_00L, 54_100_00L),
                CashFlowPoint("Oct", 89_000_00L, 46_900_00L),
                CashFlowPoint("Nov", 86_000_00L, 50_400_00L),
                CashFlowPoint("Dec", income.minorUnits, expenses.minorUnits),
            ),
            expenseBreakdown = listOf(
                DashboardExpenseCategory("Housing & Rent", Money.ofMajor(18_500, currency), 0xFF38BDF8),
                DashboardExpenseCategory("Food & Dining", Money.ofMajor(11_400, currency), 0xFF10B981),
                DashboardExpenseCategory("Transport", Money.ofMajor(6_250, currency), 0xFFFBBF24),
                DashboardExpenseCategory("Subscriptions", Money.ofMajor(4_800, currency), 0xFFA78BFA),
                DashboardExpenseCategory("Utilities", Money.ofMajor(7_400, currency), 0xFFFB7185),
            ),
            recentTransactions = emptyList(),
            budgets = listOf(
                DashboardBudgetItem("b-1", "Food & Dining", Money.ofMajor(11_400, currency), Money.ofMajor(14_000, currency)),
                DashboardBudgetItem("b-2", "Transport", Money.ofMajor(6_250, currency), Money.ofMajor(6_000, currency)),
                DashboardBudgetItem("b-3", "Utilities", Money.ofMajor(7_400, currency), Money.ofMajor(9_000, currency)),
            ),
            upcomingBills = listOf(
                DashboardBillItem("bill-1", "Apartment Rent", "Due in 4 days", Money.ofMajor(18_500, currency)),
                DashboardBillItem("bill-2", "Fiber Internet", "Due in 7 days", Money.ofMajor(999, currency)),
                DashboardBillItem("bill-3", "Electricity", "Due in 11 days", Money.ofMajor(2_350, currency)),
            ),
            savingsGoals = listOf(
                DashboardGoalItem("g-1", "Emergency Fund (6 mo)", Money.ofMajor(2_40_000, currency), Money.ofMajor(3_00_000, currency), "Mar 2027"),
                DashboardGoalItem("g-2", "Workstation Upgrade", Money.ofMajor(68_000, currency), Money.ofMajor(1_10_000, currency), "Jun 2027"),
            ),
            aiSummary = "Your savings rate is $savingsRate% this month (${savings.format()} saved).",
        )
    }
}
