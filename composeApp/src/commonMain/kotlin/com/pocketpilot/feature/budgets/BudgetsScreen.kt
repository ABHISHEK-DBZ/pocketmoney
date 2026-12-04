package com.pocketpilot.feature.budgets

import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.PieChart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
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
import com.pocketpilot.core.ui.charts.RadialScoreGauge
import com.pocketpilot.core.ui.components.CurrencyAmount
import com.pocketpilot.core.ui.components.MetricBadge
import com.pocketpilot.core.ui.components.PocketCard
import com.pocketpilot.core.ui.components.PocketConfirmDialog
import com.pocketpilot.core.ui.components.PocketEmptyState
import com.pocketpilot.core.ui.components.PocketPageHeader
import com.pocketpilot.core.ui.components.PocketPrimaryButton
import com.pocketpilot.core.ui.components.PocketTextField
import com.pocketpilot.core.ui.components.PocketResponsivePage
import com.pocketpilot.core.ui.motion.PocketAnimatedProgressBar
import com.pocketpilot.core.ui.motion.PocketPhysicsReveal
import com.pocketpilot.core.ui.theme.PocketPilotThemeTokens
import com.pocketpilot.data.repository.FinanceRepository
import com.pocketpilot.domain.budget.BudgetAlertLevel
import com.pocketpilot.domain.budget.BudgetDefinition
import com.pocketpilot.domain.budget.BudgetEvaluation
import com.pocketpilot.domain.budget.BudgetOverview
import com.pocketpilot.domain.budget.BudgetPeriod
import com.pocketpilot.domain.model.Category
import com.pocketpilot.domain.model.TransactionItem
import com.pocketpilot.domain.model.TransactionKind
import kotlinx.coroutines.launch

@Composable
fun BudgetsScreen(
    overview: BudgetOverview,
    categories: List<Category>,
    transactions: List<TransactionItem> = emptyList(),
    repository: FinanceRepository,
    isSensitiveHidden: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = PocketPilotThemeTokens.colors
    val scope = rememberCoroutineScope()

    var showEditor by remember { mutableStateOf(false) }
    var editingBudget by remember { mutableStateOf<BudgetDefinition?>(null) }
    var selectedDetail by remember { mutableStateOf<BudgetEvaluation?>(null) }
    var pendingDelete by remember { mutableStateOf<BudgetDefinition?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val expenseCategories = categories.filter { it.kind == TransactionKind.EXPENSE }

    PocketResponsivePage(
        modifier = modifier,
        verticalSpacing = 14.dp,
    ) {
        item(key = "header") {
            PocketPageHeader(
                title = "Budgets",
                subtitle = "Monthly & weekly spending limits with rollover",
            )
        }

        if (overview.evaluations.isNotEmpty()) {
            item(key = "create_btn") {
                PocketPhysicsReveal(index = 1) {
                    PocketPrimaryButton(
                        text = "+ Create Budget",
                        onClick = {
                            editingBudget = null
                            showEditor = true
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }

        item(key = "hero") {
            PocketPhysicsReveal(index = 2) {
            val limitMinor = overview.totalEffectiveLimit.minorUnits.coerceAtLeast(1L)
            val usedFraction = if (overview.totalEffectiveLimit.minorUnits > 0L) {
                (overview.totalSpent.minorUnits.toFloat() / limitMinor.toFloat()).coerceIn(0f, 1.5f)
            } else {
                0f
            }
            val usedPct = (usedFraction * 100f).toInt()
            val gaugeAccent = when {
                usedPct >= 100 -> Color(0xFFFF8A8A)
                usedPct >= 80 -> Color(0xFFF5B74F)
                else -> Color(0xFF4CE88A)
            }
            val heroGradient = Brush.linearGradient(
                colors = listOf(Color(0xFF071F15), Color(0xFF0E3E2A), Color(0xFF165B3E)),
            )

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(heroGradient)
                        .padding(18.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = "TOTAL BUDGET LIMIT",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.72f),
                                maxLines = 1,
                            )
                            CurrencyAmount(
                                amount = overview.totalEffectiveLimit,
                                masked = isSensitiveHidden,
                                large = true,
                                color = Color.White,
                            )
                            Text(
                                text = if (overview.evaluations.isEmpty()) "No active limits yet" else "${overview.evaluations.size} active budgets",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.76f),
                                maxLines = 1,
                            )
                        }
                        RadialScoreGauge(
                            progressFraction = usedFraction.coerceIn(0f, 1f),
                            centerValue = "$usedPct%",
                            centerLabel = "Used",
                            accentColor = gaugeAccent,
                            trackColor = Color.White.copy(alpha = 0.14f),
                            textColor = Color.White,
                            subtitleColor = Color.White.copy(alpha = 0.72f),
                            size = 112.dp,
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    PocketCard(modifier = Modifier.weight(1f)) {
                        Text("Spent", style = MaterialTheme.typography.labelSmall, color = colors.textMuted, maxLines = 1)
                        Spacer(modifier = Modifier.height(4.dp))
                        CurrencyAmount(
                            amount = overview.totalSpent,
                            masked = isSensitiveHidden,
                            color = colors.expenseCoral,
                        )
                    }
                    PocketCard(modifier = Modifier.weight(1f)) {
                        Text("Remaining", style = MaterialTheme.typography.labelSmall, color = colors.textMuted, maxLines = 1)
                        Spacer(modifier = Modifier.height(4.dp))
                        CurrencyAmount(
                            amount = overview.totalRemaining,
                            masked = isSensitiveHidden,
                            color = if (overview.totalRemaining.isNegative) colors.expenseCoral else colors.incomeGreen,
                        )
                    }
                }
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

                PocketCard(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { selectedDetail = eval },
                ) {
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
                    PocketAnimatedProgressBar(
                        progress = eval.utilizationBasisPoints / 10_000f,
                        color = alertColor,
                        height = 9.dp,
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
        CreateBudgetWizard(
            initial = editingBudget,
            categories = expenseCategories,
            transactions = transactions,
            onClose = {
                showEditor = false
                editingBudget = null
            },
            onSave = { name, categoryId, period, limit, rollover ->
                errorMessage = null
                if (editingBudget == null) {
                    repository.createBudget(name, categoryId, period, limit, rollover)
                } else {
                    repository.updateBudget(editingBudget!!.id, name, categoryId, period, limit, rollover)
                }
            },
        )
    }

    if (selectedDetail != null) {
        BudgetDetailSheet(
            eval = selectedDetail!!,
            transactions = transactions.filter { tx ->
                tx.kind == TransactionKind.EXPENSE &&
                    (selectedDetail!!.definition.categoryId == null || tx.categoryId == selectedDetail!!.definition.categoryId)
            },
            isSensitiveHidden = isSensitiveHidden,
            onEdit = {
                editingBudget = selectedDetail!!.definition
                selectedDetail = null
                showEditor = true
            },
            onDelete = {
                pendingDelete = selectedDetail!!.definition
                selectedDetail = null
            },
            onDismiss = { selectedDetail = null },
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

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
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
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.deepSurface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = if (initial == null) "Create Spending Budget" else "Edit Budget",
                style = MaterialTheme.typography.headlineMedium,
                color = colors.textPrimary,
            )
            Text(
                text = "Set a smart limit with automatic rollover & 80% alerts",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textMuted,
            )
            PocketTextField(value = name, onValueChange = { name = it }, label = "Budget Name")
            PocketTextField(
                value = limitText,
                onValueChange = { limitText = it },
                label = "Spending Limit (${currency.code})",
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("1000", "2500", "5000", "10000", "25000").forEach { preset ->
                    FilterChip(
                        selected = limitText == preset,
                        onClick = { limitText = preset },
                        label = { Text("${currency.symbol}$preset") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = colors.emeraldContainer,
                            selectedLabelColor = colors.emeraldAccent,
                        ),
                    )
                }
            }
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
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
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
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                TextButton(onClick = onDismiss, modifier = Modifier.weight(1f)) {
                    Text("Cancel", color = colors.textMuted)
                }
                PocketPrimaryButton(
                    text = "Save Budget",
                    enabled = name.isNotBlank() && limitText.isNotBlank(),
                    onClick = {
                        val limit = Money.parse(limitText, currency)
                        onSave(name, categoryId, period, limit, rolloverEnabled)
                    },
                    modifier = Modifier.weight(2f),
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BudgetDetailSheet(
    eval: BudgetEvaluation,
    transactions: List<TransactionItem>,
    isSensitiveHidden: Boolean,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = PocketPilotThemeTokens.colors
    val def = eval.definition
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val accent = when (eval.alertLevel) {
        BudgetAlertLevel.OK -> colors.emeraldAccent
        BudgetAlertLevel.WARNING_80 -> colors.warningAmber
        BudgetAlertLevel.EXCEEDED_100 -> colors.expenseCoral
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.deepSurface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(def.name, style = MaterialTheme.typography.headlineMedium, color = colors.textPrimary)
                    Text(
                        "${def.period.label} • ${def.categoryName ?: "All Categories"}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textMuted,
                    )
                }
                MetricBadge(text = "${eval.utilizationPercent}% Used", containerColor = accent, contentColor = accent)
            }

            PocketAnimatedProgressBar(progress = eval.utilizationBasisPoints / 10_000f, color = accent, height = 10.dp)

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Column {
                    Text("Spent", style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                    CurrencyAmount(amount = eval.spent, masked = isSensitiveHidden, color = colors.expenseCoral)
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text("Remaining", style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                    CurrencyAmount(amount = eval.remaining, masked = isSensitiveHidden, color = colors.incomeGreen)
                }
            }

            Text(eval.recommendation, style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)

            Text(
                text = "Recent Transactions (${transactions.size})",
                style = MaterialTheme.typography.titleMedium,
                color = colors.textPrimary,
            )
            if (transactions.isEmpty()) {
                Text("No matching expenses recorded in this category yet.", style = MaterialTheme.typography.bodyMedium, color = colors.textMuted)
            } else {
                transactions.take(5).forEach { tx ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(tx.title, style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
                            Text(tx.accountName, style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                        }
                        CurrencyAmount(amount = tx.amount, masked = isSensitiveHidden, prefix = "-", color = colors.expenseCoral)
                    }
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                TextButton(onClick = onDelete, modifier = Modifier.weight(1f)) {
                    Text("Delete", color = colors.expenseCoral)
                }
                PocketPrimaryButton(text = "Edit Budget", onClick = onEdit, modifier = Modifier.weight(2f))
            }
        }
    }
}
