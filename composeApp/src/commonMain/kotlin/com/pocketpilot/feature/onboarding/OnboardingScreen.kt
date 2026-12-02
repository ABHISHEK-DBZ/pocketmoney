package com.pocketpilot.feature.onboarding

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.pocketpilot.core.money.CurrencyCode
import com.pocketpilot.core.money.Money
import com.pocketpilot.core.ui.components.AmountInput
import com.pocketpilot.core.ui.components.FilterBar
import com.pocketpilot.core.ui.components.FormInput
import com.pocketpilot.core.ui.components.MetricBadge
import com.pocketpilot.core.ui.components.PocketPilotCard
import com.pocketpilot.core.ui.components.PrimaryButton
import com.pocketpilot.core.ui.components.SecondaryButton
import com.pocketpilot.core.ui.theme.PocketPilotThemeTokens
import com.pocketpilot.domain.model.AccountType
import kotlinx.coroutines.launch

@Composable
fun OnboardingScreen(
    initialCurrency: CurrencyCode,
    onCreateFirstAccount: suspend (name: String, type: AccountType, openingBalance: Money) -> Unit,
    onCreateOptionalGoal: suspend (title: String, target: Money) -> Unit,
    onCompleteOnboarding: suspend (
        profileName: String,
        preferredCurrency: CurrencyCode,
        notificationsEnabled: Boolean,
        leadDays: Int,
        startWithDemoData: Boolean,
    ) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = PocketPilotThemeTokens.colors
    val scope = rememberCoroutineScope()
    var step by remember { mutableIntStateOf(0) }
    var profileName by remember { mutableStateOf("") }
    var selectedCurrency by remember { mutableStateOf(initialCurrency) }
    var accountName by remember { mutableStateOf("") }
    var accountType by remember { mutableStateOf(AccountType.SAVINGS) }
    var openingBalanceText by remember { mutableStateOf("") }
    var goalTitle by remember { mutableStateOf("") }
    var goalTargetText by remember { mutableStateOf("") }
    var notificationsEnabled by remember { mutableStateOf(false) }
    var leadDays by remember { mutableIntStateOf(3) }
    var accountCreated by remember { mutableStateOf(false) }
    var goalCreated by remember { mutableStateOf(false) }
    var isBusy by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val totalSteps = 8
    val stepTitles = listOf(
        "Welcome to PocketPilot AI",
        "Offline-First Privacy",
        "Your Profile & Currency",
        "First Financial Account",
        "Opening Balance",
        "Optional Savings Goal",
        "Reminder Preferences",
        "Ready to Manage Your Finances",
    )

    Box(
        modifier = modifier.fillMaxSize().background(colors.midnightBackground).padding(16.dp),
        contentAlignment = Alignment.Center,
    ) {
        PocketPilotCard(
            modifier = Modifier.widthIn(max = 560.dp).fillMaxWidth(),
            radius = PocketPilotThemeTokens.radii.featureCard,
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    MetricBadge(
                        text = "Step ${step + 1} of $totalSteps",
                        containerColor = colors.emeraldAccent,
                        contentColor = colors.emeraldAccent,
                    )
                    TextButton(
                        onClick = {
                            if (!isBusy) {
                                isBusy = true
                                scope.launch {
                                    onCompleteOnboarding(profileName, selectedCurrency, notificationsEnabled, leadDays, false)
                                }
                            }
                        },
                    ) {
                        Text("Skip setup", color = colors.textMuted)
                    }
                }

                LinearProgressIndicator(
                    progress = { (step + 1).toFloat() / totalSteps.toFloat() },
                    modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
                    color = colors.emeraldAccent,
                    trackColor = colors.secondarySurface,
                )

                val screenTransitionMs = PocketPilotThemeTokens.motion.screenTransitionMs
                AnimatedContent(
                    targetState = step,
                    transitionSpec = {
                        fadeIn(tween(screenTransitionMs)) togetherWith fadeOut(tween(screenTransitionMs))
                    },
                ) { activeStep ->
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(stepTitles[activeStep], style = MaterialTheme.typography.headlineMedium, color = colors.textPrimary)

                        when (activeStep) {
                            0 -> {
                                Text(
                                    "Quiet confidence for your personal finances. Track accounts, budgets, bills, savings goals, and cash flow with exact integer accounting.",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = colors.textSecondary,
                                )
                                PocketPilotCard(containerColor = colors.elevatedSurface) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Outlined.Shield, contentDescription = null, tint = colors.emeraldAccent)
                                        Text(
                                            "No cloud account required. Start with an empty ledger or import your own bank CSV anytime.",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = colors.textSecondary,
                                        )
                                    }
                                }
                            }

                            1 -> {
                                PocketPilotCard(containerColor = colors.elevatedSurface) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.Top) {
                                        Icon(Icons.Outlined.Lock, contentDescription = null, tint = colors.emeraldAccent)
                                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Text("Local-first by design", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                                            Text(
                                                "Your ledger stays on this device in SQLDelight. Layer 1 AI runs offline with read-only tools. Optional cloud sync and cloud AI remain off unless you explicitly enable them.",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = colors.textSecondary,
                                            )
                                        }
                                    }
                                }
                            }

                            2 -> {
                                FormInput(
                                    value = profileName,
                                    onValueChange = { profileName = it },
                                    label = "Your name (optional)",
                                    placeholder = "Used only for your local greeting",
                                )
                                Text("Preferred display currency", style = MaterialTheme.typography.labelMedium, color = colors.textMuted)
                                FilterBar(
                                    items = CurrencyCode.entries.map { "${it.code} (${it.symbol})" to (it == selectedCurrency) },
                                    onSelect = { idx -> selectedCurrency = CurrencyCode.entries[idx] },
                                )
                            }

                            3 -> {
                                Text(
                                    "Create your first real account (or skip and add accounts later).",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.textSecondary,
                                )
                                FormInput(
                                    value = accountName,
                                    onValueChange = { accountName = it; errorMessage = null },
                                    label = "Account name",
                                    placeholder = "e.g., Everyday Checking",
                                )
                                Text("Account type", style = MaterialTheme.typography.labelMedium, color = colors.textMuted)
                                FilterBar(
                                    items = AccountType.entries.map { it.label to (it == accountType) },
                                    onSelect = { idx -> accountType = AccountType.entries[idx] },
                                )
                            }

                            4 -> {
                                Text(
                                    if (accountName.isBlank()) {
                                        "No account name entered yet — you can skip or go back to name your account."
                                    } else {
                                        "Enter the current balance for \"${accountName.trim()}\"."
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.textSecondary,
                                )
                                AmountInput(
                                    value = openingBalanceText,
                                    onValueChange = { openingBalanceText = it; errorMessage = null },
                                    currencySymbol = selectedCurrency.symbol,
                                    label = "Opening balance (${selectedCurrency.code})",
                                )
                            }

                            5 -> {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Outlined.Savings, contentDescription = null, tint = colors.emeraldAccent)
                                    Text(
                                        "Optionally set your first savings target.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = colors.textSecondary,
                                    )
                                }
                                FormInput(
                                    value = goalTitle,
                                    onValueChange = { goalTitle = it; errorMessage = null },
                                    label = "Goal name (optional)",
                                    placeholder = "e.g., Emergency Cushion",
                                )
                                AmountInput(
                                    value = goalTargetText,
                                    onValueChange = { goalTargetText = it; errorMessage = null },
                                    currencySymbol = selectedCurrency.symbol,
                                    label = "Target amount (${selectedCurrency.code})",
                                )
                            }

                            6 -> {
                                PocketPilotCard(containerColor = colors.elevatedSurface) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.weight(1f),
                                        ) {
                                            Icon(Icons.Outlined.Notifications, contentDescription = null, tint = colors.emeraldAccent)
                                            Column {
                                                Text("In-App Bill & Budget Alerts", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                                                Text(
                                                    "Track upcoming bills, overdue alerts, and budget thresholds in Notification Centre.",
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = colors.textSecondary,
                                                )
                                            }
                                        }
                                        Switch(checked = notificationsEnabled, onCheckedChange = { notificationsEnabled = it })
                                    }
                                }
                                Text("Reminder lead time", style = MaterialTheme.typography.labelMedium, color = colors.textMuted)
                                FilterBar(
                                    items = listOf(1, 3, 5, 7).map { "$it days" to (it == leadDays) },
                                    onSelect = { idx -> leadDays = listOf(1, 3, 5, 7)[idx] },
                                )
                            }

                            7 -> {
                                PocketPilotCard(containerColor = colors.elevatedSurface) {
                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text("Setup Summary", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                                        Text(
                                            "Profile: ${profileName.ifBlank { "Neutral (not set)" }} • Currency: ${selectedCurrency.code}",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = colors.textSecondary,
                                        )
                                        Text(
                                            if (accountCreated) "First account saved." else "Starting with an empty ledger — ready for your accounts or CSV import.",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = colors.textSecondary,
                                        )
                                        if (goalCreated) {
                                            Text("Initial savings goal saved.", style = MaterialTheme.typography.bodyMedium, color = colors.incomeGreen)
                                        }
                                    }
                                }
                                Text(
                                    "You can also explore with clearly labeled DEMO DATA (isolated from cloud sync) if you want to preview charts right away.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.textMuted,
                                )
                            }
                        }
                    }
                }

                if (errorMessage != null) {
                    Text(errorMessage!!, style = MaterialTheme.typography.bodyMedium, color = colors.expenseCoral)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (step > 0) {
                        SecondaryButton(
                            text = "Back",
                            onClick = { errorMessage = null; step-- },
                            enabled = !isBusy,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    if (step < totalSteps - 1) {
                        PrimaryButton(
                            text = if (step == 3 && accountName.isBlank()) "Skip Account" else if (step == 5 && goalTitle.isBlank()) "Skip Goal" else "Continue",
                            isLoading = isBusy,
                            modifier = Modifier.weight(1f),
                            onClick = {
                                errorMessage = null
                                when (step) {
                                    4 -> {
                                        if (accountName.isNotBlank() && !accountCreated) {
                                            val parsed = Money.parse(openingBalanceText.ifBlank { "0" }, selectedCurrency)
                                            if (parsed == null) {
                                                errorMessage = "Enter a valid numeric balance."
                                            } else {
                                                isBusy = true
                                                scope.launch {
                                                    runCatching { onCreateFirstAccount(accountName.trim(), accountType, parsed) }
                                                        .onSuccess { accountCreated = true; step++ }
                                                        .onFailure { errorMessage = it.message ?: "Failed to create account" }
                                                    isBusy = false
                                                }
                                            }
                                        } else {
                                            step++
                                        }
                                    }
                                    5 -> {
                                        if (goalTitle.isNotBlank() && !goalCreated) {
                                            val target = Money.parse(goalTargetText, selectedCurrency)
                                            if (target == null || !target.isPositive) {
                                                errorMessage = "Enter a positive goal target or clear the goal name to skip."
                                            } else {
                                                isBusy = true
                                                scope.launch {
                                                    runCatching { onCreateOptionalGoal(goalTitle.trim(), target) }
                                                        .onSuccess { goalCreated = true; step++ }
                                                        .onFailure { errorMessage = it.message ?: "Failed to create goal" }
                                                    isBusy = false
                                                }
                                            }
                                        } else {
                                            step++
                                        }
                                    }
                                    else -> step++
                                }
                            },
                        )
                    } else {
                        SecondaryButton(
                            text = "Explore Demo Data",
                            enabled = !isBusy,
                            modifier = Modifier.weight(1f),
                            onClick = {
                                isBusy = true
                                scope.launch {
                                    onCompleteOnboarding(profileName, selectedCurrency, notificationsEnabled, leadDays, true)
                                    isBusy = false
                                }
                            },
                        )
                        PrimaryButton(
                            text = "Open Dashboard",
                            isLoading = isBusy,
                            modifier = Modifier.weight(1f),
                            onClick = {
                                isBusy = true
                                scope.launch {
                                    onCompleteOnboarding(profileName, selectedCurrency, notificationsEnabled, leadDays, false)
                                    isBusy = false
                                }
                            },
                        )
                    }
                }
            }
        }
    }
}
