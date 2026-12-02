package com.pocketpilot.feature.dashboard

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.pocketpilot.core.ui.charts.CashFlowBarChart
import com.pocketpilot.core.ui.charts.CategorySlice
import com.pocketpilot.core.ui.charts.ExpenseDonutChart
import com.pocketpilot.core.ui.charts.GoalProgressBar
import com.pocketpilot.core.ui.components.MetricBadge
import com.pocketpilot.core.ui.components.PocketCard
import com.pocketpilot.core.ui.components.PocketPrimaryButton
import com.pocketpilot.core.ui.components.PocketSecondaryButton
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
    onQuickImportCsv: () -> Unit = {},
    onQuickCreateBudget: () -> Unit = {},
    onQuickOpenWellness: () -> Unit = {},
    onQuickOpenAi: () -> Unit = {},
    onQuickOpenSimulator: () -> Unit = {},
    onQuickOpenVoice: () -> Unit = {},
    onQuickOpenBills: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val colors = PocketPilotThemeTokens.colors
    val masked = state.isSensitiveHidden

    LazyColumn(
        modifier = modifier.fillMaxSize().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = "Financial Overview",
                        style = MaterialTheme.typography.headlineMedium,
                        color = colors.textPrimary,
                    )
                    Text(
                        text = "Offline-first SQLDelight • Exact integer accounting",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textMuted,
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    PocketSecondaryButton(text = "Voice", onClick = onQuickOpenVoice)
                    PocketSecondaryButton(text = "Bills", onClick = onQuickOpenBills)
                    PocketSecondaryButton(text = "Import CSV", onClick = onQuickImportCsv)
                    PocketSecondaryButton(text = "What-If", onClick = onQuickOpenSimulator)
                    PocketPrimaryButton(text = "Ask AI", onClick = onQuickOpenAi)
                    IconButton(onClick = onToggleSensitive) {
                        Icon(
                            imageVector = if (masked) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                            contentDescription = if (masked) "Show balances" else "Hide balances",
                            tint = colors.textSecondary,
                        )
                    }
                    IconButton(onClick = onToggleCustomize) {
                        Icon(
                            imageVector = Icons.Outlined.Tune,
                            contentDescription = "Customize widgets",
                            tint = if (state.isCustomizingWidgets) colors.emeraldAccent else colors.textSecondary,
                        )
                    }
                }
            }
        }

        if (state.recentImportSummary != null) {
            item {
                PocketCard(
                    containerColor = colors.elevatedSurface,
                    borderColor = colors.infoBlue.copy(alpha = 0.5f),
                ) {
                    Text("Recent Import Activity", style = MaterialTheme.typography.labelMedium, color = colors.infoBlue)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(state.recentImportSummary, style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
                }
            }
        }

        if (state.isCustomizingWidgets) {
            item {
                PocketCard(containerColor = colors.elevatedSurface) {
                    Text(
                        text = "Customize Dashboard Widgets",
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textPrimary,
                    )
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

        // Top KPI Summary Grid
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    KpiCard(
                        title = "Total Net Worth",
                        value = state.netWorth.format(masked = masked),
                        badgeText = "+6.4% MoM",
                        badgeColor = colors.incomeGreen,
                        modifier = Modifier.weight(1f),
                    )
                    KpiCard(
                        title = "Available Balance",
                        value = state.availableBalance.format(masked = masked),
                        badgeText = "Liquid",
                        badgeColor = colors.infoBlue,
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    KpiCard(
                        title = "Monthly Income",
                        value = state.monthlyIncome.format(masked = masked),
                        badgeText = "Inflow",
                        badgeColor = colors.incomeGreen,
                        modifier = Modifier.weight(1f),
                    )
                    KpiCard(
                        title = "Monthly Expenses",
                        value = state.monthlyExpenses.format(masked = masked),
                        badgeText = "Outflow",
                        badgeColor = colors.expenseCoral,
                        modifier = Modifier.weight(1f),
                    )
                    KpiCard(
                        title = "Monthly Savings",
                        value = state.monthlySavings.format(masked = masked),
                        badgeText = "${state.savingsRatePercent}% rate",
                        badgeColor = colors.emeraldAccent,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        if (DashboardWidget.AI_SUMMARY in state.visibleWidgets) {
            item {
                PocketCard(
                    containerColor = colors.elevatedSurface,
                    borderColor = colors.emeraldAccent.copy(alpha = 0.45f),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.AutoAwesome,
                                contentDescription = null,
                                tint = colors.emeraldAccent,
                                modifier = Modifier.size(20.dp),
                            )
                            Text(
                                text = "PocketPilot AI & Habit Wellness (${state.wellnessScore}/100)",
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.emeraldAccent,
                            )
                        }
                        PocketSecondaryButton(text = "Wellness", onClick = onQuickOpenWellness)
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = if (masked) "Sensitive figures hidden. Disable privacy mask to view breakdown." else state.aiSummary,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary,
                    )
                    if (!masked && state.wellnessTopAction.isNotBlank()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Recommended: ${state.wellnessTopAction}",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.infoBlue,
                        )
                    }
                }
            }
        }

        // Charts Row (responsive 2-column on wide screens, stacked on mobile)
        if (DashboardWidget.CASH_FLOW in state.visibleWidgets || DashboardWidget.EXPENSE_BREAKDOWN in state.visibleWidgets) {
            item {
                ResponsiveTwoColumn(
                    isWideLayout = isWideLayout,
                    first = if (DashboardWidget.CASH_FLOW in state.visibleWidgets) {
                        {
                            PocketCard(modifier = Modifier.fillMaxWidth()) {
                                Text("Cash Flow (6 Months)", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                                Spacer(modifier = Modifier.height(12.dp))
                                CashFlowBarChart(points = state.cashFlowHistory)
                            }
                        }
                    } else null,
                    second = if (DashboardWidget.EXPENSE_BREAKDOWN in state.visibleWidgets) {
                        {
                            PocketCard(modifier = Modifier.fillMaxWidth()) {
                                Text("Expense Breakdown", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                                Spacer(modifier = Modifier.height(12.dp))
                                ExpenseDonutChart(
                                    slices = state.expenseBreakdown.map {
                                        CategorySlice(
                                            name = it.name,
                                            amountMinor = it.amount.minorUnits,
                                            formattedAmount = it.amount.format(masked = masked),
                                            color = Color(it.colorHex),
                                        )
                                    },
                                    centerTitle = state.monthlyExpenses.format(masked = masked),
                                    centerSubtitle = "This Month",
                                )
                            }
                        }
                    } else null,
                )
            }
        }

        // Budgets & Savings Goals
        if (DashboardWidget.BUDGET_PROGRESS in state.visibleWidgets || DashboardWidget.SAVINGS_GOALS in state.visibleWidgets) {
            item {
                ResponsiveTwoColumn(
                    isWideLayout = isWideLayout,
                    first = if (DashboardWidget.BUDGET_PROGRESS in state.visibleWidgets) {
                        {
                            PocketCard(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text("Budget Progress", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                                    MetricBadge(
                                        text = "${state.overallBudgetUtilizationPercent}% • ${state.remainingBudget.format(masked = masked)} left",
                                        containerColor = if (state.overspendingAlertCount > 0) colors.warningAmber else colors.emeraldAccent,
                                        contentColor = if (state.overspendingAlertCount > 0) colors.warningAmber else colors.emeraldAccent,
                                    )
                                }
                                Spacer(modifier = Modifier.height(12.dp))
                                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    state.budgets.forEach { budget ->
                                        val barColor = when (budget.alertLevel) {
                                            BudgetAlertLevel.EXCEEDED_100 -> colors.expenseCoral
                                            BudgetAlertLevel.WARNING_80 -> colors.warningAmber
                                            BudgetAlertLevel.OK -> colors.emeraldAccent
                                        }
                                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                            ) {
                                                Text(budget.category, style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
                                                Text(
                                                    text = "${budget.spent.format(masked = masked)} / ${budget.limit.format(masked = masked)}",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = if (budget.alertLevel == BudgetAlertLevel.OK) colors.textMuted else barColor,
                                                )
                                            }
                                            GoalProgressBar(progressFraction = budget.utilizationFraction, accentColor = barColor)
                                        }
                                    }
                                }
                            }
                        }
                    } else null,
                    second = if (DashboardWidget.SAVINGS_GOALS in state.visibleWidgets) {
                        {
                            PocketCard(modifier = Modifier.fillMaxWidth()) {
                                Text("Savings Goals", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                                Spacer(modifier = Modifier.height(12.dp))
                                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    state.savingsGoals.forEach { goal ->
                                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                            ) {
                                                Text(goal.title, style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
                                                Text(
                                                    text = "${(goal.progressFraction * 100).toInt()}% • ${goal.targetDateLabel}",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = colors.emeraldAccent,
                                                )
                                            }
                                            GoalProgressBar(progressFraction = goal.progressFraction, accentColor = colors.infoBlue)
                                            Text(
                                                text = "${goal.saved.format(masked = masked)} of ${goal.target.format(masked = masked)}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = colors.textMuted,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    } else null,
                )
            }
        }

        // Recent Transactions & Upcoming Bills
        if (DashboardWidget.RECENT_TRANSACTIONS in state.visibleWidgets || DashboardWidget.UPCOMING_BILLS in state.visibleWidgets) {
            item {
                ResponsiveTwoColumn(
                    isWideLayout = isWideLayout,
                    first = if (DashboardWidget.RECENT_TRANSACTIONS in state.visibleWidgets) {
                        {
                            PocketCard(modifier = Modifier.fillMaxWidth()) {
                                Text("Recent Transactions", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                                Spacer(modifier = Modifier.height(10.dp))
                                state.recentTransactions.forEachIndexed { index, tx ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Column {
                                            Text(tx.title, style = MaterialTheme.typography.bodyLarge, color = colors.textPrimary)
                                            Text(
                                                text = "${tx.category} • ${tx.dateLabel}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = colors.textMuted,
                                            )
                                        }
                                        Text(
                                            text = if (tx.isIncome) {
                                                tx.amount.format(includeSign = true, masked = masked)
                                            } else {
                                                (-tx.amount).format(masked = masked)
                                            },
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                            color = if (tx.isIncome) colors.incomeGreen else colors.textPrimary,
                                        )
                                    }
                                    if (index < state.recentTransactions.lastIndex) {
                                        HorizontalDivider(color = colors.cardBorder.copy(alpha = 0.6f))
                                    }
                                }
                            }
                        }
                    } else null,
                    second = if (DashboardWidget.UPCOMING_BILLS in state.visibleWidgets) {
                        {
                            PocketCard(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text("Upcoming Bills", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                                    MetricBadge(
                                        text = "${state.monthlyRecurringTotal.format(masked = masked)}/mo" +
                                            if (state.overdueBillsCount > 0) " • ${state.overdueBillsCount} overdue" else "",
                                        containerColor = if (state.overdueBillsCount > 0) colors.expenseCoral else colors.infoBlue,
                                        contentColor = if (state.overdueBillsCount > 0) colors.expenseCoral else colors.infoBlue,
                                    )
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                state.nextSubscriptionLabel?.let {
                                    Text("Next renewal: $it", style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                                }
                                state.recentBillPaymentLabel?.let {
                                    Text(it, style = MaterialTheme.typography.labelSmall, color = colors.incomeGreen)
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                state.upcomingBills.forEachIndexed { index, bill ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Column {
                                            Text(bill.title, style = MaterialTheme.typography.bodyLarge, color = colors.textPrimary)
                                            Text(bill.dueLabel, style = MaterialTheme.typography.labelSmall, color = colors.warningAmber)
                                        }
                                        Text(
                                            text = bill.amount.format(masked = masked),
                                            style = MaterialTheme.typography.titleMedium,
                                            color = colors.textPrimary,
                                        )
                                    }
                                    if (index < state.upcomingBills.lastIndex) {
                                        HorizontalDivider(color = colors.cardBorder.copy(alpha = 0.6f))
                                    }
                                }
                            }
                        }
                    } else null,
                )
            }
        }

        item { Spacer(modifier = Modifier.height(24.dp)) }
    }
}

@Composable
private fun KpiCard(
    title: String,
    value: String,
    badgeText: String,
    badgeColor: Color,
    modifier: Modifier = Modifier,
) {
    val colors = PocketPilotThemeTokens.colors
    PocketCard(modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(title, style = MaterialTheme.typography.labelMedium, color = colors.textMuted)
            MetricBadge(text = badgeText, containerColor = badgeColor, contentColor = badgeColor)
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            color = colors.textPrimary,
        )
    }
}

@Composable
private fun ResponsiveTwoColumn(
    isWideLayout: Boolean,
    first: (@Composable () -> Unit)?,
    second: (@Composable () -> Unit)?,
) {
    if (first == null && second == null) return
    if (isWideLayout && first != null && second != null) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(modifier = Modifier.weight(1f)) { first() }
            Box(modifier = Modifier.weight(1f)) { second() }
        }
    } else {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            first?.invoke()
            second?.invoke()
        }
    }
}
