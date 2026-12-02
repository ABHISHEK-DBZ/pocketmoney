package com.pocketpilot.feature.analytics

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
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
import com.pocketpilot.core.ui.components.PocketEmptyState
import com.pocketpilot.core.ui.theme.PocketPilotThemeTokens
import com.pocketpilot.domain.analytics.AnalyticsDateRange
import com.pocketpilot.domain.analytics.AnalyticsFilter
import com.pocketpilot.domain.analytics.AnalyticsReport
import com.pocketpilot.domain.budget.BudgetAlertLevel
import com.pocketpilot.domain.model.FinancialAccount

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AnalyticsScreen(
    report: AnalyticsReport,
    filter: AnalyticsFilter,
    accounts: List<FinancialAccount>,
    onFilterChange: (AnalyticsFilter) -> Unit,
    isSensitiveHidden: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = PocketPilotThemeTokens.colors

    LazyColumn(
        modifier = modifier.fillMaxSize().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Spacer(modifier = Modifier.height(4.dp))
            Text("Financial Analytics", style = MaterialTheme.typography.headlineMedium, color = colors.textPrimary)
            Text(
                "Computed from persisted transactions • Internal transfers excluded",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textMuted,
            )
        }

        item {
            PocketCard(modifier = Modifier.fillMaxWidth()) {
                Text("Date Range & Account Filters", style = MaterialTheme.typography.labelMedium, color = colors.textMuted)
                Spacer(modifier = Modifier.height(6.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    AnalyticsDateRange.entries.filter { it != AnalyticsDateRange.CUSTOM }.forEach { range ->
                        FilterChip(
                            selected = filter.dateRange == range,
                            onClick = { onFilterChange(filter.copy(dateRange = range)) },
                            label = { Text(range.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = colors.emeraldContainer,
                                selectedLabelColor = colors.emeraldAccent,
                            ),
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(
                        selected = filter.accountId == null,
                        onClick = { onFilterChange(filter.copy(accountId = null)) },
                        label = { Text("All Accounts") },
                    )
                    accounts.filter { !it.isArchived }.forEach { acc ->
                        FilterChip(
                            selected = filter.accountId == acc.id,
                            onClick = { onFilterChange(filter.copy(accountId = acc.id)) },
                            label = { Text(acc.name) },
                        )
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                PocketCard(modifier = Modifier.weight(1f)) {
                    Text("Income", style = MaterialTheme.typography.labelMedium, color = colors.textMuted)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        report.totalIncome.format(masked = isSensitiveHidden),
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = colors.incomeGreen,
                    )
                }
                PocketCard(modifier = Modifier.weight(1f)) {
                    Text("Expenses", style = MaterialTheme.typography.labelMedium, color = colors.textMuted)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        report.totalExpenses.format(masked = isSensitiveHidden),
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = colors.expenseCoral,
                    )
                }
                PocketCard(modifier = Modifier.weight(1f)) {
                    Text("Savings Rate", style = MaterialTheme.typography.labelMedium, color = colors.textMuted)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        "${report.savingsRatePercent}%",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = colors.emeraldAccent,
                    )
                }
            }
        }

        item {
            PocketCard(modifier = Modifier.fillMaxWidth()) {
                Text("Monthly Cash-Flow Trend (6 Months Actuals)", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                Spacer(modifier = Modifier.height(10.dp))
                CashFlowBarChart(points = report.monthlyCashFlow)
            }
        }

        item {
            PocketCard(modifier = Modifier.fillMaxWidth()) {
                Text("Weekly Cash-Flow Trend (Last 4 Weeks)", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                Spacer(modifier = Modifier.height(10.dp))
                CashFlowBarChart(points = report.weeklyCashFlow)
            }
        }

        item {
            PocketCard(modifier = Modifier.fillMaxWidth()) {
                Text("Category Expense Breakdown", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                Spacer(modifier = Modifier.height(10.dp))
                if (report.categoryBreakdown.isEmpty()) {
                    PocketEmptyState(
                        title = "No expenses in selected range",
                        description = "Try widening the date range or switching accounts.",
                    )
                } else {
                    ExpenseDonutChart(
                        slices = report.categoryBreakdown.map {
                            CategorySlice(
                                name = "${it.categoryName} (${it.sharePercent}%)",
                                amountMinor = it.amount.minorUnits,
                                formattedAmount = it.amount.format(masked = isSensitiveHidden),
                                color = Color(it.colorHex),
                            )
                        },
                        centerTitle = report.totalExpenses.format(masked = isSensitiveHidden),
                        centerSubtitle = filter.dateRange.label,
                    )
                }
            }
        }

        if (report.budgetComparisons.isNotEmpty()) {
            item {
                PocketCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Budget vs. Actual Comparison", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    Spacer(modifier = Modifier.height(10.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        report.budgetComparisons.forEach { eval ->
                            val barColor = when (eval.alertLevel) {
                                BudgetAlertLevel.EXCEEDED_100 -> colors.expenseCoral
                                BudgetAlertLevel.WARNING_80 -> colors.warningAmber
                                BudgetAlertLevel.OK -> colors.emeraldAccent
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(eval.definition.name, style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
                                    Text(
                                        "${eval.spent.format(masked = isSensitiveHidden)} / ${eval.effectiveLimit.format(masked = isSensitiveHidden)} (${eval.utilizationPercent}%)",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = barColor,
                                    )
                                }
                                GoalProgressBar(progressFraction = eval.utilizationBasisPoints / 10_000f, accentColor = barColor)
                            }
                        }
                    }
                }
            }
        }

        if (report.accountBreakdown.isNotEmpty()) {
            item {
                PocketCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Account-Wise Flow", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    Spacer(modifier = Modifier.height(8.dp))
                    report.accountBreakdown.forEachIndexed { idx, acc ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(acc.accountName, style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
                            Text(
                                "+${acc.inflow.format(masked = isSensitiveHidden)} / -${acc.outflow.format(masked = isSensitiveHidden)}",
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.textSecondary,
                            )
                        }
                        if (idx < report.accountBreakdown.lastIndex) {
                            HorizontalDivider(color = colors.cardBorder.copy(alpha = 0.5f))
                        }
                    }
                }
            }
        }

        item {
            PocketCard(
                containerColor = colors.elevatedSurface,
                borderColor = colors.infoBlue.copy(alpha = 0.4f),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Cash-Flow Projection (Estimated)", style = MaterialTheme.typography.titleMedium, color = colors.infoBlue)
                    MetricBadge(text = "Estimate", containerColor = colors.infoBlue, contentColor = colors.infoBlue)
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    "Based on historical monthly averages: Income ${report.projectedMonthlyIncome.format(masked = isSensitiveHidden)}, " +
                        "Expense ${report.projectedMonthlyExpense.format(masked = isSensitiveHidden)}, " +
                        "Projected Net ${report.projectedMonthlySavings.format(masked = isSensitiveHidden)}.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary,
                )
            }
        }

        if (report.spendingAnomalies.isNotEmpty()) {
            item {
                PocketCard(modifier = Modifier.fillMaxWidth(), borderColor = colors.warningAmber.copy(alpha = 0.5f)) {
                    Text("Spending Anomalies Detected", style = MaterialTheme.typography.titleMedium, color = colors.warningAmber)
                    Spacer(modifier = Modifier.height(8.dp))
                    report.spendingAnomalies.forEach { anomaly ->
                        Text("• ${anomaly.title}: ${anomaly.reason}", style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
                    }
                }
            }
        }

        if (report.recurringExpenses.isNotEmpty()) {
            item {
                PocketCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Recurring Expense Patterns", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    Spacer(modifier = Modifier.height(8.dp))
                    report.recurringExpenses.forEach { rec ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text("${rec.title} (${rec.occurrences}x)", style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
                            Text(rec.averageAmount.format(masked = isSensitiveHidden), style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(24.dp)) }
    }
}
