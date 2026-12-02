package com.pocketpilot.feature.budgets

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
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.PieChart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.pocketpilot.core.money.CurrencyCode
import com.pocketpilot.core.money.Money
import com.pocketpilot.core.ui.charts.GoalProgressBar
import com.pocketpilot.core.ui.components.MetricBadge
import com.pocketpilot.core.ui.components.PocketCard
import com.pocketpilot.core.ui.components.PocketConfirmDialog
import com.pocketpilot.core.ui.components.PocketEmptyState
import com.pocketpilot.core.ui.components.PocketPrimaryButton
import com.pocketpilot.core.ui.components.PocketTextField
import com.pocketpilot.core.ui.theme.PocketPilotThemeTokens
import com.pocketpilot.data.repository.FinanceRepository
import com.pocketpilot.domain.budget.BudgetAlertLevel
import com.pocketpilot.domain.budget.BudgetDefinition
import com.pocketpilot.domain.budget.BudgetOverview
import com.pocketpilot.domain.budget.BudgetPeriod
import com.pocketpilot.domain.model.Category
import com.pocketpilot.domain.model.TransactionKind
import kotlinx.coroutines.launch

@Composable
fun BudgetsScreen(
    overview: BudgetOverview,
    categories: List<Category>,
    repository: FinanceRepository,
    isSensitiveHidden: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = PocketPilotThemeTokens.colors
    val scope = rememberCoroutineScope()

    var showEditor by remember { mutableStateOf(false) }
    var editingBudget by remember { mutableStateOf<BudgetDefinition?>(null) }
    var pendingDelete by remember { mutableStateOf<BudgetDefinition?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val expenseCategories = categories.filter { it.kind == TransactionKind.EXPENSE }

    LazyColumn(
        modifier = modifier.fillMaxSize().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text("Smart Budget Engine", style = MaterialTheme.typography.headlineMedium, color = colors.textPrimary)
                    Text(
                        "Monthly & weekly limits with rollover and 80%/100% alerts",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textMuted,
                    )
                }
                PocketPrimaryButton(
                    text = "Create Budget",
                    onClick = {
                        editingBudget = null
                        showEditor = true
                    },
                )
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                PocketCard(modifier = Modifier.weight(1f)) {
                    Text("Total Limit", style = MaterialTheme.typography.labelMedium, color = colors.textMuted)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        overview.totalEffectiveLimit.format(masked = isSensitiveHidden),
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = colors.textPrimary,
                    )
                }
                PocketCard(modifier = Modifier.weight(1f)) {
                    Text("Spent", style = MaterialTheme.typography.labelMedium, color = colors.textMuted)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        overview.totalSpent.format(masked = isSensitiveHidden),
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = colors.expenseCoral,
                    )
                }
                PocketCard(modifier = Modifier.weight(1f)) {
                    Text("Remaining", style = MaterialTheme.typography.labelMedium, color = colors.textMuted)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        overview.totalRemaining.format(masked = isSensitiveHidden),
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = if (overview.totalRemaining.isNegative) colors.expenseCoral else colors.incomeGreen,
                    )
                }
            }
        }

        if (errorMessage != null) {
            item {
                PocketCard(borderColor = colors.expenseCoral) {
                    Text(errorMessage!!, color = colors.expenseCoral, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }

        if (overview.evaluations.isEmpty()) {
            item {
                PocketEmptyState(
                    title = "No budgets configured",
                    description = "Create a monthly or weekly budget to track utilization and receive overspending alerts.",
                    icon = Icons.Outlined.PieChart,
                    actionLabel = "Create Budget",
                    onAction = {
                        editingBudget = null
                        showEditor = true
                    },
                )
            }
        } else {
            items(overview.evaluations, key = { it.definition.id }) { eval ->
                val def = eval.definition
                val (alertLabel, alertColor) = when (eval.alertLevel) {
                    BudgetAlertLevel.OK -> "${eval.utilizationPercent}% Used" to colors.emeraldAccent
                    BudgetAlertLevel.WARNING_80 -> "80%+ Warning (${eval.utilizationPercent}%)" to colors.warningAmber
                    BudgetAlertLevel.EXCEEDED_100 -> "Exceeded (${eval.utilizationPercent}%)" to colors.expenseCoral
                }

                PocketCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(def.name, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                                MetricBadge(text = def.period.label, containerColor = colors.infoBlue, contentColor = colors.infoBlue)
                                MetricBadge(text = alertLabel, containerColor = alertColor, contentColor = alertColor)
                            }
                            if (eval.rolloverBonus.isPositive) {
                                Text(
                                    "Includes +${eval.rolloverBonus.format(masked = isSensitiveHidden)} rollover from last ${def.period.label.lowercase()}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.emeraldAccent,
                                )
                            }
                        }
                        Row {
                            IconButton(onClick = {
                                editingBudget = def
                                showEditor = true
                            }) {
                                Icon(Icons.Outlined.Edit, contentDescription = "Edit budget", tint = colors.textSecondary)
                            }
                            IconButton(onClick = { pendingDelete = def }) {
                                Icon(Icons.Outlined.Delete, contentDescription = "Delete budget", tint = colors.expenseCoral)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    GoalProgressBar(
                        progressFraction = eval.utilizationBasisPoints / 10_000f,
                        accentColor = alertColor,
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "Actual: ${eval.spent.format(masked = isSensitiveHidden)} / ${eval.effectiveLimit.format(masked = isSensitiveHidden)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.textPrimary,
                        )
                        Text(
                            text = "Prev period: ${eval.previousPeriodSpent.format(masked = isSensitiveHidden)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.textMuted,
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = eval.recommendation,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary,
                    )
                }
            }
        }

        item { Spacer(modifier = Modifier.height(24.dp)) }
    }

    if (showEditor) {
        BudgetEditorDialog(
            initial = editingBudget,
            categories = expenseCategories,
            onDismiss = {
                showEditor = false
                editingBudget = null
            },
            onSave = { name, categoryId, period, limit, rollover ->
                scope.launch {
                    try {
                        errorMessage = null
                        if (editingBudget == null) {
                            repository.createBudget(name, categoryId, period, limit, rollover)
                        } else {
                            repository.updateBudget(editingBudget!!.id, name, categoryId, period, limit, rollover)
                        }
                        showEditor = false
                        editingBudget = null
                    } catch (e: Throwable) {
                        errorMessage = e.message ?: "Failed to save budget"
                    }
                }
            },
        )
    }

    if (pendingDelete != null) {
        PocketConfirmDialog(
            title = "Delete Budget",
            message = "Delete budget '${pendingDelete!!.name}'?",
            confirmLabel = "Delete",
            onConfirm = {
                val id = pendingDelete!!.id
                pendingDelete = null
                scope.launch { repository.deleteBudget(id) }
            },
            onDismiss = { pendingDelete = null },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BudgetEditorDialog(
    initial: BudgetDefinition?,
    categories: List<Category>,
    onDismiss: () -> Unit,
    onSave: (
        name: String,
        categoryId: String?,
        period: BudgetPeriod,
        limit: Money,
        rolloverEnabled: Boolean,
    ) -> Unit,
) {
    val colors = PocketPilotThemeTokens.colors
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var categoryId by remember { mutableStateOf(initial?.categoryId ?: categories.firstOrNull()?.id) }
    var period by remember { mutableStateOf(initial?.period ?: BudgetPeriod.MONTHLY) }
    var currency by remember { mutableStateOf(initial?.baseLimit?.currency ?: CurrencyCode.INR) }
    var limitText by remember {
        mutableStateOf(
            initial?.let {
                (it.baseLimit.minorUnits / it.baseLimit.currency.minorFactor).toString()
            } ?: "",
        )
    }
    var rolloverEnabled by remember { mutableStateOf(initial?.rolloverEnabled ?: false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.deepSurface,
        title = { Text(if (initial == null) "Create Budget" else "Edit Budget", color = colors.textPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                PocketTextField(value = name, onValueChange = { name = it }, label = "Budget Name")
                PocketTextField(
                    value = limitText,
                    onValueChange = { limitText = it },
                    label = "Spending Limit (${currency.code})",
                )
                Text("Period", style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    BudgetPeriod.entries.forEach { p ->
                        FilterChip(
                            selected = period == p,
                            onClick = { period = p },
                            label = { Text(p.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = colors.emeraldContainer,
                                selectedLabelColor = colors.emeraldAccent,
                            ),
                        )
                    }
                }
                Text("Category", style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(
                        selected = categoryId == null,
                        onClick = { categoryId = null },
                        label = { Text("All Categories") },
                    )
                    categories.forEach { cat ->
                        FilterChip(
                            selected = categoryId == cat.id,
                            onClick = {
                                categoryId = cat.id
                                if (name.isBlank()) name = cat.name
                            },
                            label = { Text(cat.name) },
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Rollover unspent balance", style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
                    Switch(checked = rolloverEnabled, onCheckedChange = { rolloverEnabled = it })
                }
            }
        },
        confirmButton = {
            PocketPrimaryButton(
                text = "Save",
                enabled = name.isNotBlank() && limitText.isNotBlank(),
                onClick = {
                    val limit = Money.parse(limitText, currency)
                    onSave(name, categoryId, period, limit, rolloverEnabled)
                },
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = colors.textMuted) }
        },
    )
}
