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
import com.pocketpilot.core.ui.components.ConfirmationDialog
import com.pocketpilot.core.ui.components.DestructiveButton
import com.pocketpilot.core.ui.components.FilterBar
import com.pocketpilot.core.ui.components.FormInput
import com.pocketpilot.core.ui.components.MetricBadge
import com.pocketpilot.core.ui.components.OfflineStatusBanner
import com.pocketpilot.core.ui.components.PocketPilotCard
import com.pocketpilot.core.ui.components.PocketToggle
import com.pocketpilot.core.ui.components.PrimaryButton
import com.pocketpilot.core.ui.components.SecondaryButton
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

@Composable
fun SettingsScreen(
    settings: UserProfileSettingsState,
    darkTheme: Boolean,
    onToggleTheme: (Boolean) -> Unit,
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

    LazyColumn(
        modifier = modifier.fillMaxSize().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Spacer(modifier = Modifier.height(4.dp))
            Text("Settings, Privacy & Legal Centre", style = MaterialTheme.typography.headlineMedium, color = colors.textPrimary)
            Text(
                "Using PocketPilot locally • Profile, Preferences, Privacy, Security, Updates & Legal",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textMuted,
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
                        Text("1. My Profile & Cloud Status", style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
                        MetricBadge(text = "Local-Only", containerColor = colors.infoBlue, contentColor = colors.infoBlue)
                    }
                    Text(
                        "Using PocketPilot locally. Cloud registration is optional and never forced.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary,
                    )
                    FormInput(
                        value = profileName,
                        onValueChange = { profileName = it },
                        label = "Display name (optional)",
                        placeholder = "Leave blank for neutral greeting",
                    )

                    HorizontalDivider(color = colors.cardBorder)
                    Text("2. Preferences", style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
                    Text("Preferred currency", style = MaterialTheme.typography.labelMedium, color = colors.textMuted)
                    FilterBar(
                        items = CurrencyCode.entries.map { "${it.code} (${it.symbol})" to (it == currency) },
                        onSelect = { idx -> currency = CurrencyCode.entries[idx] },
                    )
                    Text("First day of week", style = MaterialTheme.typography.labelMedium, color = colors.textMuted)
                    FilterBar(
                        items = listOf("MONDAY", "SUNDAY").map { it to (it == firstDayOfWeek) },
                        onSelect = { idx -> firstDayOfWeek = listOf("MONDAY", "SUNDAY")[idx] },
                    )
                    Text("Date display format", style = MaterialTheme.typography.labelMedium, color = colors.textMuted)
                    FilterBar(
                        items = listOf("YYYY-MM-DD", "DD/MM/YYYY", "MM/DD/YYYY").map { it to (it == dateFormat) },
                        onSelect = { idx -> dateFormat = listOf("YYYY-MM-DD", "DD/MM/YYYY", "MM/DD/YYYY")[idx] },
                    )
                    Text("Emergency reserve target (months of expenses)", style = MaterialTheme.typography.labelMedium, color = colors.textMuted)
                    FilterBar(
                        items = listOf(3, 6, 9, 12).map { "$it months" to (it == reserveMonths) },
                        onSelect = { idx -> reserveMonths = listOf(3, 6, 9, 12)[idx] },
                    )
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

        // 3. Appearance, Accessibility & Optional Ambient Mode
        item {
            PocketPilotCard {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("3. Appearance & Accessibility", style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Dark Theme", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                            Text("Quiet Confidence dark forest surface", style = MaterialTheme.typography.bodyMedium, color = colors.textMuted)
                        }
                        PocketToggle(
                            checked = darkTheme,
                            onCheckedChange = onToggleTheme,
                            contentDescriptionText = "Dark theme",
                        )
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Reduce Motion", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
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
                    Text("Ambient background (optional, pauses when Reduce Motion is on)", style = MaterialTheme.typography.labelMedium, color = colors.textMuted)
                    FilterBar(
                        items = AmbientMode.entries.map { it.label to (it == ambientMode) },
                        onSelect = { idx ->
                            ambientMode = AmbientMode.entries[idx]
                            scope.launch {
                                onSaveSettings(settings.copy(ambientMode = ambientMode.name))
                                statusMessage = "Ambient appearance set to ${ambientMode.label}."
                            }
                        },
                    )
                }
            }
        }

        // 4. Notifications
        item {
            PocketPilotCard {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("4. Notifications", style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
                        SecondaryButton(text = "Notification Centre", onClick = onOpenNotifications)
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

        // 5. Privacy Centre (Data Inventory, Export, Local vs Cloud Deletion)
        item {
            PocketPilotCard {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("5. Privacy Centre & Data Control", style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
                    Text(
                        "All ledger reads/writes happen on-device first. Cloud sync and Cloud AI remain off unless explicitly consented.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary,
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        SecondaryButton(
                            text = if (showDataInventory) "Hide Data Inventory" else "View Data Inventory",
                            onClick = { showDataInventory = !showDataInventory },
                            modifier = Modifier.weight(1f),
                        )
                        SecondaryButton(
                            text = "Export Safe CSV",
                            onClick = { confirmCsvExport = true },
                            modifier = Modifier.weight(1f),
                        )
                    }
                    if (showDataInventory) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            LegalDocumentRegistry.dataInventory.forEach { item ->
                                PocketPilotCard(containerColor = colors.elevatedSurface) {
                                    Text(item.category, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                                    Text(
                                        "${item.storageLocation} • ${item.thirdPartyAccess} • ${item.deletionBehavior}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = colors.textMuted,
                                    )
                                }
                            }
                        }
                    }
                    if (exportedCsvPreview != null) {
                        PocketPilotCard(containerColor = colors.elevatedSurface) {
                            Text("Formula-Safe CSV Export Preview", style = MaterialTheme.typography.labelMedium, color = colors.emeraldAccent)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(exportedCsvPreview!!.take(600), style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
                        }
                    }
                    OfflineStatusBanner(
                        statusLabel = "Local Wipe vs. Cloud Account Deletion",
                        detail = "Wiping local data resets this device to an empty ledger. Cloud account deletion requires authenticated DELETE /api/v1/account when connected.",
                        isWarning = true,
                    )
                    DestructiveButton(
                        text = "Delete All Local Data",
                        onClick = { confirmLocalWipe = true },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }

        // 6, 7, 8, 9. Security, AI & Connected Services, Sync & Devices, Backup & Storage
        item {
            PocketPilotCard {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("6–9. Security, AI, Sync & Backups", style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
                    Text(
                        "Local SQLDelight SQLite is NOT full-DB encrypted (OS sandbox only). Exported backups use AES-GCM.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary,
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SecondaryButton(text = "Security & Sync", onClick = onOpenSecurity, modifier = Modifier.weight(1f))
                        SecondaryButton(text = "Bank Links", onClick = onOpenBankConnections, modifier = Modifier.weight(1f))
                        SecondaryButton(text = "AI Controls", onClick = onOpenAiAssistant, modifier = Modifier.weight(1f))
                    }
                }
            }
        }

        // Demo Workspace Isolation Controls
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
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        SecondaryButton(text = "Load Demo Data", onClick = { confirmDemoEnable = true }, modifier = Modifier.weight(1f))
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

        // 10. Legal Centre & 11. Help & Support
        item {
            PocketPilotCard {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("10–11. Legal Centre & Support (${legalDocs.size} docs)", style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
                        MetricBadge(
                            text = if (releaseReadiness.isReadyForPublicRelease) "Operator Ready" else "Owner Fields Pending",
                            containerColor = if (releaseReadiness.isReadyForPublicRelease) colors.incomeGreen else colors.warningAmber,
                            contentColor = if (releaseReadiness.isReadyForPublicRelease) colors.incomeGreen else colors.warningAmber,
                        )
                    }
                    if (!releaseReadiness.isReadyForPublicRelease) {
                        Text(
                            "Pending owner/legal details before store launch: ${releaseReadiness.missingFields.take(4).joinToString(", ")} (+${(releaseReadiness.missingFields.size - 4).coerceAtLeast(0)} more).",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.warningAmber,
                        )
                    }
                    FilterBar(
                        items = legalDocs.map { it.title to (selectedLegalDoc?.id == it.id) },
                        onSelect = { idx -> selectedLegalDoc = legalDocs[idx] },
                    )
                    selectedLegalDoc?.let { doc ->
                        PocketPilotCard(containerColor = colors.elevatedSurface) {
                            Text("${doc.title} (v${doc.version})", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                            Text("Region: ${doc.region} • Reviewed: ${doc.lastReviewedDate}", style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(doc.content, style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text("Operator: ${doc.operatorName} • Contact: ${doc.contact}", style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                        }
                    }
                }
            }
        }

        // 12. About PocketPilot & Automatic Updates
        item {
            PocketPilotCard {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("12. About & Application Updates", style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
                        MetricBadge(
                            text = "v${PlatformUpdateProvider.installedVersion()}",
                            containerColor = colors.emeraldAccent,
                            contentColor = colors.emeraldAccent,
                        )
                    }
                    Text("Channel: ${PlatformUpdateProvider.channelLabel()}", style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
                    Text(PlatformUpdateProvider.supportSummary(), style = MaterialTheme.typography.bodyMedium, color = colors.textMuted)
                    when (val res = updateCheckState) {
                        is UpdateCheckResult.NotAvailable -> Text("Status: ${res.reason}", style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
                        is UpdateCheckResult.UpToDate -> Text("Status: Up to date (${res.installedVersion}).", style = MaterialTheme.typography.bodyMedium, color = colors.incomeGreen)
                        is UpdateCheckResult.UpdateAvailable -> Text("Update ${res.metadata.latestVersion} (${res.severity.name}): ${res.metadata.releaseNotes}", style = MaterialTheme.typography.bodyMedium, color = colors.infoBlue)
                        is UpdateCheckResult.Error -> Text("Status: ${res.message}", style = MaterialTheme.typography.bodyMedium, color = colors.expenseCoral)
                    }
                    SecondaryButton(
                        text = "Check Update Capability",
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
