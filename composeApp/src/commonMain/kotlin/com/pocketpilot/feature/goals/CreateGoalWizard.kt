package com.pocketpilot.feature.goals

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import com.pocketpilot.core.money.CurrencyCode
import com.pocketpilot.core.money.Money
import com.pocketpilot.core.ui.components.MetricBadge
import com.pocketpilot.core.ui.components.PocketCard
import com.pocketpilot.core.ui.components.PocketPrimaryButton
import com.pocketpilot.core.ui.components.PocketSecondaryButton
import com.pocketpilot.core.ui.components.PocketTextField
import com.pocketpilot.core.ui.motion.PocketAnimatedProgressBar
import com.pocketpilot.core.ui.navigation.PlatformBackHandler
import com.pocketpilot.core.ui.theme.PocketPilotThemeTokens
import com.pocketpilot.domain.goals.ContributionFrequency
import com.pocketpilot.domain.goals.GoalPriority
import com.pocketpilot.domain.goals.GoalTemplate
import com.pocketpilot.domain.goals.SavingsGoal
import kotlinx.coroutines.launch

/**
 * Full-screen 6-step Create / Edit Savings Goal Wizard:
 * 1. Select Goal -> 2. Personalize -> 3. Financial Target -> 4. Contribution Plan
 * -> 5. Goal Preview -> 6. Confirmation
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CreateGoalWizard(
    initial: SavingsGoal?,
    onClose: () -> Unit,
    onSave: suspend (
        title: String,
        description: String,
        template: GoalTemplate,
        target: Money,
        initialSaved: Money,
        freq: ContributionFrequency,
        planned: Money,
        priority: GoalPriority,
    ) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = PocketPilotThemeTokens.colors
    val scope = rememberCoroutineScope()

    var currentStep by remember { mutableIntStateOf(1) }
    var template by remember { mutableStateOf(initial?.template ?: GoalTemplate.EMERGENCY_FUND) }
    var title by remember { mutableStateOf(initial?.title ?: GoalTemplate.EMERGENCY_FUND.defaultTitle) }
    var description by remember { mutableStateOf(initial?.description ?: GoalTemplate.EMERGENCY_FUND.defaultDescription) }
    var currency by remember { mutableStateOf(initial?.targetAmount?.currency ?: CurrencyCode.INR) }
    var targetText by remember {
        mutableStateOf(
            initial?.let { (it.targetAmount.minorUnits / currency.minorFactor).toString() }
                ?: GoalTemplate.EMERGENCY_FUND.suggestedTargetMajor.toString(),
        )
    }
    var initialSavedText by remember { mutableStateOf("0") }
    var freq by remember { mutableStateOf(initial?.contributionFrequency ?: ContributionFrequency.MONTHLY) }
    var plannedText by remember {
        mutableStateOf(initial?.let { (it.plannedContribution.minorUnits / currency.minorFactor).toString() } ?: "5000")
    }
    var priority by remember { mutableStateOf(initial?.priority ?: GoalPriority.MEDIUM) }
    var isSaving by remember { mutableStateOf(false) }
    var saveError by remember { mutableStateOf<String?>(null) }

    val targetMoney = remember(targetText, currency) {
        runCatching { Money.parse(targetText.ifBlank { "0" }, currency) }.getOrElse { Money.zero(currency) }
    }
    val initialMoney = remember(initialSavedText, currency) {
        runCatching { Money.parse(initialSavedText.ifBlank { "0" }, currency) }.getOrElse { Money.zero(currency) }
    }
    val plannedMoney = remember(plannedText, currency) {
        runCatching { Money.parse(plannedText.ifBlank { "0" }, currency) }.getOrElse { Money.zero(currency) }
    }
    val remainingMinor = (targetMoney.minorUnits - initialMoney.minorUnits).coerceAtLeast(0L)
    val estimatedPeriods = if (plannedMoney.minorUnits > 0L) {
        ((remainingMinor + plannedMoney.minorUnits - 1L) / plannedMoney.minorUnits).toInt()
    } else {
        0
    }

    PlatformBackHandler(enabled = true) {
        when {
            currentStep == 6 -> onClose()
            currentStep > 1 -> currentStep--
            else -> onClose()
        }
    }

    Surface(
        modifier = modifier.fillMaxSize(),
        color = colors.midnightBackground,
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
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
                                if (currentStep in 2..5) currentStep-- else onClose()
                            }) {
                                Icon(
                                    imageVector = if (currentStep in 2..5) Icons.AutoMirrored.Outlined.ArrowBack else Icons.Outlined.Close,
                                    contentDescription = "Back",
                                    tint = colors.textPrimary,
                                )
                            }
                            Column {
                                Text(
                                    text = if (initial == null) "New Savings Goal" else "Edit Savings Goal",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = colors.textPrimary,
                                )
                                Text(
                                    text = "Step $currentStep of 6 • ${goalStepTitle(currentStep)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.textMuted,
                                )
                            }
                        }
                        if (currentStep < 6) {
                            MetricBadge(
                                text = "${(currentStep * 100) / 6}%",
                                containerColor = colors.emeraldContainer,
                                contentColor = colors.emeraldAccent,
                            )
                        }
                    }
                    PocketAnimatedProgressBar(
                        progress = currentStep / 6f,
                        color = colors.emeraldAccent,
                        trackColor = colors.elevatedSurface,
                        height = 6.dp,
                    )
                }
            }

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
                                Text("Select a Goal", style = MaterialTheme.typography.headlineMedium, color = colors.textPrimary)
                                Text("Pick a template to pre-fill sensible defaults or create a custom goal.", style = MaterialTheme.typography.bodyMedium, color = colors.textMuted)
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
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
                            }

                            2 -> {
                                Text("Personalize Goal", style = MaterialTheme.typography.headlineMedium, color = colors.textPrimary)
                                Text("Give your goal a memorable name, priority, and motivation.", style = MaterialTheme.typography.bodyMedium, color = colors.textMuted)
                                PocketCard(modifier = Modifier.fillMaxWidth()) {
                                    PocketTextField(value = title, onValueChange = { title = it }, label = "Goal Name")
                                    Spacer(modifier = Modifier.height(10.dp))
                                    PocketTextField(value = description, onValueChange = { description = it }, label = "Why this matters (optional)")
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Text("Priority", style = MaterialTheme.typography.labelMedium, color = colors.textMuted)
                                    Spacer(modifier = Modifier.height(6.dp))
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        GoalPriority.entries.forEach { p ->
                                            FilterChip(
                                                selected = priority == p,
                                                onClick = { priority = p },
                                                label = { Text(p.label) },
                                                colors = FilterChipDefaults.filterChipColors(
                                                    selectedContainerColor = colors.emeraldContainer,
                                                    selectedLabelColor = colors.emeraldAccent,
                                                ),
                                            )
                                        }
                                    }
                                }
                            }

                            3 -> {
                                Text("Financial Target", style = MaterialTheme.typography.headlineMedium, color = colors.textPrimary)
                                Text("Set your target amount and any savings already set aside.", style = MaterialTheme.typography.bodyMedium, color = colors.textMuted)
                                PocketCard(modifier = Modifier.fillMaxWidth()) {
                                    PocketTextField(
                                        value = targetText,
                                        onValueChange = { targetText = it.filter { c -> c.isDigit() || c == '.' } },
                                        label = "Target Amount (${currency.code})",
                                    )
                                    if (initial == null) {
                                        Spacer(modifier = Modifier.height(10.dp))
                                        PocketTextField(
                                            value = initialSavedText,
                                            onValueChange = { initialSavedText = it.filter { c -> c.isDigit() || c == '.' } },
                                            label = "Already Saved (${currency.code})",
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Text(
                                        text = "Remaining to save: ${Money(remainingMinor, currency).format()}",
                                        style = PocketPilotThemeTokens.numeric.title,
                                        color = colors.emeraldAccent,
                                    )
                                }
                            }

                            4 -> {
                                Text("Contribution Plan", style = MaterialTheme.typography.headlineMedium, color = colors.textPrimary)
                                Text("Decide how much you want to contribute each cycle.", style = MaterialTheme.typography.bodyMedium, color = colors.textMuted)
                                PocketCard(modifier = Modifier.fillMaxWidth()) {
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        ContributionFrequency.entries.forEach { f ->
                                            FilterChip(
                                                selected = freq == f,
                                                onClick = { freq = f },
                                                label = { Text(f.label) },
                                                colors = FilterChipDefaults.filterChipColors(
                                                    selectedContainerColor = colors.emeraldContainer,
                                                    selectedLabelColor = colors.emeraldAccent,
                                                ),
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(10.dp))
                                    PocketTextField(
                                        value = plannedText,
                                        onValueChange = { plannedText = it.filter { c -> c.isDigit() || c == '.' } },
                                        label = "Planned ${freq.label} Contribution (${currency.code})",
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        listOf("1000", "2500", "5000", "10000").forEach { preset ->
                                            FilterChip(
                                                selected = plannedText == preset,
                                                onClick = { plannedText = preset },
                                                label = { Text("${currency.symbol}$preset") },
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Text(
                                        text = if (estimatedPeriods > 0) {
                                            "Estimated completion: ~$estimatedPeriods ${if (freq == ContributionFrequency.MONTHLY) "month(s)" else "week(s)"}"
                                        } else {
                                            "Enter a planned contribution above to estimate completion."
                                        },
                                        style = MaterialTheme.typography.labelMedium,
                                        color = colors.infoBlue,
                                    )
                                }
                            }

                            5 -> {
                                Text("Goal Preview", style = MaterialTheme.typography.headlineMedium, color = colors.textPrimary)
                                Text("Review your goal card before saving to your ledger.", style = MaterialTheme.typography.bodyMedium, color = colors.textMuted)
                                PocketCard(modifier = Modifier.fillMaxWidth()) {
                                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Text(title.ifBlank { "Savings Goal" }, style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
                                            MetricBadge(text = "${priority.label} Priority", containerColor = colors.infoBlue, contentColor = colors.infoBlue)
                                        }
                                        if (description.isNotBlank()) {
                                            Text(description, style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
                                        }
                                        val startFrac = if (targetMoney.minorUnits > 0L) (initialMoney.minorUnits.toFloat() / targetMoney.minorUnits.toFloat()).coerceIn(0f, 1f) else 0f
                                        PocketAnimatedProgressBar(progress = startFrac, color = colors.emeraldAccent, height = 8.dp)
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Text("Target: ${targetMoney.format()}", style = PocketPilotThemeTokens.numeric.body, color = colors.textPrimary)
                                            Text("Starting: ${initialMoney.format()}", style = PocketPilotThemeTokens.numeric.label, color = colors.textMuted)
                                        }
                                        Text(
                                            text = "Plan: ${plannedMoney.format()} / ${freq.label}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = colors.emeraldAccent,
                                        )
                                    }
                                }
                                if (saveError != null) {
                                    PocketCard(borderColor = colors.expenseCoral) {
                                        Text(saveError!!, color = colors.expenseCoral, style = MaterialTheme.typography.bodyMedium)
                                    }
                                }
                            }

                            6 -> {
                                Column(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 32.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(14.dp),
                                ) {
                                    Surface(shape = CircleShape, color = colors.emeraldAccent, modifier = Modifier.size(72.dp)) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(Icons.Outlined.Check, contentDescription = "Goal Created", tint = Color.White, modifier = Modifier.size(36.dp))
                                        }
                                    }
                                    Text("Savings Goal Ready!", style = MaterialTheme.typography.headlineMedium, color = colors.textPrimary)
                                    Text(
                                        text = "$title • Target ${targetMoney.format()}",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = colors.emeraldAccent,
                                    )
                                    Text(
                                        text = "Add real account-linked contributions anytime to track milestones.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = colors.textMuted,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Surface(color = colors.deepSurface, border = BorderStroke(1.dp, colors.cardBorder)) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (currentStep == 6) {
                        PocketPrimaryButton(text = "Done", onClick = onClose, modifier = Modifier.fillMaxWidth())
                    } else {
                        if (currentStep > 1) {
                            PocketSecondaryButton(text = "Back", onClick = { currentStep-- }, modifier = Modifier.weight(1f))
                        }
                        val canProceed = when (currentStep) {
                            2 -> title.isNotBlank()
                            3 -> targetMoney.minorUnits > 0L
                            else -> true
                        }
                        PocketPrimaryButton(
                            text = if (currentStep == 5) (if (isSaving) "Saving…" else "Create Goal") else "Continue",
                            enabled = canProceed && !isSaving,
                            onClick = {
                                if (currentStep < 5) {
                                    currentStep++
                                } else {
                                    isSaving = true
                                    saveError = null
                                    scope.launch {
                                        try {
                                            onSave(title, description, template, targetMoney, initialMoney, freq, plannedMoney, priority)
                                            isSaving = false
                                            currentStep = 6
                                        } catch (e: Throwable) {
                                            isSaving = false
                                            saveError = e.message ?: "Failed to create goal"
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

private fun goalStepTitle(step: Int): String = when (step) {
    1 -> "Select Goal"
    2 -> "Personalize"
    3 -> "Target"
    4 -> "Contribution Plan"
    5 -> "Preview"
    else -> "Confirmed"
}
