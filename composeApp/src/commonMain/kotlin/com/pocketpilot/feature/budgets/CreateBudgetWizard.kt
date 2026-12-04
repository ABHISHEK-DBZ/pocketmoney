package com.pocketpilot.feature.budgets

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pocketpilot.core.money.CurrencyCode
import com.pocketpilot.core.money.Money
import com.pocketpilot.core.ui.charts.CategoryAvatarIcon
import com.pocketpilot.core.ui.components.MetricBadge
import com.pocketpilot.core.ui.components.PocketCard
import com.pocketpilot.core.ui.components.PocketPrimaryButton
import com.pocketpilot.core.ui.components.PocketSecondaryButton
import com.pocketpilot.core.ui.components.PocketTextField
import com.pocketpilot.core.ui.motion.PocketAnimatedProgressBar
import com.pocketpilot.core.ui.navigation.PlatformBackHandler
import com.pocketpilot.core.ui.theme.PocketPilotThemeTokens
import com.pocketpilot.domain.budget.BudgetDefinition
import com.pocketpilot.domain.budget.BudgetPeriod
import com.pocketpilot.domain.model.Category
import com.pocketpilot.domain.model.TransactionItem
import com.pocketpilot.domain.model.TransactionKind
import kotlinx.coroutines.launch

/**
 * Full-screen 7-step Create / Edit Budget Wizard:
 * 1. Details -> 2. Categories -> 3. Spending Limit -> 4. AI Historical Recommendation
 * -> 5. Alert Configuration -> 6. Final Review -> 7. Creation Success
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CreateBudgetWizard(
    initial: BudgetDefinition?,
    categories: List<Category>,
    transactions: List<TransactionItem>,
    onClose: () -> Unit,
    onSave: suspend (
        name: String,
        categoryId: String?,
        period: BudgetPeriod,
        limit: Money,
        rolloverEnabled: Boolean,
    ) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = PocketPilotThemeTokens.colors
    val scope = rememberCoroutineScope()

    var currentStep by remember { mutableIntStateOf(1) }
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var period by remember { mutableStateOf(initial?.period ?: BudgetPeriod.MONTHLY) }
    var categoryId by remember { mutableStateOf(initial?.categoryId) }
    var categoryQuery by remember { mutableStateOf("") }
    var currency by remember { mutableStateOf(initial?.baseLimit?.currency ?: CurrencyCode.INR) }
    var limitText by remember {
        mutableStateOf(
            initial?.let { (it.baseLimit.minorUnits / it.baseLimit.currency.minorFactor).toString() } ?: "5000",
        )
    }
    var rolloverEnabled by remember { mutableStateOf(initial?.rolloverEnabled ?: true) }
    var alert50 by remember { mutableStateOf(true) }
    var alert80 by remember { mutableStateOf(true) }
    var alert100 by remember { mutableStateOf(true) }
    var isSaving by remember { mutableStateOf(false) }
    var saveError by remember { mutableStateOf<String?>(null) }

    val selectedCategory = categories.firstOrNull { it.id == categoryId }
    val filteredCategories = remember(categories, categoryQuery) {
        val q = categoryQuery.trim().lowercase()
        if (q.isEmpty()) categories else categories.filter { it.name.lowercase().contains(q) }
    }

    // Genuine historical spending calculation from actual TransactionItem records
    val historicalRecommendation = remember(transactions, categoryId, currency, period) {
        val matching = transactions.filter { tx ->
            tx.kind == TransactionKind.EXPENSE &&
                tx.amount.currency == currency &&
                (categoryId == null || tx.categoryId == categoryId)
        }
        if (matching.isEmpty()) {
            null
        } else {
            val totalMinor = matching.sumOf { it.amount.minorUnits }
            val avgMinor = if (period == BudgetPeriod.WEEKLY) (totalMinor / 4L).coerceAtLeast(100_00L) else totalMinor
            val roundedMajor = ((avgMinor / currency.minorFactor) / 100L).coerceAtLeast(5L) * 100L
            Triple(matching.size, Money(totalMinor, currency), roundedMajor)
        }
    }

    PlatformBackHandler(enabled = true) {
        when {
            currentStep == 7 -> onClose()
            currentStep > 1 -> currentStep--
            else -> onClose()
        }
    }

    Surface(
        modifier = modifier.fillMaxSize(),
        color = colors.midnightBackground,
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top Wizard Header + Step Progress Bar
            Surface(color = colors.deepSurface, border = BorderStroke(1.dp, colors.cardBorder)) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            IconButton(onClick = {
                                if (currentStep in 2..6) currentStep-- else onClose()
                            }) {
                                Icon(
                                    imageVector = if (currentStep in 2..6) Icons.AutoMirrored.Outlined.ArrowBack else Icons.Outlined.Close,
                                    contentDescription = "Back",
                                    tint = colors.textPrimary,
                                )
                            }
                            Column {
                                Text(
                                    text = if (initial == null) "Create Budget" else "Edit Budget",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = colors.textPrimary,
                                )
                                Text(
                                    text = "Step $currentStep of 7 • ${stepTitle(currentStep)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.textMuted,
                                )
                            }
                        }
                        if (currentStep < 7) {
                            MetricBadge(
                                text = "${(currentStep * 100) / 7}%",
                                containerColor = colors.emeraldContainer,
                                contentColor = colors.emeraldAccent,
                            )
                        }
                    }
                    PocketAnimatedProgressBar(
                        progress = currentStep / 7f,
                        color = colors.emeraldAccent,
                        trackColor = colors.elevatedSurface,
                        height = 6.dp,
                    )
                }
            }

            // Step Content
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
            ) {
                AnimatedContent(
                    targetState = currentStep,
                    transitionSpec = {
                        (fadeIn(tween(180)) + slideInHorizontally(tween(180)) { if (targetState > initialState) it / 8 else -it / 8 }) togetherWith
                            (fadeOut(tween(120)) + slideOutHorizontally(tween(120)) { if (targetState > initialState) -it / 8 else it / 8 })
                    },
                ) { step ->
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        when (step) {
                            1 -> {
                                Text("Budget Details", style = MaterialTheme.typography.headlineMedium, color = colors.textPrimary)
                                Text("Name your budget and choose how often it resets.", style = MaterialTheme.typography.bodyMedium, color = colors.textMuted)
                                PocketCard(modifier = Modifier.fillMaxWidth()) {
                                    PocketTextField(
                                        value = name,
                                        onValueChange = { name = it },
                                        label = "Budget Name (e.g. Monthly Dining)",
                                    )
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Text("Reset Period", style = MaterialTheme.typography.labelMedium, color = colors.textMuted)
                                    Spacer(modifier = Modifier.height(6.dp))
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Text(
                                        text = if (period == BudgetPeriod.MONTHLY) "Active cycle: 1st to last day of each calendar month." else "Active cycle: Rolling 7-day Monday–Sunday week.",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.textSecondary,
                                    )
                                }
                            }

                            2 -> {
                                Text("Choose Category", style = MaterialTheme.typography.headlineMedium, color = colors.textPrimary)
                                Text("Link this budget to a specific spending category or track all expenses.", style = MaterialTheme.typography.bodyMedium, color = colors.textMuted)
                                PocketTextField(
                                    value = categoryQuery,
                                    onValueChange = { categoryQuery = it },
                                    label = "Search categories…",
                                )
                                PocketCard(modifier = Modifier.fillMaxWidth()) {
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable { categoryId = null }
                                                .padding(vertical = 6.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Text("All Expense Categories", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                                            if (categoryId == null) {
                                                Icon(Icons.Outlined.Check, contentDescription = "Selected", tint = colors.emeraldAccent)
                                            }
                                        }
                                        HorizontalDivider(color = colors.cardBorder)
                                        filteredCategories.forEach { cat ->
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clickable {
                                                        categoryId = cat.id
                                                        if (name.isBlank()) name = "${cat.name} Budget"
                                                    }
                                                    .padding(vertical = 6.dp),
                                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                CategoryAvatarIcon(categoryName = cat.name, isIncome = false, size = 34.dp)
                                                Text(cat.name, style = MaterialTheme.typography.bodyLarge, color = colors.textPrimary, modifier = Modifier.weight(1f))
                                                if (categoryId == cat.id) {
                                                    Icon(Icons.Outlined.Check, contentDescription = "Selected", tint = colors.emeraldAccent)
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            3 -> {
                                Text("Set Spending Limit", style = MaterialTheme.typography.headlineMedium, color = colors.textPrimary)
                                Text("Define how much you plan to spend per ${period.label.lowercase()} cycle.", style = MaterialTheme.typography.bodyMedium, color = colors.textMuted)
                                PocketCard(modifier = Modifier.fillMaxWidth()) {
                                    PocketTextField(
                                        value = limitText,
                                        onValueChange = { limitText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                                        label = "Budget Limit (${currency.code})",
                                    )
                                    Spacer(modifier = Modifier.height(10.dp))
                                    val sliderVal = (limitText.toFloatOrNull() ?: 5000f).coerceIn(500f, 50000f)
                                    Slider(
                                        value = sliderVal,
                                        onValueChange = { limitText = ((it / 500f).toInt() * 500).toString() },
                                        valueRange = 500f..50000f,
                                        colors = SliderDefaults.colors(thumbColor = colors.emeraldAccent, activeTrackColor = colors.emeraldAccent),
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
                                }
                            }

                            4 -> {
                                Text("AI Budget Recommendation", style = MaterialTheme.typography.headlineMedium, color = colors.textPrimary)
                                Text("Deterministic insights derived strictly from your recorded transactions.", style = MaterialTheme.typography.bodyMedium, color = colors.textMuted)
                                PocketCard(modifier = Modifier.fillMaxWidth(), borderColor = colors.emeraldAccent.copy(alpha = 0.4f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Icon(Icons.Outlined.AutoAwesome, contentDescription = null, tint = colors.emeraldAccent)
                                        Text("Historical Spend Analysis", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                                    }
                                    Spacer(modifier = Modifier.height(10.dp))
                                    if (historicalRecommendation == null) {
                                        Text(
                                            text = "No genuine historical expense records found for ${selectedCategory?.name ?: "this selection"} yet. Your chosen limit of ${Money.parse(limitText.ifBlank { "0" }, currency).format()} will act as your baseline.",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = colors.textSecondary,
                                        )
                                    } else {
                                        val (txCount, totalSpent, suggestedMajor) = historicalRecommendation
                                        Text(
                                            text = "Found $txCount recorded expense(s) totaling ${totalSpent.format()} for ${selectedCategory?.name ?: "All Categories"}.",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = colors.textPrimary,
                                        )
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Text(
                                            text = "Suggested ${period.label.lowercase()} limit: ${currency.symbol}$suggestedMajor",
                                            style = PocketPilotThemeTokens.numeric.title,
                                            color = colors.emeraldAccent,
                                        )
                                        Spacer(modifier = Modifier.height(10.dp))
                                        PocketSecondaryButton(
                                            text = "Apply ${currency.symbol}$suggestedMajor",
                                            onClick = { limitText = suggestedMajor.toString() },
                                        )
                                    }
                                }
                            }

                            5 -> {
                                Text("Alert Configuration", style = MaterialTheme.typography.headlineMedium, color = colors.textPrimary)
                                Text("Choose when PocketPilot AI warns you about pacing.", style = MaterialTheme.typography.bodyMedium, color = colors.textMuted)
                                PocketCard(modifier = Modifier.fillMaxWidth()) {
                                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                        AlertToggleRow("50% Halfway Check-in", "Gentle mid-cycle pacing notice", alert50) { alert50 = it }
                                        HorizontalDivider(color = colors.cardBorder)
                                        AlertToggleRow("80% Warning Alert", "Early warning before hitting your cap", alert80) { alert80 = it }
                                        HorizontalDivider(color = colors.cardBorder)
                                        AlertToggleRow("100% Limit Reached", "Immediate alert when budget is exceeded", alert100) { alert100 = it }
                                        HorizontalDivider(color = colors.cardBorder)
                                        AlertToggleRow("Rollover Unspent Balance", "Carry unused funds to next ${period.label.lowercase()}", rolloverEnabled) { rolloverEnabled = it }
                                    }
                                }
                            }

                            6 -> {
                                Text("Review & Confirm", style = MaterialTheme.typography.headlineMedium, color = colors.textPrimary)
                                Text("Verify your budget configuration before saving.", style = MaterialTheme.typography.bodyMedium, color = colors.textMuted)
                                val parsedLimit = runCatching { Money.parse(limitText.ifBlank { "0" }, currency) }.getOrElse { Money.zero(currency) }
                                PocketCard(modifier = Modifier.fillMaxWidth()) {
                                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        ReviewRow("Budget Name", name.ifBlank { selectedCategory?.name ?: "Budget" })
                                        ReviewRow("Category", selectedCategory?.name ?: "All Categories")
                                        ReviewRow("Period", period.label)
                                        ReviewRow("Spending Limit", parsedLimit.format())
                                        ReviewRow("Rollover", if (rolloverEnabled) "Enabled" else "Off")
                                        ReviewRow("Alerts", listOfNotNull("50%".takeIf { alert50 }, "80%".takeIf { alert80 }, "100%".takeIf { alert100 }).joinToString(", ").ifBlank { "None" })
                                    }
                                }
                                if (saveError != null) {
                                    PocketCard(borderColor = colors.expenseCoral) {
                                        Text(saveError!!, color = colors.expenseCoral, style = MaterialTheme.typography.bodyMedium)
                                    }
                                }
                            }

                            7 -> {
                                Column(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 32.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(14.dp),
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = colors.emeraldAccent,
                                        modifier = Modifier.size(72.dp),
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(Icons.Outlined.Check, contentDescription = "Created", tint = Color.White, modifier = Modifier.size(36.dp))
                                        }
                                    }
                                    Text("Budget Active!", style = MaterialTheme.typography.headlineMedium, color = colors.textPrimary)
                                    Text(
                                        text = "${name.ifBlank { selectedCategory?.name ?: "Budget" }} • ${Money.parse(limitText.ifBlank { "0" }, currency).format()} / ${period.label}",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = colors.emeraldAccent,
                                    )
                                    Text(
                                        text = "PocketPilot AI is now tracking your spending against this limit in real time.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = colors.textMuted,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Bottom Action Bar
            Surface(color = colors.deepSurface, border = BorderStroke(1.dp, colors.cardBorder)) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (currentStep == 7) {
                        PocketPrimaryButton(
                            text = "Done",
                            onClick = onClose,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    } else {
                        if (currentStep > 1) {
                            PocketSecondaryButton(
                                text = "Back",
                                onClick = { currentStep-- },
                                modifier = Modifier.weight(1f),
                            )
                        }
                        val canProceed = when (currentStep) {
                            1 -> name.isNotBlank() || selectedCategory != null
                            3 -> (limitText.toDoubleOrNull() ?: 0.0) > 0.0
                            else -> true
                        }
                        PocketPrimaryButton(
                            text = if (currentStep == 6) (if (isSaving) "Saving…" else "Create Budget") else "Continue",
                            enabled = canProceed && !isSaving,
                            onClick = {
                                if (currentStep < 6) {
                                    if (currentStep == 1 && name.isBlank() && selectedCategory != null) {
                                        name = selectedCategory.name
                                    }
                                    currentStep++
                                } else {
                                    isSaving = true
                                    saveError = null
                                    scope.launch {
                                        try {
                                            val finalName = name.trim().ifBlank { selectedCategory?.name ?: "Monthly Budget" }
                                            val limit = Money.parse(limitText, currency)
                                            onSave(finalName, categoryId, period, limit, rolloverEnabled)
                                            isSaving = false
                                            currentStep = 7
                                        } catch (e: Throwable) {
                                            isSaving = false
                                            saveError = e.message ?: "Failed to save budget"
                                        }
                                    }
                                }
                            },
                            modifier = Modifier.weight(2f),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AlertToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    val colors = PocketPilotThemeTokens.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(Icons.Outlined.NotificationsActive, contentDescription = null, tint = colors.emeraldAccent, modifier = Modifier.size(18.dp))
            Column {
                Text(title, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                Text(subtitle, style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
            }
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun ReviewRow(label: String, value: String) {
    val colors = PocketPilotThemeTokens.colors
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = colors.textMuted)
        Text(value, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = colors.textPrimary)
    }
}

private fun stepTitle(step: Int): String = when (step) {
    1 -> "Details"
    2 -> "Categories"
    3 -> "Spending Limit"
    4 -> "AI Recommendation"
    5 -> "Alerts"
    6 -> "Final Review"
    else -> "Complete"
}
