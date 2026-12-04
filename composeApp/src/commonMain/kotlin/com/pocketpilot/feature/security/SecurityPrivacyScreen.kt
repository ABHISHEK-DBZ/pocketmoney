package com.pocketpilot.feature.security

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
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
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
import androidx.compose.ui.unit.dp
import com.pocketpilot.core.ui.components.MetricBadge
import com.pocketpilot.core.ui.components.PocketCard
import com.pocketpilot.core.ui.components.PocketConfirmDialog
import com.pocketpilot.core.ui.components.PocketPageHeader
import com.pocketpilot.core.ui.components.PocketPrimaryButton
import com.pocketpilot.core.ui.components.PocketSecondaryButton
import com.pocketpilot.core.ui.components.PocketTextField
import com.pocketpilot.core.ui.components.PocketToggle
import com.pocketpilot.core.ui.components.PocketResponsivePage
import com.pocketpilot.core.ui.theme.PocketPilotThemeTokens
import com.pocketpilot.data.repository.FinanceRepository
import com.pocketpilot.domain.security.BackupCrypto
import com.pocketpilot.domain.security.BackupRestorePreview
import com.pocketpilot.domain.security.BiometricAuthenticator
import com.pocketpilot.domain.security.SecureStorage
import com.pocketpilot.domain.sync.ConflictResolution
import com.pocketpilot.domain.sync.SyncConflictItem
import com.pocketpilot.domain.sync.SyncOpStatus
import com.pocketpilot.domain.sync.SyncOperationItem
import com.pocketpilot.intelligence.ai.AiConsentSettings
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SecurityPrivacyScreen(
    security: com.pocketpilot.data.repository.SecuritySettingsState,
    consent: AiConsentSettings,
    syncOperations: List<SyncOperationItem>,
    syncConflicts: List<SyncConflictItem>,
    repository: FinanceRepository,
    onLockNow: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = PocketPilotThemeTokens.colors
    val scope = rememberCoroutineScope()
    val storageStatus = remember { SecureStorage.status() }
    val biometricSupported = remember { BiometricAuthenticator.isBiometricAvailable() }
    val backupSupported = remember { BackupCrypto.isSupported() }

    var showPinDialog by remember { mutableStateOf(false) }
    var showBackupDialog by remember { mutableStateOf(false) }
    var showRestoreDialog by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    var statusBanner by remember { mutableStateOf<String?>(null) }
    var errorBanner by remember { mutableStateOf<String?>(null) }
    var generatedBackupJson by remember { mutableStateOf<String?>(null) }
    var exportedDataJson by remember { mutableStateOf<String?>(null) }
    var restorePreview by remember { mutableStateOf<BackupRestorePreview?>(null) }

    val pendingCount = syncOperations.count { it.status == SyncOpStatus.PENDING || it.status == SyncOpStatus.FAILED }
    val syncedCount = syncOperations.count { it.status == SyncOpStatus.SYNCED }
    val openConflicts = syncConflicts.filter { it.resolution == ConflictResolution.OPEN }

    PocketResponsivePage(
        modifier = modifier,
        verticalSpacing = 14.dp,
    ) {
        item(key = "header") {
            PocketPageHeader(
                title = "Security & Privacy",
                subtitle = "PIN lock, biometrics, encrypted backups & sync",
            )
        }
        if (security.appLockEnabled) {
            item {
                PocketPrimaryButton(
                    text = "Lock App Now",
                    onClick = onLockNow,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        if (statusBanner != null) {
            item {
                PocketCard(borderColor = colors.emeraldAccent) {
                    Text(statusBanner!!, style = MaterialTheme.typography.bodyMedium, color = colors.emeraldAccent)
                }
            }
        }
        if (errorBanner != null) {
            item {
                PocketCard(borderColor = colors.expenseCoral) {
                    Text(errorBanner!!, style = MaterialTheme.typography.bodyMedium, color = colors.expenseCoral)
                }
            }
        }

        // Session Security
        item {
            PocketCard(modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Outlined.Lock, contentDescription = null, tint = colors.emeraldAccent)
                    Text("Application Lock & Session Security", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                }
                Spacer(modifier = Modifier.height(8.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        if (security.appLockEnabled) "PIN Lock Active (salted SHA-256)" else "Application Lock Disabled",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        PocketSecondaryButton(
                            text = if (security.appLockEnabled) "Change PIN" else "Enable PIN",
                            onClick = { showPinDialog = true },
                        )
                        if (security.appLockEnabled) {
                            PocketSecondaryButton(
                                text = "Disable PIN",
                                onClick = { scope.launch { repository.disableAppLock() } },
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Biometric Unlock (Fingerprint / Face)",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textPrimary,
                        )
                        Text(
                            text = when {
                                !biometricSupported -> "Not available on this device/target (PIN fallback active)"
                                !security.appLockEnabled -> "Enable PIN Lock first to activate biometrics"
                                security.biometricEnabled -> "Active — unlock with fingerprint or face"
                                else -> "Available — tap to enable instant biometric unlock"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textMuted,
                        )
                    }
                    PocketToggle(
                        checked = security.biometricEnabled && security.appLockEnabled && biometricSupported,
                        enabled = security.appLockEnabled && biometricSupported,
                        onCheckedChange = { enabled ->
                            scope.launch {
                                repository.setBiometricEnabled(enabled)
                                statusBanner = if (enabled) {
                                    "Biometric unlock enabled."
                                } else {
                                    "Biometric unlock disabled; PIN remains active."
                                }
                            }
                        },
                        contentDescriptionText = "Biometric Unlock",
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text("Inactivity Lock Timeout", style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(1, 5, 15, 30).forEach { mins ->
                        FilterChip(
                            selected = security.inactivityTimeoutMinutes == mins,
                            onClick = { scope.launch { repository.setInactivityTimeoutMinutes(mins) } },
                            label = { Text("${mins}m") },
                        )
                    }
                }
            }
        }

        // Storage Protection Status
        item {
            PocketCard(modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Outlined.Security, contentDescription = null, tint = colors.emeraldAccent)
                    Text("On-Device Protection", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    "Your ledger is stored privately on this device. Use Encrypted Backup (AES-256-GCM) for portable password-protected copies.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary,
                )
            }
        }

        // Consent Controls
        item {
            PocketCard(modifier = Modifier.fillMaxWidth()) {
                Text("AI & Privacy Controls", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                Spacer(modifier = Modifier.height(10.dp))
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Cloud AI Explanations", style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary, modifier = Modifier.weight(1f))
                        PocketToggle(
                            checked = consent.cloudAiEnabled,
                            onCheckedChange = { enabled ->
                                scope.launch {
                                    repository.updateExtendedConsent(enabled, consent.redactSensitiveAmounts, consent.syncConsentEnabled)
                                }
                            },
                            contentDescriptionText = "Cloud AI Explanations",
                        )
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Redact Exact Amounts", style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary, modifier = Modifier.weight(1f))
                        PocketToggle(
                            checked = consent.redactSensitiveAmounts,
                            onCheckedChange = { redact ->
                                scope.launch {
                                    repository.updateExtendedConsent(consent.cloudAiEnabled, redact, consent.syncConsentEnabled)
                                }
                            },
                            contentDescriptionText = "Redact Exact Amounts",
                        )
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Cross-Device Sync", style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary, modifier = Modifier.weight(1f))
                        PocketToggle(
                            checked = consent.syncConsentEnabled,
                            onCheckedChange = { syncOn ->
                                scope.launch {
                                    repository.updateExtendedConsent(consent.cloudAiEnabled, consent.redactSensitiveAmounts, syncOn)
                                }
                            },
                            contentDescriptionText = "Cross-Device Sync",
                        )
                    }
                }
            }
        }

        // Offline Sync Outbox
        item {
            PocketCard(modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Outlined.Sync, contentDescription = null, tint = colors.emeraldAccent)
                        Text("Offline Sync Outbox", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    }
                    PocketSecondaryButton(
                        text = "Sync / Retry",
                        onClick = {
                            scope.launch {
                                val res = repository.runSyncNow()
                                statusBanner = res.skippedReason
                                    ?: "Sync batch: ${res.syncedCount} synced, ${res.conflictCount} conflicts, ${res.failedCount} deferred."
                            }
                        },
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MetricBadge(text = "$pendingCount Pending/Deferred", containerColor = colors.warningAmber, contentColor = colors.warningAmber)
                    MetricBadge(text = "$syncedCount Synced", containerColor = colors.incomeGreen, contentColor = colors.incomeGreen)
                    MetricBadge(text = "${openConflicts.size} Conflicts", containerColor = colors.expenseCoral, contentColor = colors.expenseCoral)
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    "All changes are safely saved on this device first.",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textMuted,
                )

                openConflicts.forEach { conflict ->
                    Spacer(modifier = Modifier.height(8.dp))
                    PocketCard(borderColor = colors.expenseCoral) {
                        Text("Conflict: ${conflict.localSummary} vs ${conflict.remoteSummary}", style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            PocketSecondaryButton(text = "Keep Local", onClick = {
                                scope.launch { repository.resolveSyncConflict(conflict.id, ConflictResolution.KEEP_LOCAL) }
                            })
                            PocketSecondaryButton(text = "Accept Remote", onClick = {
                                scope.launch { repository.resolveSyncConflict(conflict.id, ConflictResolution.ACCEPT_REMOTE) }
                            })
                        }
                    }
                }
            }
        }

        // Encrypted Backup, Export & Account Deletion
        item {
            PocketCard(modifier = Modifier.fillMaxWidth()) {
                Text("Encrypted Backup, Export & Account Deletion", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    if (backupSupported) "AES-256-GCM + PBKDF2-HMAC-SHA256 encrypted backup available."
                    else "Encrypted backup unavailable on this target (unencrypted fallback disabled).",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textMuted,
                )
                Spacer(modifier = Modifier.height(10.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    PocketPrimaryButton(
                        text = "Create Encrypted Backup",
                        enabled = backupSupported,
                        onClick = { showBackupDialog = true },
                    )
                    PocketSecondaryButton(
                        text = "Restore Backup",
                        enabled = backupSupported,
                        onClick = { showRestoreDialog = true },
                    )
                    PocketSecondaryButton(
                        text = "Export Summary JSON",
                        onClick = {
                            scope.launch {
                                exportedDataJson = repository.exportAllDataJson()
                            }
                        },
                    )
                    PocketSecondaryButton(
                        text = "Delete All Local Data",
                        onClick = { showDeleteConfirm = true },
                    )
                }
            }
        }

        item { Spacer(modifier = Modifier.height(24.dp)) }
    }

    if (showPinDialog) {
        var pinText by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showPinDialog = false },
            containerColor = colors.deepSurface,
            title = { Text("Set Application Lock PIN", color = colors.textPrimary) },
            text = {
                PocketTextField(value = pinText, onValueChange = { pinText = it }, label = "PIN (4+ characters)")
            },
            confirmButton = {
                PocketPrimaryButton(
                    text = "Save PIN",
                    enabled = pinText.length >= 4,
                    onClick = {
                        val pin = pinText
                        showPinDialog = false
                        scope.launch {
                            repository.setAppLockPin(pin, security.inactivityTimeoutMinutes)
                            statusBanner = "Application PIN lock enabled."
                        }
                    },
                )
            },
            dismissButton = { TextButton(onClick = { showPinDialog = false }) { Text("Cancel", color = colors.textMuted) } },
        )
    }

    if (showBackupDialog) {
        var passphrase by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showBackupDialog = false },
            containerColor = colors.deepSurface,
            title = { Text("Create Encrypted Backup", color = colors.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Enter an 8+ character passphrase. Unencrypted backups are never created.", style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
                    PocketTextField(value = passphrase, onValueChange = { passphrase = it }, label = "Backup Passphrase")
                }
            },
            confirmButton = {
                PocketPrimaryButton(
                    text = "Encrypt",
                    enabled = passphrase.length >= 8,
                    onClick = {
                        val pass = passphrase
                        showBackupDialog = false
                        scope.launch {
                            runCatching { repository.createEncryptedBackup(pass) }
                                .onSuccess { generatedBackupJson = it }
                                .onFailure { errorBanner = it.message }
                        }
                    },
                )
            },
            dismissButton = { TextButton(onClick = { showBackupDialog = false }) { Text("Cancel", color = colors.textMuted) } },
        )
    }

    if (generatedBackupJson != null) {
        AlertDialog(
            onDismissRequest = { generatedBackupJson = null },
            containerColor = colors.deepSurface,
            title = { Text("Encrypted Backup Envelope (AES-256-GCM)", color = colors.textPrimary) },
            text = {
                PocketTextField(value = generatedBackupJson!!, onValueChange = {}, label = "Backup JSON", singleLine = false)
            },
            confirmButton = { PocketPrimaryButton(text = "Close", onClick = { generatedBackupJson = null }) },
        )
    }

    if (showRestoreDialog) {
        var envelopeText by remember { mutableStateOf("") }
        var passphrase by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showRestoreDialog = false },
            containerColor = colors.deepSurface,
            title = { Text("Restore Encrypted Backup", color = colors.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    PocketTextField(value = envelopeText, onValueChange = { envelopeText = it }, label = "Backup JSON Envelope", singleLine = false)
                    PocketTextField(value = passphrase, onValueChange = { passphrase = it }, label = "Passphrase")
                }
            },
            confirmButton = {
                PocketPrimaryButton(
                    text = "Preview Restore",
                    enabled = envelopeText.isNotBlank() && passphrase.isNotBlank(),
                    onClick = {
                        runCatching { repository.previewEncryptedBackup(envelopeText, passphrase) }
                            .onSuccess {
                                showRestoreDialog = false
                                restorePreview = it
                            }
                            .onFailure {
                                showRestoreDialog = false
                                errorBanner = it.message ?: "Restore preview failed"
                            }
                    },
                )
            },
            dismissButton = { TextButton(onClick = { showRestoreDialog = false }) { Text("Cancel", color = colors.textMuted) } },
        )
    }

    if (restorePreview != null) {
        val p = restorePreview!!
        PocketConfirmDialog(
            title = "Confirm Restore",
            message = "Overwrite local accounts & transactions with backup (schema v${p.schemaVersion}, ${p.accountCount} accounts, ${p.transactionCount} transactions)?",
            confirmLabel = "Restore",
            onConfirm = {
                restorePreview = null
                scope.launch {
                    repository.restoreEncryptedBackup(p)
                    statusBanner = "Restored ${p.accountCount} accounts and ${p.transactionCount} transactions."
                }
            },
            onDismiss = { restorePreview = null },
        )
    }

    if (exportedDataJson != null) {
        AlertDialog(
            onDismissRequest = { exportedDataJson = null },
            containerColor = colors.deepSurface,
            title = { Text("Exported Data Summary", color = colors.textPrimary) },
            text = { PocketTextField(value = exportedDataJson!!, onValueChange = {}, label = "JSON", singleLine = false) },
            confirmButton = { PocketPrimaryButton(text = "Close", onClick = { exportedDataJson = null }) },
        )
    }

    if (showDeleteConfirm) {
        PocketConfirmDialog(
            title = "Delete All Local Data",
            message = "Permanently wipe all local accounts, transactions, budgets, goals, bills, AI history, consent, and sync queue? External backups or previously synced devices are not affected.",
            confirmLabel = "Delete Everything",
            onConfirm = {
                showDeleteConfirm = false
                scope.launch {
                    repository.deleteAllUserData()
                    statusBanner = "All local financial data, AI history, and sync queue cleared."
                }
            },
            onDismiss = { showDeleteConfirm = false },
        )
    }
}
