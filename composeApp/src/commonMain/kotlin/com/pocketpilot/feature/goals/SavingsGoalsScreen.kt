package com.pocketpilot.feature.goals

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
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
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
import com.pocketpilot.core.ui.components.MetricBadge
import com.pocketpilot.core.ui.components.PocketCard
import com.pocketpilot.core.ui.components.PocketConfirmDialog
import com.pocketpilot.core.ui.components.PocketEmptyState
import com.pocketpilot.core.ui.components.PocketPageHeader
import com.pocketpilot.core.ui.components.PocketPrimaryButton
import com.pocketpilot.core.ui.components.PocketSecondaryButton
import com.pocketpilot.core.ui.components.PocketTextField
import com.pocketpilot.core.ui.components.PocketToggle
import com.pocketpilot.core.ui.components.PocketResponsivePage
import com.pocketpilot.core.ui.motion.PocketAnimatedProgressBar
import com.pocketpilot.core.ui.motion.PocketAnimatedScoreRing
import com.pocketpilot.core.ui.motion.PocketPhysicsReveal
import com.pocketpilot.core.ui.theme.PocketPilotThemeTokens
import com.pocketpilot.data.repository.FinanceRepository
import com.pocketpilot.domain.goals.ContributionFrequency
import com.pocketpilot.domain.goals.GoalContribution
import com.pocketpilot.domain.goals.GoalEvaluation
import com.pocketpilot.domain.goals.GoalPriority
import com.pocketpilot.domain.goals.GoalStatus
import com.pocketpilot.domain.goals.GoalTemplate
import com.pocketpilot.domain.goals.SavingsGoal
import com.pocketpilot.domain.model.FinancialAccount
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SavingsGoalsScreen(
    evaluations: List<GoalEvaluation>,
    accounts: List<FinancialAccount>,
    showArchived: Boolean,
    onToggleShowArchived: (Boolean) -> Unit,
    repository: FinanceRepository,
    isSensitiveHidden: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = PocketPilotThemeTokens.colors
    val scope = rememberCoroutineScope()
    val activeAccounts = accounts.filter { !it.isArchived }

    var showGoalEditor by remember { mutableStateOf(false) }
    var editingGoal by remember { mutableStateOf<SavingsGoal?>(null) }
    var contributingGoal by remember { mutableStateOf<SavingsGoal?>(null) }
    var pendingDeleteGoal by remember { mutableStateOf<SavingsGoal?>(null) }
    var pendingDeleteContribution by remember { mutableStateOf<GoalContribution?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    PocketResponsivePage(
        modifier = modifier,
        verticalSpacing = 14.dp,
    ) {
        item(key = "header") {
            PocketPageHeader(
                title = "Savings Goals",
                subtitle = "Track milestones & account-linked contributions",
            )
        }

        if (evaluations.isNotEmpty()) {
            item(key = "new_goal") {
                PocketPhysicsReveal(index = 1) {
                    PocketPrimaryButton(
                        text = "+ New Goal",
                        onClick = {
                            editingGoal = null
                            showGoalEditor = true
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Goals (${evaluations.size})", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Show archived", style = MaterialTheme.typography.labelMedium, color = colors.textMuted)
                    PocketToggle(
                        checked = showArchived,
                        onCheckedChange = onToggleShowArchived,
                        contentDescriptionText = "Show archived goals",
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

        if (evaluations.isEmpty()) {
            item {
                PocketEmptyState(
                    title = "No savings goals yet",
                    description = "Start with an Emergency Fund, Laptop, Education, Travel, or Custom goal.",
                    icon = Icons.Outlined.Savings,
                    actionLabel = "Create Goal",
                    onAction = {
                        editingGoal = null
                        showGoalEditor = true
                    },
                )
            }
        } else {
            items(evaluations, key = { it.goal.id }) { eval ->
                val goal = eval.goal
                val statusColor = when (goal.status) {
                    GoalStatus.ACTIVE -> colors.emeraldAccent
                    GoalStatus.COMPLETED -> colors.incomeGreen
                    GoalStatus.PAUSED -> colors.warningAmber
                    GoalStatus.ARCHIVED -> colors.textMuted
                }

                PocketCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        PocketAnimatedScoreRing(
                            progress = eval.progressBasisPoints / 10_000f,
                            accentColor = statusColor,
                            size = 54.dp,
                            strokeWidth = 5.dp,
                        ) {
                            Text(
                                text = "${eval.progressPercent}%",
                                style = PocketPilotThemeTokens.numeric.label.copy(fontWeight = FontWeight.Bold),
                                color = colors.textPrimary,
                            )
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(goal.title, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                MetricBadge(text = goal.status.label, containerColor = statusColor, contentColor = statusColor)
                                MetricBadge(
                                    text = "${goal.priority.label} Priority",
                                    containerColor = colors.infoBlue,
                                    contentColor = colors.infoBlue,
                                )
                            }
                        }
                    }
                    if (goal.description.isNotBlank()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(goal.description, style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    PocketAnimatedProgressBar(
                        progress = eval.progressBasisPoints / 10_000f,
                        color = statusColor,
                        height = 8.dp,
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "${goal.currentSavedAmount.format(masked = isSensitiveHidden)} / ${goal.targetAmount.format(masked = isSensitiveHidden)}",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.textPrimary,
                        )
                        Text(
                            text = "Left: ${eval.remainingAmount.format(masked = isSensitiveHidden)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.textMuted,
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Est. ${eval.estimatedCompletionLabel}",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.infoBlue,
                            )
                            eval.highestMilestone?.let {
                                Text(
                                    text = "Milestone: ${it.label}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.emeraldAccent,
                                )
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (goal.status == GoalStatus.ACTIVE && activeAccounts.isNotEmpty()) {
                                PocketSecondaryButton(
                                    text = "+ Contribute",
                                    onClick = { contributingGoal = goal },
                                )
                            }
                            if (goal.status != GoalStatus.ARCHIVED && goal.status != GoalStatus.COMPLETED) {
                                IconButton(onClick = {
                                    val next = if (goal.status == GoalStatus.PAUSED) GoalStatus.ACTIVE else GoalStatus.PAUSED
                                    scope.launch { repository.setGoalStatus(goal.id, next) }
                                }) {
                                    Icon(
                                        imageVector = if (goal.status == GoalStatus.PAUSED) Icons.Outlined.PlayArrow else Icons.Outlined.Pause,
                                        contentDescription = if (goal.status == GoalStatus.PAUSED) "Resume goal" else "Pause goal",
                                        tint = colors.textSecondary,
                                    )
                                }
                            }
                            IconButton(onClick = {
                                editingGoal = goal
                                showGoalEditor = true
                            }) {
                                Icon(Icons.Outlined.Edit, contentDescription = "Edit goal", tint = colors.textSecondary)
                            }
                            IconButton(onClick = {
                                val next = if (goal.status == GoalStatus.ARCHIVED) GoalStatus.ACTIVE else GoalStatus.ARCHIVED
                                scope.launch { repository.setGoalStatus(goal.id, next) }
                            }) {
                                Icon(Icons.Outlined.Archive, contentDescription = "Archive goal", tint = colors.textMuted)
                            }
                            IconButton(onClick = { pendingDeleteGoal = goal }) {
                                Icon(Icons.Outlined.Delete, contentDescription = "Delete goal", tint = colors.expenseCoral)
                            }
                        }
                    }

                    if (eval.contributions.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        HorizontalDivider(color = colors.cardBorder.copy(alpha = 0.5f))
                        Spacer(modifier = Modifier.height(6.dp))
                        Text("Contribution History", style = MaterialTheme.typography.labelMedium, color = colors.textMuted)
                        eval.contributions.take(4).forEach { contrib ->
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column {
                                    Text(
                                        "${contrib.accountName}${if (contrib.note.isNotBlank()) " • ${contrib.note}" else ""}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = colors.textSecondary,
                                    )
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        contrib.amount.format(includeSign = true, masked = isSensitiveHidden),
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = colors.incomeGreen,
                                    )
                                    IconButton(onClick = { pendingDeleteContribution = contrib }) {
                                        Icon(Icons.Outlined.Delete, contentDescription = "Remove contribution", tint = colors.textMuted)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(24.dp)) }
    }

    if (showGoalEditor) {
        CreateGoalWizard(
            initial = editingGoal,
            onClose = {
                showGoalEditor = false
                editingGoal = null
            },
            onSave = { title, desc, template, target, initialSaved, freq, planned, priority ->
                errorMessage = null
                if (editingGoal == null) {
                    repository.createSavingsGoal(
                        title = title,
                        description = desc,
                        template = template,
                        targetAmount = target,
                        initialSavedAmount = initialSaved,
                        contributionFrequency = freq,
                        plannedContribution = planned,
                        priority = priority,
                    )
                } else {
                    repository.updateSavingsGoal(
                        goalId = editingGoal!!.id,
                        title = title,
                        description = desc,
                        template = template,
                        targetAmount = target,
                        targetDateEpochMs = editingGoal!!.targetDateEpochMs,
                        contributionFrequency = freq,
                        plannedContribution = planned,
                        priority = priority,
                        status = editingGoal!!.status,
                    )
                }
            },
        )
    }

    if (contributingGoal != null && activeAccounts.isNotEmpty()) {
        GoalContributionDialog(
            goal = contributingGoal!!,
            accounts = activeAccounts.filter { it.currentBalance.currency == contributingGoal!!.targetAmount.currency },
            onDismiss = { contributingGoal = null },
            onConfirm = { accountId, amount, note ->
                scope.launch {
                    try {
                        errorMessage = null
                        repository.addGoalContribution(contributingGoal!!.id, accountId, amount, note)
                        contributingGoal = null
                    } catch (e: Throwable) {
                        errorMessage = e.message ?: "Failed to record contribution"
                    }
                }
            },
        )
    }

    if (pendingDeleteGoal != null) {
        PocketConfirmDialog(
            title = "Delete Savings Goal",
            message = "Delete '${pendingDeleteGoal!!.title}' and its contribution history?",
            confirmLabel = "Delete",
            onConfirm = {
                val id = pendingDeleteGoal!!.id
                pendingDeleteGoal = null
                scope.launch { repository.deleteSavingsGoal(id) }
            },
            onDismiss = { pendingDeleteGoal = null },
        )
    }

    if (pendingDeleteContribution != null) {
        PocketConfirmDialog(
            title = "Remove Contribution",
            message = "Remove contribution of ${pendingDeleteContribution!!.amount.format()} from this goal?",
            confirmLabel = "Remove",
            onConfirm = {
                val id = pendingDeleteContribution!!.id
                pendingDeleteContribution = null
                scope.launch { repository.removeGoalContribution(id) }
            },
            onDismiss = { pendingDeleteContribution = null },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
private fun GoalEditorDialog(
    initial: SavingsGoal?,
    onDismiss: () -> Unit,
    onSave: (
        title: String,
        description: String,
        template: GoalTemplate,
        target: Money,
        initialSaved: Money,
        freq: ContributionFrequency,
        planned: Money,
        priority: GoalPriority,
    ) -> Unit,
) {
    val colors = PocketPilotThemeTokens.colors
    var template by remember { mutableStateOf(initial?.template ?: GoalTemplate.CUSTOM) }
    var title by remember { mutableStateOf(initial?.title ?: "") }
    var description by remember { mutableStateOf(initial?.description ?: "") }
    var currency by remember { mutableStateOf(initial?.targetAmount?.currency ?: CurrencyCode.INR) }
    var targetText by remember {
        mutableStateOf(initial?.let { (it.targetAmount.minorUnits / currency.minorFactor).toString() } ?: "")
    }
    var initialSavedText by remember { mutableStateOf("0") }
    var plannedText by remember {
        mutableStateOf(initial?.let { (it.plannedContribution.minorUnits / currency.minorFactor).toString() } ?: "5000")
    }
    var freq by remember { mutableStateOf(initial?.contributionFrequency ?: ContributionFrequency.MONTHLY) }
    var priority by remember { mutableStateOf(initial?.priority ?: GoalPriority.MEDIUM) }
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
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = if (initial == null) "Create Savings Goal" else "Edit Savings Goal",
                style = MaterialTheme.typography.headlineMedium,
                color = colors.textPrimary,
            )
            Text("Choose a template or customize your target", style = MaterialTheme.typography.bodyMedium, color = colors.textMuted)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                GoalTemplate.entries.forEach { t ->
                    FilterChip(
                        selected = template == t,
                        onClick = {
                            template = t
                            if (initial == null && t != GoalTemplate.CUSTOM) {
                                title = t.defaultTitle
                                description = t.defaultDescription
                                targetText = t.suggestedTargetMajor.toString()
                            }
                        },
                        label = { Text(t.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = colors.emeraldContainer,
                            selectedLabelColor = colors.emeraldAccent,
                        ),
                    )
                }
            }
            PocketTextField(value = title, onValueChange = { title = it }, label = "Goal Title")
            PocketTextField(value = description, onValueChange = { description = it }, label = "Description")
            PocketTextField(value = targetText, onValueChange = { targetText = it }, label = "Target Amount (${currency.code})")
            if (initial == null) {
                PocketTextField(value = initialSavedText, onValueChange = { initialSavedText = it }, label = "Initial Saved (${currency.code})")
            }
            PocketTextField(value = plannedText, onValueChange = { plannedText = it }, label = "Planned ${freq.label} Contribution")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ContributionFrequency.entries.forEach { f ->
                    FilterChip(selected = freq == f, onClick = { freq = f }, label = { Text(f.label) })
                }
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GoalPriority.entries.forEach { p ->
                    FilterChip(selected = priority == p, onClick = { priority = p }, label = { Text(p.label) })
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                TextButton(onClick = onDismiss, modifier = Modifier.weight(1f)) { Text("Cancel", color = colors.textMuted) }
                PocketPrimaryButton(
                    text = "Save Goal",
                    enabled = title.isNotBlank() && targetText.isNotBlank(),
                    onClick = {
                        val target = Money.parse(targetText, currency)
                        val initialSaved = Money.parse(initialSavedText.ifBlank { "0" }, currency)
                        val planned = Money.parse(plannedText.ifBlank { "0" }, currency)
                        onSave(title, description, template, target, initialSaved, freq, planned, priority)
                    },
                    modifier = Modifier.weight(2f),
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
private fun GoalContributionDialog(
    goal: SavingsGoal,
    accounts: List<FinancialAccount>,
    onDismiss: () -> Unit,
    onConfirm: (accountId: String, amount: Money, note: String) -> Unit,
) {
    val colors = PocketPilotThemeTokens.colors
    var accountId by remember { mutableStateOf(accounts.firstOrNull()?.id ?: "") }
    var amountText by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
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
            Text("Add Contribution", style = MaterialTheme.typography.headlineMedium, color = colors.textPrimary)
            Text("Goal: ${goal.title}", style = MaterialTheme.typography.bodyMedium, color = colors.emeraldAccent)
            Text("Source Account (${goal.targetAmount.currency.code})", style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                accounts.forEach { acc ->
                    FilterChip(
                        selected = accountId == acc.id,
                        onClick = { accountId = acc.id },
                        label = { Text(acc.name) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = colors.emeraldContainer,
                            selectedLabelColor = colors.emeraldAccent,
                        ),
                    )
                }
            }
            PocketTextField(value = amountText, onValueChange = { amountText = it }, label = "Contribution Amount")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("500", "1000", "2500", "5000", "10000").forEach { preset ->
                    FilterChip(
                        selected = amountText == preset,
                        onClick = { amountText = preset },
                        label = { Text("${goal.targetAmount.currency.symbol}$preset") },
                    )
                }
            }
            PocketTextField(value = note, onValueChange = { note = it }, label = "Note (optional)")
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                TextButton(onClick = onDismiss, modifier = Modifier.weight(1f)) { Text("Cancel", color = colors.textMuted) }
                PocketPrimaryButton(
                    text = "Confirm",
                    enabled = accountId.isNotEmpty() && amountText.isNotBlank(),
                    onClick = {
                        val money = Money.parse(amountText, goal.targetAmount.currency)
                        onConfirm(accountId, money, note)
                    },
                    modifier = Modifier.weight(2f),
                )
            }
        }
    }
}
