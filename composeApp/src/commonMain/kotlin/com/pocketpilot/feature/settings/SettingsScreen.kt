package com.pocketpilot.feature.settings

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
import com.pocketpilot.core.ui.components.AmbientMode
import com.pocketpilot.core.ui.components.AmbientModeSelectorPanel
import com.pocketpilot.core.ui.components.ConfirmationDialog
import com.pocketpilot.core.ui.components.DestructiveButton
import com.pocketpilot.core.ui.components.FilterBar
import com.pocketpilot.core.ui.components.FormInput
import com.pocketpilot.core.ui.components.MetricBadge
import com.pocketpilot.core.ui.components.OfflineStatusBanner
import com.pocketpilot.core.ui.components.PocketPageHeader
import com.pocketpilot.core.ui.components.PocketPilotCard
import com.pocketpilot.core.ui.components.PocketResponsivePage
import com.pocketpilot.core.ui.components.PocketToggle
import com.pocketpilot.core.ui.components.PrimaryButton
import com.pocketpilot.core.ui.components.SecondaryButton
import com.pocketpilot.core.ui.components.ThemeModeSelectorRow
import com.pocketpilot.core.ui.motion.PocketPhysicsReveal
import com.pocketpilot.core.ui.theme.AppThemeMode
import com.pocketpilot.core.ui.theme.PocketPilotThemeTokens
import com.pocketpilot.data.repository.UserProfileSettingsState
import com.pocketpilot.domain.legal.LegalDocument
import com.pocketpilot.domain.legal.LegalDocumentRegistry
import com.pocketpilot.domain.legal.OperatorConfig
import com.pocketpilot.domain.legal.ReleaseReadinessChecker
import com.pocketpilot.domain.update.PlatformUpdateProvider
import com.pocketpilot.domain.update.UpdateCheckResult
import com.pocketpilot.domain.update.UpdateManager
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    settings: UserProfileSettingsState,
    darkTheme: Boolean,
    onToggleTheme: (Boolean) -> Unit,
    themeMode: AppThemeMode = if (darkTheme) AppThemeMode.DARK else AppThemeMode.LIGHT,
    onThemeModeChange: (AppThemeMode) -> Unit = { mode -> onToggleTheme(mode == AppThemeMode.DARK) },
    onSaveSettings: suspend (UserProfileSettingsState) -> Unit,
    onEnableDemoWorkspace: suspend () -> Unit,
    onResetDemoWorkspace: suspend () -> Unit,
    onExportTransactionsCsv: suspend () -> String,
    onDeleteLocalData: suspend () -> Unit,
    onOpenSecurity: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenBankConnections: () -> Unit,
    onOpenAiAssistant: () -> Unit,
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
    var ambientMode by remember(settings.ambientMode) {
        mutableStateOf(AmbientMode.entries.firstOrNull { it.name == settings.ambientMode } ?: AmbientMode.OFF)
    }
    var firstDayOfWeek by remember(settings.firstDayOfWeek) { mutableStateOf(settings.firstDayOfWeek) }
    var dateFormat by remember(settings.dateFormat) { mutableStateOf(settings.dateFormat) }

    var statusMessage by remember { mutableStateOf<String?>(null) }
    var confirmDemoEnable by remember { mutableStateOf(false) }
    var confirmLocalWipe by remember { mutableStateOf(false) }
    var confirmCsvExport by remember { mutableStateOf(false) }
    var exportedCsvPreview by remember { mutableStateOf<String?>(null) }
    var selectedLegalDoc by remember { mutableStateOf<LegalDocument?>(null) }
    var showDataInventory by remember { mutableStateOf(false) }
    var updateCheckState by remember {
        mutableStateOf<UpdateCheckResult>(UpdateManager.evaluateUpdate(metadata = null))
    }

    val operatorConfig = remember { OperatorConfig() }
    val releaseReadiness = remember(operatorConfig) { ReleaseReadinessChecker.evaluate(operatorConfig) }
    val legalDocs = remember(operatorConfig) { LegalDocumentRegistry.allDocuments(operatorConfig) }

    PocketResponsivePage(
        modifier = modifier,
        verticalSpacing = 14.dp,
    ) {
        item {
            PocketPageHeader(
                title = "Settings",
                subtitle = "Preferences & appearance",
            )
        }

        if (statusMessage != null) {
            item {
                PocketPilotCard(containerColor = colors.elevatedSurface, borderColor = colors.emeraldAccent.copy(alpha = 0.45f)) {
                    Text(statusMessage!!, style = MaterialTheme.typography.bodyMedium, color = colors.emeraldAccent)
                }
            }
        }

        // 1. My Profile & 2. Preferences
        item {
            PocketPilotCard {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Profile & Preferences", style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
                        MetricBadge(text = "On-Device", containerColor = colors.emeraldAccent, contentColor = colors.emeraldAccent)
                    }
                    FormInput(
                        value = profileName,
                        onValueChange = { profileName = it },
                        label = "Display Name",
                        placeholder = "Your name",
                    )

                    HorizontalDivider(color = colors.cardBorder)
                    Text("Preferred currency", style = MaterialTheme.typography.labelMedium, color = colors.textMuted)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        CurrencyCode.entries.forEach { code ->
                            FilterChip(
                                selected = code == currency,
                                onClick = { currency = code },
                                label = { Text("${code.code} (${code.symbol})") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = colors.emeraldContainer,
                                    selectedLabelColor = colors.emeraldAccent,
                                ),
                            )
                        }
                    }
                    Text("First day of week", style = MaterialTheme.typography.labelMedium, color = colors.textMuted)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("MONDAY", "SUNDAY").forEach { day ->
                            FilterChip(
                                selected = day == firstDayOfWeek,
                                onClick = { firstDayOfWeek = day },
                                label = { Text(day) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = colors.emeraldContainer,
                                    selectedLabelColor = colors.emeraldAccent,
                                ),
                            )
                        }
                    }
                    Text("Date display format", style = MaterialTheme.typography.labelMedium, color = colors.textMuted)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("YYYY-MM-DD", "DD/MM/YYYY", "MM/DD/YYYY").forEach { fmt ->
                            FilterChip(
                                selected = fmt == dateFormat,
                                onClick = { dateFormat = fmt },
                                label = { Text(fmt) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = colors.emeraldContainer,
                                    selectedLabelColor = colors.emeraldAccent,
                                ),
                            )
                        }
                    }
                    Text("Emergency reserve target (months of expenses)", style = MaterialTheme.typography.labelMedium, color = colors.textMuted)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(3, 6, 9, 12).forEach { months ->
                            FilterChip(
                                selected = months == reserveMonths,
                                onClick = { reserveMonths = months },
                                label = { Text("$months months") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = colors.emeraldContainer,
                                    selectedLabelColor = colors.emeraldAccent,
                                ),
                            )
                        }
                    }
                    PrimaryButton(
                        text = "Save Profile & Preferences",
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
                                        ambientMode = ambientMode.name,
                                        firstDayOfWeek = firstDayOfWeek,
                                        dateFormat = dateFormat,
                                    ),
                                )
                                statusMessage = "Profile and preferences saved locally."
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }

        // 3. Appearance, Experience & Accessibility
        item {
            PocketPhysicsReveal(index = 2) {
                PocketPilotCard {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Text("Appearance & Experience", style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Theme", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                            ThemeModeSelectorRow(
                                selected = themeMode,
                                onSelect = { selected ->
                                    onThemeModeChange(selected)
                                    statusMessage = "Theme set to ${selected.label}."
                                },
                            )
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Background Ambience", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                            AmbientModeSelectorPanel(
                                selected = ambientMode,
                                onSelect = { selected ->
                                    ambientMode = selected
                                    scope.launch {
                                        onSaveSettings(settings.copy(ambientMode = selected.name))
                                        statusMessage = "Background ambience set to ${selected.label}."
                                    }
                                },
                            )
                        }
                        HorizontalDivider(color = colors.cardBorder)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Reduce Motion (Accessibility)", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                                Text("Disables transitions and pauses ambient backgrounds", style = MaterialTheme.typography.bodyMedium, color = colors.textMuted)
                            }
                            PocketToggle(
                                checked = reducedMotion,
                                onCheckedChange = { enabled ->
                                    reducedMotion = enabled
                                    scope.launch {
                                        onSaveSettings(settings.copy(reducedMotion = enabled))
                                        statusMessage = if (enabled) "Reduced motion enabled." else "Standard motion enabled."
                                    }
                                },
                                contentDescriptionText = "Reduce motion",
                            )
                        }
                    }
                }
            }
        }

        // 4. Notifications
        item {
            PocketPilotCard {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Notifications", style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
                        SecondaryButton(text = "Open Alerts", onClick = onOpenNotifications)
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Bill & Budget Alerts", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                            Text("Tracks upcoming bills, renewals, 80%/100% budgets & milestones", style = MaterialTheme.typography.bodyMedium, color = colors.textMuted)
                        }
                        PocketToggle(
                            checked = notificationsEnabled,
                            onCheckedChange = { enabled ->
                                notificationsEnabled = enabled
                                scope.launch { onSaveSettings(settings.copy(notificationsEnabled = enabled, notificationLeadDays = leadDays)) }
                            },
                            contentDescriptionText = "Enable bill and budget alerts",
                        )
                    }
                    FilterBar(
                        items = listOf(1, 3, 5, 7).map { "$it days lead" to (it == leadDays) },
                        onSelect = { idx ->
                            leadDays = listOf(1, 3, 5, 7)[idx]
                            scope.launch { onSaveSettings(settings.copy(notificationLeadDays = leadDays)) }
                        },
                    )
                }
            }
        }

        // Data & Privacy
        item {
            PocketPilotCard {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Data & Privacy", style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
                    Text(
                        "Your ledger stays privately on your device.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary,
                    )
                    SecondaryButton(
                        text = if (showDataInventory) "Hide Data Summary" else "View Data Summary",
                        onClick = { showDataInventory = !showDataInventory },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    SecondaryButton(
                        text = "Export Transactions CSV",
                        onClick = { confirmCsvExport = true },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    if (showDataInventory) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            LegalDocumentRegistry.dataInventory.forEach { item ->
                                PocketPilotCard(containerColor = colors.elevatedSurface) {
                                    Text(item.category, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                                    Text(
                                        "${item.storageLocation} • ${item.thirdPartyAccess}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = colors.textMuted,
                                    )
                                }
                            }
                        }
                    }
                    if (exportedCsvPreview != null) {
                        PocketPilotCard(containerColor = colors.elevatedSurface) {
                            Text("CSV Export Preview", style = MaterialTheme.typography.labelMedium, color = colors.emeraldAccent)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(exportedCsvPreview!!.take(600), style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
                        }
                    }
                    DestructiveButton(
                        text = "Delete All Local Data",
                        onClick = { confirmLocalWipe = true },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }

        // Quick Module Links (Full-width, zero truncation)
        item {
            PocketPilotCard {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Security & Connected Tools", style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
                    SecondaryButton(text = "Security, PIN & Backups", onClick = onOpenSecurity, modifier = Modifier.fillMaxWidth())
                    SecondaryButton(text = "Bank & CSV Connections", onClick = onOpenBankConnections, modifier = Modifier.fillMaxWidth())
                    SecondaryButton(text = "AI Assistant Settings", onClick = onOpenAiAssistant, modifier = Modifier.fillMaxWidth())
                }
            }
        }

        // Clear legacy demo data if currently present
        if (settings.demoModeEnabled) {
            item {
                PocketPilotCard(borderColor = colors.warningAmber.copy(alpha = 0.5f)) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Sample Data Cleanup", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                        DestructiveButton(
                            text = "Remove Demo Data",
                            onClick = {
                                scope.launch {
                                    onResetDemoWorkspace()
                                    statusMessage = "Demo data removed."
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        }

        // Legal & Policies
        item {
            PocketPilotCard {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Legal & Policies", style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
                    FilterBar(
                        items = legalDocs.map { it.title to (selectedLegalDoc?.id == it.id) },
                        onSelect = { idx -> selectedLegalDoc = legalDocs[idx] },
                    )
                    selectedLegalDoc?.let { doc ->
                        PocketPilotCard(containerColor = colors.elevatedSurface) {
                            Text(doc.title, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(doc.content, style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
                        }
                    }
                }
            }
        }

        // About PocketPilot AI
        item {
            PocketPilotCard {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("About PocketPilot AI", style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
                        MetricBadge(
                            text = "v${PlatformUpdateProvider.installedVersion()}",
                            containerColor = colors.emeraldAccent,
                            contentColor = colors.emeraldAccent,
                        )
                    }
                    Text("Plan. Track. Grow.", style = MaterialTheme.typography.bodyMedium, color = colors.textMuted)
                    SecondaryButton(
                        text = "Check for Updates",
                        onClick = {
                            updateCheckState = UpdateManager.evaluateUpdate(metadata = null)
                            statusMessage = "Checked update channel (${PlatformUpdateProvider.channelLabel()})."
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }

        item { Spacer(modifier = Modifier.height(24.dp)) }
    }

    if (confirmDemoEnable) {
        ConfirmationDialog(
            title = "Load Demo Workspace?",
            message = "Adds clearly labeled [Demo] records isolated from cloud sync. Real accounts are preserved.",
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

    if (confirmCsvExport) {
        ConfirmationDialog(
            title = "Export Financial Transactions CSV?",
            message = "This creates plaintext transaction text containing financial records. Formula-injection protection is applied to cells.",
            confirmLabel = "Generate CSV",
            onConfirm = {
                confirmCsvExport = false
                scope.launch {
                    exportedCsvPreview = onExportTransactionsCsv()
                    statusMessage = "Formula-safe CSV export generated."
                }
            },
            onDismiss = { confirmCsvExport = false },
        )
    }

    if (confirmLocalWipe) {
        ConfirmationDialog(
            title = "Delete All Local Financial Data?",
            message = "This permanently deletes all on-device accounts, transactions, budgets, goals, bills, AI history, notifications, and sync queue. Cloud data (if any) requires DELETE /api/v1/account.",
            confirmLabel = "Delete Local Data",
            isDestructive = true,
            onConfirm = {
                confirmLocalWipe = false
                scope.launch {
                    onDeleteLocalData()
                    statusMessage = "All local data deleted. Ledger returned to empty state."
                }
            },
            onDismiss = { confirmLocalWipe = false },
        )
    }
}
