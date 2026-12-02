package com.pocketpilot.feature.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.unit.dp
import com.pocketpilot.core.money.CurrencyCode
import com.pocketpilot.core.ui.components.ConfirmationDialog
import com.pocketpilot.core.ui.components.DestructiveButton
import com.pocketpilot.core.ui.components.FilterBar
import com.pocketpilot.core.ui.components.FormInput
import com.pocketpilot.core.ui.components.MetricBadge
import com.pocketpilot.core.ui.components.PocketPilotCard
import com.pocketpilot.core.ui.components.PrimaryButton
import com.pocketpilot.core.ui.components.SecondaryButton
import com.pocketpilot.core.ui.theme.PocketPilotThemeTokens
import com.pocketpilot.data.repository.UserProfileSettingsState
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(
    settings: UserProfileSettingsState,
    darkTheme: Boolean,
    onToggleTheme: (Boolean) -> Unit,
    onSaveSettings: suspend (UserProfileSettingsState) -> Unit,
    onEnableDemoWorkspace: suspend () -> Unit,
    onResetDemoWorkspace: suspend () -> Unit,
    onOpenSecurity: () -> Unit,
    onOpenNotifications: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = PocketPilotThemeTokens.colors
    val scope = rememberCoroutineScope()

    var profileName by remember(settings.profileName) { mutableStateOf(settings.profileName) }
    var currency by remember(settings.preferredCurrency) { mutableStateOf(settings.preferredCurrency) }
    var notificationsEnabled by remember(settings.notificationsEnabled) { mutableStateOf(settings.notificationsEnabled) }
    var leadDays by remember(settings.notificationLeadDays) { mutableIntStateOf(settings.notificationLeadDays) }
    var reducedMotion by remember(settings.reducedMotion) { mutableStateOf(settings.reducedMotion) }
    var reserveMonths by remember(settings.emergencyReserveMonths) { mutableIntStateOf(settings.emergencyReserveMonths) }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var confirmDemoEnable by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier.fillMaxSize().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Spacer(modifier = Modifier.height(4.dp))
            Text("Settings & Preferences", style = MaterialTheme.typography.headlineMedium, color = colors.textPrimary)
            Text("Manage profile, currency, accessibility, notifications, and demo mode", style = MaterialTheme.typography.bodyMedium, color = colors.textMuted)
        }

        if (statusMessage != null) {
            item {
                PocketPilotCard(containerColor = colors.elevatedSurface, borderColor = colors.emeraldAccent.copy(alpha = 0.45f)) {
                    Text(statusMessage!!, style = MaterialTheme.typography.bodyMedium, color = colors.emeraldAccent)
                }
            }
        }

        item {
            PocketPilotCard {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Profile & Display Currency", style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
                    FormInput(
                        value = profileName,
                        onValueChange = { profileName = it },
                        label = "Display name (optional)",
                        placeholder = "Leave blank for neutral greeting",
                    )
                    Text("Preferred currency", style = MaterialTheme.typography.labelMedium, color = colors.textMuted)
                    FilterBar(
                        items = CurrencyCode.entries.map { "${it.code} (${it.symbol})" to (it == currency) },
                        onSelect = { idx -> currency = CurrencyCode.entries[idx] },
                    )
                    Text("Emergency reserve target (months of expenses)", style = MaterialTheme.typography.labelMedium, color = colors.textMuted)
                    FilterBar(
                        items = listOf(3, 6, 9, 12).map { "$it months" to (it == reserveMonths) },
                        onSelect = { idx -> reserveMonths = listOf(3, 6, 9, 12)[idx] },
                    )
                    PrimaryButton(
                        text = "Save Preferences",
                        onClick = {
                            scope.launch {
                                onSaveSettings(
                                    settings.copy(
                                        profileName = profileName.trim(),
                                        preferredCurrency = currency,
                                        notificationsEnabled = notificationsEnabled,
                                        notificationLeadDays = leadDays,
                                        reducedMotion = reducedMotion,
                                        emergencyReserveMonths = reserveMonths,
                                    ),
                                )
                                statusMessage = "Preferences saved locally."
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }

        item {
            PocketPilotCard {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Appearance & Accessibility", style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Dark Theme", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                            Text("Quiet Confidence dark palette", style = MaterialTheme.typography.bodyMedium, color = colors.textMuted)
                        }
                        Switch(checked = darkTheme, onCheckedChange = onToggleTheme)
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Reduced Motion", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                            Text("Minimize screen and chart transitions", style = MaterialTheme.typography.bodyMedium, color = colors.textMuted)
                        }
                        Switch(
                            checked = reducedMotion,
                            onCheckedChange = { enabled ->
                                reducedMotion = enabled
                                scope.launch {
                                    onSaveSettings(settings.copy(reducedMotion = enabled))
                                    statusMessage = if (enabled) "Reduced motion enabled." else "Standard motion enabled."
                                }
                            },
                        )
                    }
                }
            }
        }

        item {
            PocketPilotCard {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Notifications & Reminders", style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
                        SecondaryButton(text = "Open Alerts", onClick = onOpenNotifications)
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Enable Reminder Alerts", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                            Text("Tracks bills, renewals, budget 80%/100%, and milestones", style = MaterialTheme.typography.bodyMedium, color = colors.textMuted)
                        }
                        Switch(
                            checked = notificationsEnabled,
                            onCheckedChange = { enabled ->
                                notificationsEnabled = enabled
                                scope.launch {
                                    onSaveSettings(settings.copy(notificationsEnabled = enabled, notificationLeadDays = leadDays))
                                }
                            },
                        )
                    }
                    Text("Reminder lead days", style = MaterialTheme.typography.labelMedium, color = colors.textMuted)
                    FilterBar(
                        items = listOf(1, 3, 5, 7).map { "$it days" to (it == leadDays) },
                        onSelect = { idx ->
                            leadDays = listOf(1, 3, 5, 7)[idx]
                            scope.launch { onSaveSettings(settings.copy(notificationLeadDays = leadDays)) }
                        },
                    )
                }
            }
        }

        item {
            PocketPilotCard(borderColor = if (settings.demoModeEnabled) colors.warningAmber.copy(alpha = 0.5f) else colors.cardBorder) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Demo Workspace (DEMO DATA)", style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
                        MetricBadge(
                            text = if (settings.demoModeEnabled) "ACTIVE" else "OFF",
                            containerColor = if (settings.demoModeEnabled) colors.warningAmber else colors.textMuted,
                            contentColor = if (settings.demoModeEnabled) colors.warningAmber else colors.textMuted,
                        )
                    }
                    Text(
                        "Demo data is clearly labeled [Demo], isolated from real user accounts, and blocked from cloud sync.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary,
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        SecondaryButton(
                            text = "Load Demo Workspace",
                            onClick = { confirmDemoEnable = true },
                            modifier = Modifier.weight(1f),
                        )
                        DestructiveButton(
                            text = "Reset Demo Data",
                            enabled = settings.demoModeEnabled,
                            onClick = {
                                scope.launch {
                                    onResetDemoWorkspace()
                                    statusMessage = "Demo workspace cleared. Real user records remain untouched."
                                }
                            },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }

        item {
            PocketPilotCard {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Security, Backup & Cloud Sync", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                        Text("PIN lock, encrypted backups, AI consent, and sync controls", style = MaterialTheme.typography.bodyMedium, color = colors.textMuted)
                    }
                    SecondaryButton(text = "Open", onClick = onOpenSecurity)
                }
            }
        }

        item { Spacer(modifier = Modifier.height(24.dp)) }
    }

    if (confirmDemoEnable) {
        ConfirmationDialog(
            title = "Load Demo Workspace?",
            message = "This adds clearly labeled [Demo] sample accounts, transactions, budgets, goals, and bills. Your real accounts are preserved and demo mode blocks cloud sync.",
            confirmLabel = "Load Demo Data",
            onConfirm = {
                confirmDemoEnable = false
                scope.launch {
                    onEnableDemoWorkspace()
                    statusMessage = "Demo workspace loaded (DEMO DATA)."
                }
            },
            onDismiss = { confirmDemoEnable = false },
        )
    }
}
