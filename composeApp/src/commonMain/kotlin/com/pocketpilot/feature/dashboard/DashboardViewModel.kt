package com.pocketpilot.feature.dashboard

import com.pocketpilot.core.money.CurrencyCode
import com.pocketpilot.core.money.Money
import com.pocketpilot.data.repository.FinanceRepository
import com.pocketpilot.data.repository.UserProfileSettingsState
import com.pocketpilot.domain.analytics.AnalyticsDateRange
import com.pocketpilot.domain.analytics.AnalyticsEngine
import com.pocketpilot.domain.analytics.AnalyticsFilter
import com.pocketpilot.domain.bills.BillDisplayStatus
import com.pocketpilot.domain.bills.BillsSubscriptionsEngine
import com.pocketpilot.domain.budget.BudgetEngine
import com.pocketpilot.domain.csv.CsvImportResult
import com.pocketpilot.domain.goals.SavingsGoalEngine
import com.pocketpilot.domain.notifications.AppNotificationItem
import com.pocketpilot.domain.notifications.NotificationEngine
import com.pocketpilot.domain.wellness.WellnessEngine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.Clock

@OptIn(ExperimentalCoroutinesApi::class)
class DashboardViewModel(
    private val repository: FinanceRepository? = null,
    scope: CoroutineScope? = null,
) {
    private val _uiState = MutableStateFlow(createEmptyState())
    val uiState: StateFlow<DashboardUiState> = _uiState.asStateFlow()

    init {
        if (repository != null && scope != null) {
            scope.launch {
                val baseFlow = repository.observeUserSettings().flatMapLatest { settings ->
                    combine(
                        repository.observeAccountSummary(settings.preferredCurrency),
                        repository.observeAccounts(),
                        repository.observeTransactions(),
                        repository.observeBudgets(),
                        repository.observeSavingsGoals(),
                    ) { summary, accounts, transactions, budgets, goals ->
                        BaseSnapshot(settings, summary, accounts, transactions, budgets, goals)
                    }
                }
                combine(
                    baseFlow,
                    repository.observeAllGoalContributions(),
                    repository.observeBills(),
                    repository.observeSubscriptions(),
                    repository.observeBillPayments(),
                    repository.observeNotifications(),
                    repository.observeSyncOperations(),
                    repository.observeSyncConflicts(),
                ) { values ->
                    val base = values[0] as BaseSnapshot
                    @Suppress("UNCHECKED_CAST")
                    val contributions = values[1] as List<com.pocketpilot.domain.goals.GoalContribution>
                    @Suppress("UNCHECKED_CAST")
                    val bills = values[2] as List<com.pocketpilot.domain.bills.BillItem>
                    @Suppress("UNCHECKED_CAST")
                    val subscriptions = values[3] as List<com.pocketpilot.domain.bills.SubscriptionItem>
                    @Suppress("UNCHECKED_CAST")
                    val billPayments = values[4] as List<com.pocketpilot.domain.bills.BillPaymentRecord>
                    @Suppress("UNCHECKED_CAST")
                    val notifications = values[5] as List<AppNotificationItem>
                    @Suppress("UNCHECKED_CAST")
                    val syncOps = values[6] as List<com.pocketpilot.domain.sync.SyncOperationItem>
                    @Suppress("UNCHECKED_CAST")
                    val syncConflicts = values[7] as List<com.pocketpilot.domain.sync.SyncConflictItem>

                    val currency = base.settings.preferredCurrency
                    val nowMs = Clock.System.now().toEpochMilliseconds()
                    val budgetOverview = BudgetEngine.evaluateAll(
                        budgets = base.budgets,
                        transactions = base.transactions,
                        nowEpochMs = nowMs,
                        currency = currency,
                    )
                    val analytics = AnalyticsEngine.analyze(
                        transactions = base.transactions,
                        budgetEvaluations = budgetOverview.evaluations,
                        filter = AnalyticsFilter(dateRange = AnalyticsDateRange.THIS_MONTH, currency = currency),
                        nowEpochMs = nowMs,
                    )
                    val goalEvaluations = base.goals.map { goal ->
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

                    // Sync persisted notifications deterministically from real domain state
                    val candidates = NotificationEngine.evaluateCandidates(
                        bills = bills,
                        subscriptions = subscriptions,
                        budgetOverview = budgetOverview,
                        goalEvaluations = goalEvaluations,
                        syncOperations = syncOps,
                        syncConflicts = syncConflicts,
                        leadDays = base.settings.notificationLeadDays,
                        nowEpochMs = nowMs,
                    )
                    if (candidates.isNotEmpty()) {
                        repository.syncNotifications(candidates)
                    }

                    // Genuine MoM comparison only when at least 2 months of non-zero cash-flow history exist
                    val flowHistory = analytics.monthlyCashFlow
                    val deltaPercent: Double? = if (flowHistory.size >= 2) {
                        val prev = flowHistory[flowHistory.size - 2]
                        val curr = flowHistory.last()
                        val prevNet = prev.incomeMinor - prev.expenseMinor
                        val currNet = curr.incomeMinor - curr.expenseMinor
                        when {
                            prevNet != 0L -> ((currNet - prevNet).toDouble() / kotlin.math.abs(prevNet).toDouble()) * 100.0
                            prev.incomeMinor > 0L -> ((curr.incomeMinor - prev.incomeMinor).toDouble() / prev.incomeMinor.toDouble()) * 100.0
                            else -> null
                        }
                    } else {
                        null
                    }

                    val recent = base.transactions
                        .filter { it.amount.currency == currency }
                        .take(6)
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
                    val hasAccounts = base.accounts.isNotEmpty()
                    val hasTransactions = base.transactions.isNotEmpty()

                    val aiInsight = if (!hasTransactions) {
                        "No transactions recorded yet. Add an entry or import a CSV statement for offline AI insights."
                    } else {
                        "Savings rate: ${analytics.savingsRatePercent}% (${analytics.netSavings.format()}). " +
                            "Habit Wellness: ${wellness.totalScore}/100 (${wellness.bandLabel}). " +
                            "Recurring commitments: ${monthlyRecurring.format()}/mo."
                    }

                    _uiState.update { current ->
                        current.copy(
                            currency = currency,
                            profileName = base.settings.profileName,
                            demoModeEnabled = base.settings.demoModeEnabled,
                            hasAnyAccounts = hasAccounts,
                            hasAnyTransactions = hasTransactions,
                            totalAssets = base.summary.totalAssets,
                            totalLiabilities = base.summary.totalLiabilities,
                            netWorth = base.summary.netWorth,
                            availableBalance = base.summary.availableBalance,
                            netWorthDeltaPercent = deltaPercent,
                            monthlyIncome = analytics.totalIncome,
                            monthlyExpenses = analytics.totalExpenses,
                            monthlySavings = analytics.netSavings,
                            savingsRatePercent = analytics.savingsRatePercent,
                            cashFlowHistory = flowHistory,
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
                            wellnessBand = if (hasTransactions) wellness.bandLabel else "No Data Yet",
                            wellnessTopAction = wellness.recommendations.firstOrNull() ?: "",
                            unreadNotificationsCount = notifications.count { !it.isRead },
                            aiSummary = aiInsight,
                        )
                    }
                }
                    .conflate()
                    .flowOn(Dispatchers.Default)
                    .collect {}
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
            val updated = if (visible) state.visibleWidgets + widget else state.visibleWidgets - widget
            state.copy(visibleWidgets = updated)
        }
    }

    private fun createEmptyState(): DashboardUiState = DashboardUiState(currency = CurrencyCode.INR)

    private data class BaseSnapshot(
        val settings: UserProfileSettingsState,
        val summary: com.pocketpilot.domain.model.AccountSummary,
        val accounts: List<com.pocketpilot.domain.model.FinancialAccount>,
        val transactions: List<com.pocketpilot.domain.model.TransactionItem>,
        val budgets: List<com.pocketpilot.domain.budget.BudgetDefinition>,
        val goals: List<com.pocketpilot.domain.goals.SavingsGoal>,
    )
}
