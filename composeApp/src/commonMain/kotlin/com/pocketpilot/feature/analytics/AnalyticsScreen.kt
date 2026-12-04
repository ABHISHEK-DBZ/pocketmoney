package com.pocketpilot.feature.analytics

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.pocketpilot.core.ui.charts.CashFlowBarChart
import com.pocketpilot.core.ui.charts.CategorySlice
import com.pocketpilot.core.ui.charts.ExpenseDonutChart
import com.pocketpilot.core.ui.charts.GoalProgressBar
import com.pocketpilot.core.ui.charts.SmoothAreaSplineChart
import com.pocketpilot.core.ui.components.FilterBar
import com.pocketpilot.core.ui.components.MetricBadge
import com.pocketpilot.core.ui.components.PocketCard
import com.pocketpilot.core.ui.components.PocketEmptyState
import com.pocketpilot.core.ui.components.PocketPageHeader
import com.pocketpilot.core.ui.components.PocketResponsivePage
import com.pocketpilot.core.ui.motion.PocketPhysicsReveal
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
    var splineShowIncome by remember { mutableStateOf(false) }

    PocketResponsivePage(
        modifier = modifier,
        verticalSpacing = 14.dp,
    ) {
        item(key = "header") {
            PocketPageHeader(
                title = "Analytics",
                subtitle = "Cash-flow trends, category insights & anomalies",
            )
        }

        item(key = "filters") {
            PocketPhysicsReveal(index = 1) {
                val activeAccounts = accounts.filter { !it.isArchived }
            val ranges = AnalyticsDateRange.entries.filter { it != AnalyticsDateRange.CUSTOM }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterBar(
                    items = ranges.map { it.label to (filter.dateRange == it) },
                    onSelect = { idx -> onFilterChange(filter.copy(dateRange = ranges[idx])) },
                )
                if (activeAccounts.isNotEmpty()) {
                    FilterBar(
                        items = listOf("All Accounts" to (filter.accountId == null)) +
                            activeAccounts.map { it.name to (filter.accountId == it.id) },
                        onSelect = { idx ->
                            val nextId = if (idx == 0) null else activeAccounts[idx - 1].id
                            onFilterChange(filter.copy(accountId = nextId))
                        },
                    )
                }
            }
            }
        }

        item(key = "hero") {
            PocketPhysicsReveal(index = 2) {
                val heroGradient = Brush.linearGradient(
                colors = listOf(Color(0xFF071F15), Color(0xFF0E3E2A), Color(0xFF165B3E)),
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(heroGradient)
                    .padding(18.dp),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "SAVINGS RATE",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.72f),
                                maxLines = 1,
                            )
                            Text(
                                text = "${report.savingsRatePercent}%",
                                style = MaterialTheme.typography.displayMedium.copy(fontWeight = FontWeight.Bold),
                                color = Color(0xFF4CE88A),
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = Color.White.copy(alpha = 0.12f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.20f)),
                        ) {
                            Text(
                                text = filter.dateRange.label,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = Color.White,
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color.White.copy(alpha = 0.10f))
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                        ) {
                            Text("Income", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.72f), maxLines = 1)
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = report.totalIncome.format(masked = isSensitiveHidden),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = Color(0xFF4CE88A),
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color.White.copy(alpha = 0.10f))
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                        ) {
                            Text("Expenses", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.72f), maxLines = 1)
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = report.totalExpenses.format(masked = isSensitiveHidden),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = Color(0xFFFF8A8A),
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
            }
        }

        if (report.monthlyCashFlow.isNotEmpty()) {
            item {
                PocketCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = if (splineShowIncome) "Income Curve" else "Spending Curve",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(colors.secondarySurface)
                                .padding(3.dp),
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            listOf("Expenses" to false, "Income" to true).forEach { (label, isInc) ->
                                val active = splineShowIncome == isInc
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(if (active) colors.emeraldAccent else Color.Transparent)
                                        .clickable { splineShowIncome = isInc }
                                        .padding(horizontal = 10.dp, vertical = 4.dp),
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = if (active) MaterialTheme.colorScheme.onPrimary else colors.textSecondary,
                                        maxLines = 1,
                                        softWrap = false,
                                    )
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    SmoothAreaSplineChart(
                        points = report.monthlyCashFlow,
                        showIncome = splineShowIncome,
                        accentColor = if (splineShowIncome) colors.incomeGreen else colors.emeraldAccent,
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
