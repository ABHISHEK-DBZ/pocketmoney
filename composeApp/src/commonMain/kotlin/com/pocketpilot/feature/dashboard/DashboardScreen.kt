package com.pocketpilot.feature.dashboard

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.PieChart
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.pocketpilot.core.ui.charts.CashFlowBarChart
import com.pocketpilot.core.ui.charts.CategorySlice
import com.pocketpilot.core.ui.charts.ExpenseDonutChart
import com.pocketpilot.core.ui.components.BudgetProgress
import com.pocketpilot.core.ui.components.CategoryBreakdown
import com.pocketpilot.core.ui.components.CurrencyAmount
import com.pocketpilot.core.ui.components.EmptyState
import com.pocketpilot.core.ui.components.FinancialTrendBadge
import com.pocketpilot.core.ui.components.GoalProgressCard
import com.pocketpilot.core.ui.components.MetricBadge
import com.pocketpilot.core.ui.components.OfflineStatusBanner
import com.pocketpilot.core.ui.components.PocketIconButton
import com.pocketpilot.core.ui.components.PocketPilotCard
import com.pocketpilot.core.ui.components.PocketPilotMetricCard
import com.pocketpilot.core.ui.components.PrimaryButton
import com.pocketpilot.core.ui.components.SecondaryButton
import com.pocketpilot.core.ui.components.TransactionRow
import com.pocketpilot.core.ui.theme.PocketPilotThemeTokens
import com.pocketpilot.domain.budget.BudgetAlertLevel

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DashboardScreen(
    state: DashboardUiState,
    isWideLayout: Boolean,
    onToggleSensitive: () -> Unit,
    onToggleCustomize: () -> Unit,
    onToggleWidget: (DashboardWidget, Boolean) -> Unit,
    onQuickAddExpense: () -> Unit = {},
    onQuickAddIncome: () -> Unit = {},
    onQuickTransfer: () -> Unit = {},
    onQuickViewAccounts: () -> Unit = {},
    onQuickImportCsv: () -> Unit = {},
    onQuickCreateBudget: () -> Unit = {},
    onQuickOpenWellness: () -> Unit = {},
    onQuickOpenAi: () -> Unit = {},
    onQuickOpenSimulator: () -> Unit = {},
    onQuickOpenVoice: () -> Unit = {},
    onQuickOpenBills: () -> Unit = {},
    onQuickOpenTransactions: () -> Unit = {},
    onQuickOpenGoals: () -> Unit = {},
    onEnableDemoMode: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val colors = PocketPilotThemeTokens.colors
    val masked = state.isSensitiveHidden
    val greeting = if (state.profileName.isNotBlank()) {
        "Welcome back, ${state.profileName}"
    } else {
        "Financial Overview"
    }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier.widthIn(max = 1440.dp).fillMaxSize().padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item {
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = greeting,
                                style = MaterialTheme.typography.headlineMedium,
                                color = colors.textPrimary,
                            )
                            if (state.demoModeEnabled) {
                                MetricBadge(
                                    text = "DEMO DATA",
                                    containerColor = colors.warningAmber,
                                    contentColor = colors.warningAmber,
                                )
                            }
                        }
                        Text(
                            text = "Local-first SQLDelight ledger • ${state.currency.code} minor-unit precision",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textMuted,
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        PocketIconButton(
                            icon = if (masked) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                            contentDescription = if (masked) "Show balances" else "Hide balances",
                            onClick = onToggleSensitive,
                        )
                        PocketIconButton(
                            icon = Icons.Outlined.Tune,
                            contentDescription = "Customize dashboard widgets",
                            onClick = onToggleCustomize,
                            tint = if (state.isCustomizingWidgets) colors.emeraldAccent else colors.textSecondary,
                        )
                    }
                }
            }

            if (state.demoModeEnabled) {
                item {
                    OfflineStatusBanner(
                        statusLabel = "Demo Workspace Active (DEMO DATA)",
                        detail = "Sample accounts and transactions are isolated from cloud sync. Reset anytime in Settings.",
                        isWarning = true,
                    )
                }
            }

            if (state.recentImportSummary != null) {
                item {
                    PocketPilotCard(
                        containerColor = colors.elevatedSurface,
                        borderColor = colors.infoBlue.copy(alpha = 0.45f),
                    ) {
                        Text("Recent Import Activity", style = MaterialTheme.typography.labelMedium, color = colors.infoBlue)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(state.recentImportSummary, style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
                    }
                }
            }

            if (state.isCustomizingWidgets) {
                item {
                    PocketPilotCard(containerColor = colors.elevatedSurface) {
                        Text("Customize Dashboard Widgets", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                        Spacer(modifier = Modifier.height(8.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            DashboardWidget.entries.forEach { widget ->
                                val selected = widget in state.visibleWidgets
                                FilterChip(
                                    selected = selected,
                                    onClick = { onToggleWidget(widget, !selected) },
                                    label = { Text(widget.title) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = colors.emeraldContainer,
                                        selectedLabelColor = colors.emeraldAccent,
                                    ),
                                )
                            }
                        }
                    }
                }
            }

            // Fresh-install empty dashboard (zero fabricated balances)
            if (!state.hasAnyAccounts && !state.hasAnyTransactions) {
                item {
                    EmptyState(
                        title = "Your ledger is clean and ready",
                        description = "PocketPilot AI never invents balances or fake transactions. Start by creating an account, adding an entry, or importing a bank CSV.",
                        icon = Icons.Outlined.AccountBalance,
                        actionLabel = "Create First Account",
                        onAction = onQuickViewAccounts,
                    )
                }
                item {
                    QuickActionGrid(
                        isWideLayout = isWideLayout,
                        actions = listOf(
                            QuickAction("Add Transaction", Icons.Outlined.Add, onQuickAddExpense),
                            QuickAction("Import CSV", Icons.Outlined.UploadFile, onQuickImportCsv),
                            QuickAction("Create Budget", Icons.Outlined.PieChart, onQuickCreateBudget),
                            QuickAction("Voice Entry", Icons.Outlined.Mic, onQuickOpenVoice),
                            QuickAction("Ask AI", Icons.Outlined.AutoAwesome, onQuickOpenAi),
                            QuickAction("Explore Demo Data", Icons.Outlined.AccountBalance, onEnableDemoMode),
                        ),
                    )
                }
                item { Spacer(modifier = Modifier.height(24.dp)) }
                return@LazyColumn
            }

            // Top Overview Hero + KPI Summary
            item {
                if (isWideLayout) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        NetWorthHeroCard(
                            state = state,
                            masked = masked,
                            modifier = Modifier.weight(1.35f),
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                PocketPilotMetricCard(
                                    title = "Monthly Income",
                                    value = state.monthlyIncome.format(masked = masked),
                                    badgeText = "Inflow",
                                    badgeColor = colors.incomeGreen,
                                    modifier = Modifier.weight(1f),
                                )
                                PocketPilotMetricCard(
                                    title = "Monthly Expenses",
                                    value = state.monthlyExpenses.format(masked = masked),
                                    badgeText = "Outflow",
                                    badgeColor = colors.expenseCoral,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            PocketPilotMetricCard(
                                title = "Monthly Net Savings",
                                value = state.monthlySavings.format(masked = masked),
                                badgeText = "${state.savingsRatePercent}% rate",
                                badgeColor = colors.emeraldAccent,
                                supportingText = "Recurring commitments: ${state.monthlyRecurringTotal.format(masked = masked)}/mo",
                            )
                        }
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        NetWorthHeroCard(state = state, masked = masked, modifier = Modifier.fillMaxWidth())
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            PocketPilotMetricCard(
                                title = "Income",
                                value = state.monthlyIncome.format(masked = masked),
                                badgeText = "Inflow",
                                badgeColor = colors.incomeGreen,
                                modifier = Modifier.weight(1f),
                            )
                            PocketPilotMetricCard(
                                title = "Expenses",
                                value = state.monthlyExpenses.format(masked = masked),
                                badgeText = "Outflow",
                                badgeColor = colors.expenseCoral,
                                modifier = Modifier.weight(1f),
                            )
                        }
                        PocketPilotMetricCard(
                            title = "Net Savings",
                            value = state.monthlySavings.format(masked = masked),
                            badgeText = "${state.savingsRatePercent}% rate",
                            badgeColor = colors.emeraldAccent,
                            supportingText = "Recurring commitments: ${state.monthlyRecurringTotal.format(masked = masked)}/mo",
                        )
                    }
                }
            }

            // Compact 2-column / 3-column Quick Actions Grid (never overflows 360px)
            item {
                QuickActionGrid(
                    isWideLayout = isWideLayout,
                    actions = listOf(
                        QuickAction("Add Expense", Icons.Outlined.Add, onQuickAddExpense),
                        QuickAction("Add Income", Icons.Outlined.Add, onQuickAddIncome),
                        QuickAction("Transfer", Icons.Outlined.SwapHoriz, onQuickTransfer),
                        QuickAction("Import CSV", Icons.Outlined.UploadFile, onQuickImportCsv),
                        QuickAction("Voice Entry", Icons.Outlined.Mic, onQuickOpenVoice),
                        QuickAction("Accounts", Icons.Outlined.AccountBalance, onQuickViewAccounts),
                    ),
                )
            }

            // Middle Row: Cash Flow + Expense Breakdown + Budget Overview
            if (isWideLayout) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        if (DashboardWidget.CASH_FLOW in state.visibleWidgets) {
                            CashFlowCard(state = state, modifier = Modifier.weight(1.3f))
                        }
                        if (DashboardWidget.EXPENSE_BREAKDOWN in state.visibleWidgets) {
                            ExpenseBreakdownCard(state = state, masked = masked, modifier = Modifier.weight(1f))
                        }
                    }
                }
            } else {
                if (DashboardWidget.CASH_FLOW in state.visibleWidgets) {
                    item { CashFlowCard(state = state, modifier = Modifier.fillMaxWidth()) }
                }
                if (DashboardWidget.EXPENSE_BREAKDOWN in state.visibleWidgets) {
                    item { ExpenseBreakdownCard(state = state, masked = masked, modifier = Modifier.fillMaxWidth()) }
                }
            }

            if (DashboardWidget.BUDGET_PROGRESS in state.visibleWidgets) {
                item {
                    BudgetOverviewCard(
                        state = state,
                        masked = masked,
                        onCreateBudget = onQuickCreateBudget,
                    )
                }
            }

            // Lower Row: Recent Transactions + Savings Goals + Upcoming Bills + AI Insight
            if (isWideLayout) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        if (DashboardWidget.RECENT_TRANSACTIONS in state.visibleWidgets) {
                            RecentTransactionsCard(
                                state = state,
                                masked = masked,
                                onViewAll = onQuickOpenTransactions,
                                modifier = Modifier.weight(1.1f),
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                        ) {
                            if (DashboardWidget.SAVINGS_GOALS in state.visibleWidgets) {
                                SavingsGoalsOverviewCard(state = state, masked = masked, onOpenGoals = onQuickOpenGoals)
                            }
                            if (DashboardWidget.UPCOMING_BILLS in state.visibleWidgets) {
                                UpcomingBillsCard(state = state, masked = masked, onOpenBills = onQuickOpenBills)
                            }
                        }
                    }
                }
            } else {
                if (DashboardWidget.RECENT_TRANSACTIONS in state.visibleWidgets) {
                    item { RecentTransactionsCard(state = state, masked = masked, onViewAll = onQuickOpenTransactions) }
                }
                if (DashboardWidget.SAVINGS_GOALS in state.visibleWidgets) {
                    item { SavingsGoalsOverviewCard(state = state, masked = masked, onOpenGoals = onQuickOpenGoals) }
                }
                if (DashboardWidget.UPCOMING_BILLS in state.visibleWidgets) {
                    item { UpcomingBillsCard(state = state, masked = masked, onOpenBills = onQuickOpenBills) }
                }
            }

            if (DashboardWidget.AI_SUMMARY in state.visibleWidgets) {
                item {
                    PocketPilotCard(
                        containerColor = colors.elevatedSurface,
                        borderColor = colors.emeraldAccent.copy(alpha = 0.35f),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f),
                            ) {
                                Icon(Icons.Outlined.AutoAwesome, contentDescription = null, tint = colors.emeraldAccent, modifier = Modifier.size(20.dp))
                                Column {
                                    Text(
                                        text = "PocketPilot AI Insight",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = colors.textPrimary,
                                    )
                                    Text(
                                        text = "Local Offline AI • Habit Wellness ${state.wellnessScore}/100 (${state.wellnessBand})",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = colors.emeraldAccent,
                                    )
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                SecondaryButton(text = "Wellness", onClick = onQuickOpenWellness)
                                PrimaryButton(text = "Ask AI", onClick = onQuickOpenAi)
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = if (masked) "Sensitive figures hidden. Disable privacy mask to view breakdown." else state.aiSummary,
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textSecondary,
                        )
                        if (state.wellnessTopAction.isNotBlank() && !masked) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Next step: ${state.wellnessTopAction}",
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.textMuted,
                            )
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(24.dp)) }
        }
    }
}

@Composable
private fun NetWorthHeroCard(
    state: DashboardUiState,
    masked: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = PocketPilotThemeTokens.colors
    val motion = PocketPilotThemeTokens.motion
    PocketPilotCard(
        modifier = modifier,
        containerColor = colors.elevatedSurface,
        borderColor = colors.emeraldAccent.copy(alpha = 0.3f),
        radius = PocketPilotThemeTokens.radii.featureCard,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Total Net Worth", style = MaterialTheme.typography.labelMedium, color = colors.textMuted)
            FinancialTrendBadge(deltaPercent = state.netWorthDeltaPercent)
        }
        Spacer(modifier = Modifier.height(8.dp))
        AnimatedContent(
            targetState = masked,
            transitionSpec = {
                fadeIn(tween(motion.stateTransitionMs)) togetherWith fadeOut(tween(motion.stateTransitionMs))
            },
        ) { isMasked ->
            CurrencyAmount(
                amount = state.netWorth,
                masked = isMasked,
                large = true,
                color = colors.textPrimary,
            )
        }
        Spacer(modifier = Modifier.height(12.dp))
        HorizontalDivider(color = colors.cardBorder)
        Spacer(modifier = Modifier.height(12.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Available", style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                CurrencyAmount(amount = state.availableBalance, masked = masked, color = colors.incomeGreen)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text("Assets", style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                CurrencyAmount(amount = state.totalAssets, masked = masked, color = colors.textPrimary)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text("Credit Liabilities", style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                CurrencyAmount(amount = state.totalLiabilities, masked = masked, color = colors.expenseCoral)
            }
        }
    }
}

private data class QuickAction(
    val label: String,
    val icon: ImageVector,
    val onClick: () -> Unit,
)

@Composable
private fun QuickActionGrid(
    isWideLayout: Boolean,
    actions: List<QuickAction>,
) {
    val colors = PocketPilotThemeTokens.colors
    val columns = if (isWideLayout) 6 else 2
    val rows = actions.chunked(columns)
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        rows.forEach { rowItems ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                rowItems.forEach { action ->
                    PocketPilotCard(
                        onClick = action.onClick,
                        containerColor = colors.deepSurface,
                        modifier = Modifier.weight(1f),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = action.icon,
                                contentDescription = null,
                                tint = colors.emeraldAccent,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = action.label,
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.textPrimary,
                                maxLines = 1,
                            )
                        }
                    }
                }
                repeat(columns - rowItems.size) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun CashFlowCard(state: DashboardUiState, modifier: Modifier = Modifier) {
    val colors = PocketPilotThemeTokens.colors
    PocketPilotCard(
        modifier = modifier.semantics {
            contentDescription = "Cash flow chart showing income versus expenses for ${state.cashFlowHistory.size} periods"
        },
    ) {
        Text("Cash Flow (Income vs. Expenses)", style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
        Spacer(modifier = Modifier.height(4.dp))
        Text("Calculated from stored ledger transactions", style = MaterialTheme.typography.bodyMedium, color = colors.textMuted)
        Spacer(modifier = Modifier.height(12.dp))
        if (state.cashFlowHistory.isEmpty()) {
            Text("No monthly cash-flow history yet.", style = MaterialTheme.typography.bodyMedium, color = colors.textMuted)
        } else {
            CashFlowBarChart(points = state.cashFlowHistory)
        }
    }
}

@Composable
private fun ExpenseBreakdownCard(
    state: DashboardUiState,
    masked: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = PocketPilotThemeTokens.colors
    PocketPilotCard(modifier = modifier) {
        Text("Expense Breakdown", style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
        Spacer(modifier = Modifier.height(12.dp))
        if (state.expenseBreakdown.isEmpty()) {
            Text("No categorized expenses recorded yet.", style = MaterialTheme.typography.bodyMedium, color = colors.textMuted)
        } else {
            ExpenseDonutChart(
                slices = state.expenseBreakdown.map {
                    CategorySlice(it.name, it.amount.minorUnits, if (masked) "••••" else it.amount.format(), Color(it.colorHex))
                },
                centerTitle = if (masked) "••••" else state.monthlyExpenses.format(),
                centerSubtitle = "Expenses",
            )
            Spacer(modifier = Modifier.height(12.dp))
            CategoryBreakdown(
                items = state.expenseBreakdown.map { Triple(it.name, it.amount, Color(it.colorHex)) },
                masked = masked,
            )
        }
    }
}

@Composable
private fun BudgetOverviewCard(
    state: DashboardUiState,
    masked: Boolean,
    onCreateBudget: () -> Unit,
) {
    val colors = PocketPilotThemeTokens.colors
    PocketPilotCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Budget Overview", style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
                Text(
                    text = if (state.budgets.isEmpty()) {
                        "No category budgets created yet"
                    } else {
                        "Utilization: ${state.overallBudgetUtilizationPercent}% • Remaining: ${state.remainingBudget.format(masked = masked)} • Alerts: ${state.overspendingAlertCount}"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (state.overspendingAlertCount > 0) colors.warningAmber else colors.textMuted,
                )
            }
            SecondaryButton(text = "Manage", onClick = onCreateBudget)
        }
        if (state.budgets.isNotEmpty()) {
            Spacer(modifier = Modifier.height(12.dp))
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                state.budgets.forEach { budget ->
                    val pct = (budget.utilizationFraction * 100f).toInt()
                    val alertText = when (budget.alertLevel) {
                        BudgetAlertLevel.EXCEEDED_100 -> "Budget limit exceeded"
                        BudgetAlertLevel.WARNING_80 -> "80%+ threshold reached"
                        BudgetAlertLevel.OK -> null
                    }
                    BudgetProgress(
                        title = budget.category,
                        spent = budget.spent,
                        limit = budget.limit,
                        utilizationPercent = pct,
                        alertLabel = alertText,
                        masked = masked,
                    )
                }
            }
        }
    }
}

@Composable
private fun RecentTransactionsCard(
    state: DashboardUiState,
    masked: Boolean,
    onViewAll: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = PocketPilotThemeTokens.colors
    PocketPilotCard(modifier = modifier) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Recent Activity", style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
            SecondaryButton(text = "View All", onClick = onViewAll)
        }
        Spacer(modifier = Modifier.height(8.dp))
        if (state.recentTransactions.isEmpty()) {
            Text("No transactions recorded yet.", style = MaterialTheme.typography.bodyMedium, color = colors.textMuted)
        } else {
            state.recentTransactions.forEachIndexed { idx, tx ->
                TransactionRow(
                    title = tx.title,
                    subtitle = "${tx.category} • ${tx.dateLabel}",
                    amount = tx.amount,
                    isIncome = tx.isIncome,
                    masked = masked,
                )
                if (idx < state.recentTransactions.lastIndex) {
                    HorizontalDivider(color = colors.cardBorder.copy(alpha = 0.5f))
                }
            }
        }
    }
}

@Composable
private fun SavingsGoalsOverviewCard(
    state: DashboardUiState,
    masked: Boolean,
    onOpenGoals: () -> Unit,
) {
    val colors = PocketPilotThemeTokens.colors
    PocketPilotCard(modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Savings Goals", style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
            SecondaryButton(text = "Goals", onClick = onOpenGoals)
        }
        Spacer(modifier = Modifier.height(10.dp))
        if (state.savingsGoals.isEmpty()) {
            Text("No active savings goals yet.", style = MaterialTheme.typography.bodyMedium, color = colors.textMuted)
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                state.savingsGoals.take(3).forEach { goal ->
                    GoalProgressCard(
                        name = goal.title,
                        saved = goal.saved,
                        target = goal.target,
                        progressPercent = (goal.progressFraction * 100f).toInt().coerceIn(0, 100),
                        timelineLabel = goal.targetDateLabel,
                        masked = masked,
                        onClick = onOpenGoals,
                    )
                }
            }
        }
    }
}

@Composable
private fun UpcomingBillsCard(
    state: DashboardUiState,
    masked: Boolean,
    onOpenBills: () -> Unit,
) {
    val colors = PocketPilotThemeTokens.colors
    PocketPilotCard(modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column {
                Text("Upcoming Bills", style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
                if (state.overdueBillsCount > 0) {
                    Text("${state.overdueBillsCount} overdue bill(s)", style = MaterialTheme.typography.labelMedium, color = colors.expenseCoral)
                }
            }
            SecondaryButton(text = "Bills", onClick = onOpenBills)
        }
        Spacer(modifier = Modifier.height(10.dp))
        if (state.upcomingBills.isEmpty()) {
            Text("No upcoming unpaid bills.", style = MaterialTheme.typography.bodyMedium, color = colors.textMuted)
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                state.upcomingBills.forEach { bill ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(bill.title, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                            Text(bill.dueLabel, style = MaterialTheme.typography.bodyMedium, color = colors.textMuted)
                        }
                        CurrencyAmount(amount = bill.amount, masked = masked, color = colors.textPrimary)
                    }
                }
            }
        }
        if (state.nextSubscriptionLabel != null) {
            Spacer(modifier = Modifier.height(8.dp))
            Text("Next renewal: ${state.nextSubscriptionLabel}", style = MaterialTheme.typography.labelMedium, color = colors.infoBlue)
        }
        if (state.recentBillPaymentLabel != null) {
            Spacer(modifier = Modifier.height(4.dp))
            Text("Latest payment: ${state.recentBillPaymentLabel}", style = MaterialTheme.typography.labelMedium, color = colors.incomeGreen)
        }
    }
}
