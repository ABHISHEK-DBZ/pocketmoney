package com.pocketpilot.feature.simulator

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.pocketpilot.core.money.Money
import com.pocketpilot.core.ui.charts.CashFlowBarChart
import com.pocketpilot.core.ui.components.MetricBadge
import com.pocketpilot.core.ui.components.PocketCard
import com.pocketpilot.core.ui.components.PocketPageHeader
import com.pocketpilot.core.ui.components.PocketSecondaryButton
import com.pocketpilot.core.ui.components.PocketTextField
import com.pocketpilot.core.ui.components.PocketResponsivePage
import com.pocketpilot.core.ui.motion.PocketPhysicsReveal
import com.pocketpilot.core.ui.theme.PocketPilotThemeTokens
import com.pocketpilot.domain.goals.GoalContribution
import com.pocketpilot.domain.goals.SavingsGoal
import com.pocketpilot.domain.simulator.ScenarioResult
import com.pocketpilot.domain.simulator.ScenarioType
import com.pocketpilot.domain.simulator.SimulatorBaseline
import com.pocketpilot.domain.simulator.WhatIfSimulator
import kotlinx.datetime.Clock

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SimulatorScreen(
    baseline: SimulatorBaseline,
    goals: List<SavingsGoal>,
    goalContributions: List<GoalContribution>,
    isSensitiveHidden: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = PocketPilotThemeTokens.colors
    val currency = baseline.currency

    var selectedScenario by remember { mutableStateOf(ScenarioType.MONTHLY_SAVINGS) }
    var savingsMonthlyText by remember { mutableStateOf("25000") }
    var savingsTargetText by remember { mutableStateOf("150000") }
    var expensePctBps by remember { mutableStateOf(1_000) } // 10%
    var incomeDropPctBps by remember { mutableStateOf(2_000) } // 20%
    var purchaseText by remember { mutableStateOf("50000") }
    var emergencyMonths by remember { mutableStateOf(6) }
    var selectedGoalId by remember(goals) { mutableStateOf(goals.firstOrNull()?.id ?: "") }
    var goalContribText by remember { mutableStateOf("20000") }

    val result: ScenarioResult? = remember(
        selectedScenario,
        baseline,
        savingsMonthlyText,
        savingsTargetText,
        expensePctBps,
        incomeDropPctBps,
        purchaseText,
        emergencyMonths,
        selectedGoalId,
        goalContribText,
        goals,
        goalContributions,
    ) {
        runCatching {
            when (selectedScenario) {
                ScenarioType.MONTHLY_SAVINGS -> WhatIfSimulator.simulateMonthlySavings(
                    baseline = baseline,
                    proposedMonthlySavings = Money.parse(savingsMonthlyText.ifBlank { "0" }, currency),
                    targetAmount = Money.parse(savingsTargetText.ifBlank { "1" }, currency),
                )
                ScenarioType.EXPENSE_INCREASE -> WhatIfSimulator.simulateExpenseIncrease(baseline, expensePctBps)
                ScenarioType.INCOME_REDUCTION -> WhatIfSimulator.simulateIncomeReduction(baseline, incomeDropPctBps)
                ScenarioType.LARGE_PURCHASE -> WhatIfSimulator.simulateLargePurchase(
                    baseline = baseline,
                    purchaseAmount = Money.parse(purchaseText.ifBlank { "1" }, currency),
                )
                ScenarioType.EMERGENCY_FUND -> WhatIfSimulator.simulateEmergencyFund(
                    baseline = baseline,
                    targetMonths = emergencyMonths,
                    currentEmergencySaved = baseline.availableBalance,
                )
                ScenarioType.GOAL_PROJECTION -> {
                    val goal = goals.firstOrNull { it.id == selectedGoalId } ?: goals.firstOrNull()
                    goal?.let {
                        WhatIfSimulator.simulateGoalProjection(
                            goal = it,
                            contributions = goalContributions,
                            simulatedMonthlyContribution = Money.parse(goalContribText.ifBlank { "0" }, it.targetAmount.currency),
                            nowEpochMs = Clock.System.now().toEpochMilliseconds(),
                        )
                    }
                }
            }
        }.getOrNull()
    }

    PocketResponsivePage(
        modifier = modifier,
        verticalSpacing = 14.dp,
    ) {
        item(key = "header") {
            PocketPageHeader(
                title = "What-If Simulator",
                subtitle = "Live projections — never modifies real records",
                trailing = {
                    PocketSecondaryButton(
                        text = "Reset",
                        onClick = {
                            savingsMonthlyText = "25000"
                            savingsTargetText = "150000"
                            expensePctBps = 1_000
                            incomeDropPctBps = 2_000
                            purchaseText = "50000"
                            emergencyMonths = 6
                            goalContribText = "20000"
                        },
                    )
                },
            )
        }

        item {
            PocketCard(modifier = Modifier.fillMaxWidth()) {
                Text("Select Scenario", style = MaterialTheme.typography.labelMedium, color = colors.textMuted)
                Spacer(modifier = Modifier.height(6.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    ScenarioType.entries.forEach { type ->
                        FilterChip(
                            selected = selectedScenario == type,
                            onClick = { selectedScenario = type },
                            label = { Text(type.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = colors.emeraldContainer,
                                selectedLabelColor = colors.emeraldAccent,
                            ),
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))

                val sliderColors = SliderDefaults.colors(
                    thumbColor = colors.emeraldAccent,
                    activeTrackColor = colors.emeraldAccent,
                    inactiveTrackColor = colors.secondarySurface,
                )

                when (selectedScenario) {
                    ScenarioType.MONTHLY_SAVINGS -> {
                        val monthlyNum = savingsMonthlyText.toFloatOrNull()?.coerceIn(1_000f, 200_000f) ?: 25_000f
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Monthly Savings", style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                            Text("${currency.symbol}${monthlyNum.toInt()}", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = colors.emeraldAccent)
                        }
                        Slider(
                            value = monthlyNum,
                            onValueChange = { savingsMonthlyText = (it / 1_000f).toInt().times(1_000).toString() },
                            valueRange = 1_000f..200_000f,
                            colors = sliderColors,
                        )
                        PocketTextField(
                            value = savingsMonthlyText,
                            onValueChange = { savingsMonthlyText = it },
                            label = "Proposed Monthly Savings (${currency.code})",
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        PocketTextField(
                            value = savingsTargetText,
                            onValueChange = { savingsTargetText = it },
                            label = "Target Amount (${currency.code})",
                        )
                    }
                    ScenarioType.EXPENSE_INCREASE -> {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Expense Increase %", style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                            Text("+${expensePctBps / 100}%", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = colors.expenseCoral)
                        }
                        Slider(
                            value = (expensePctBps / 100).toFloat(),
                            onValueChange = { expensePctBps = it.toInt() * 100 },
                            valueRange = 5f..50f,
                            steps = 8,
                            colors = sliderColors,
                        )
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(500 to "5%", 1_000 to "10%", 2_000 to "20%", 3_000 to "30%").forEach { (bps, lbl) ->
                                FilterChip(
                                    selected = expensePctBps == bps,
                                    onClick = { expensePctBps = bps },
                                    label = { Text(lbl) },
                                )
                            }
                        }
                    }
                    ScenarioType.INCOME_REDUCTION -> {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Income Reduction %", style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                            Text("-${incomeDropPctBps / 100}%", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = colors.warningAmber)
                        }
                        Slider(
                            value = (incomeDropPctBps / 100).toFloat(),
                            onValueChange = { incomeDropPctBps = it.toInt() * 100 },
                            valueRange = 5f..60f,
                            steps = 10,
                            colors = sliderColors,
                        )
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(1_000 to "10%", 2_000 to "20%", 3_000 to "30%", 5_000 to "50%").forEach { (bps, lbl) ->
                                FilterChip(
                                    selected = incomeDropPctBps == bps,
                                    onClick = { incomeDropPctBps = bps },
                                    label = { Text(lbl) },
                                )
                            }
                        }
                    }
                    ScenarioType.LARGE_PURCHASE -> {
                        PocketTextField(
                            value = purchaseText,
                            onValueChange = { purchaseText = it },
                            label = "Purchase Amount (${currency.code})",
                        )
                    }
                    ScenarioType.EMERGENCY_FUND -> {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Target Months of Expenses", style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                            Text("$emergencyMonths Months", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = colors.emeraldAccent)
                        }
                        Slider(
                            value = emergencyMonths.toFloat(),
                            onValueChange = { emergencyMonths = it.toInt().coerceIn(1, 24) },
                            valueRange = 1f..24f,
                            steps = 22,
                            colors = sliderColors,
                        )
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(3, 6, 9, 12).forEach { m ->
                                FilterChip(
                                    selected = emergencyMonths == m,
                                    onClick = { emergencyMonths = m },
                                    label = { Text("$m Months") },
                                )
                            }
                        }
                    }
                    ScenarioType.GOAL_PROJECTION -> {
                        if (goals.isEmpty()) {
                            Text("Create a savings goal first to simulate goal projections.", color = colors.textMuted)
                        } else {
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                goals.forEach { g ->
                                    FilterChip(
                                        selected = selectedGoalId == g.id,
                                        onClick = { selectedGoalId = g.id },
                                        label = { Text(g.title) },
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            PocketTextField(
                                value = goalContribText,
                                onValueChange = { goalContribText = it },
                                label = "Simulated Monthly Contribution (${currency.code})",
                            )
                        }
                    }
                }
            }
        }

        if (result != null) {
            item {
                PocketCard(
                    containerColor = colors.elevatedSurface,
                    borderColor = colors.infoBlue.copy(alpha = 0.45f),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(result.title, style = MaterialTheme.typography.titleMedium, color = colors.infoBlue)
                        MetricBadge(text = "Estimate", containerColor = colors.infoBlue, contentColor = colors.infoBlue)
                    }
                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        PocketCard(modifier = Modifier.weight(1f)) {
                            Text("Historical Baseline", style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                result.baselineMetric.format(masked = isSensitiveHidden),
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = colors.textPrimary,
                            )
                        }
                        PocketCard(modifier = Modifier.weight(1f)) {
                            Text("Simulated Outcome", style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                result.simulatedMetric.format(masked = isSensitiveHidden),
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = colors.emeraldAccent,
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Text(result.baselineSummary, style = MaterialTheme.typography.bodyMedium, color = colors.textMuted)
                    Text(result.simulatedSummary, style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(result.explanation, style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)

                    if (result.warningMessage != null) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Outlined.WarningAmber, contentDescription = null, tint = colors.warningAmber)
                            Text(result.warningMessage, style = MaterialTheme.typography.labelMedium, color = colors.warningAmber)
                        }
                    }
                }
            }

            if (result.projectionChart.isNotEmpty()) {
                item {
                    PocketCard(modifier = Modifier.fillMaxWidth()) {
                        Text("6-Month Scenario Comparison (Estimated)", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                        Spacer(modifier = Modifier.height(10.dp))
                        CashFlowBarChart(points = result.projectionChart)
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(24.dp)) }
    }
}
