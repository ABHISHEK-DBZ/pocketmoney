package com.pocketpilot.feature.bank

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
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
import com.pocketpilot.core.ui.components.PocketPrimaryButton
import com.pocketpilot.core.ui.components.PocketSecondaryButton
import com.pocketpilot.core.ui.theme.PocketPilotThemeTokens
import com.pocketpilot.data.repository.FinanceRepository
import com.pocketpilot.domain.bank.AccountAggregatorBoundaryProvider
import com.pocketpilot.domain.bank.BankConsentState
import com.pocketpilot.domain.bank.BankProviderKind
import com.pocketpilot.domain.bank.CsvBankProvider
import com.pocketpilot.domain.bank.DiscoveredBankAccount
import com.pocketpilot.domain.bank.DiscoveredBankTransaction
import com.pocketpilot.domain.bank.ManualBankProvider
import com.pocketpilot.domain.bank.MockBankProvider
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BankConnectionsScreen(
    repository: FinanceRepository,
    onOpenManualAccounts: () -> Unit,
    onOpenCsvImport: () -> Unit,
    isSensitiveHidden: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = PocketPilotThemeTokens.colors
    val scope = rememberCoroutineScope()

    val manualProvider = remember { ManualBankProvider() }
    val csvProvider = remember { CsvBankProvider() }
    val mockProvider = remember { MockBankProvider() }
    val aaBoundaryProvider = remember { AccountAggregatorBoundaryProvider() }

    var mockConsentState by remember { mutableStateOf(mockProvider.getConsentStatus().state) }
    var mockSyncStatus by remember { mutableStateOf(mockProvider.getSyncStatus()) }
    var demoAccounts by remember { mutableStateOf<List<DiscoveredBankAccount>>(emptyList()) }
    var demoTransactions by remember { mutableStateOf<List<DiscoveredBankTransaction>>(emptyList()) }
    var showImportDemoConfirm by remember { mutableStateOf(false) }
    var statusBanner by remember { mutableStateOf<String?>(null) }
    var errorBanner by remember { mutableStateOf<String?>(null) }

    LazyColumn(
        modifier = modifier.fillMaxSize().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Spacer(modifier = Modifier.height(4.dp))
            Text("Bank Connections & Providers", style = MaterialTheme.typography.headlineMedium, color = colors.textPrimary)
            Text(
                "Read-only provider-independent architecture • Zero bank passwords or OTPs stored",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textMuted,
            )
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

        // Manual & CSV Providers
        item {
            PocketCard(modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(manualProvider.providerName, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                            MetricBadge(text = "Manual", containerColor = colors.emeraldAccent, contentColor = colors.emeraldAccent)
                        }
                        Text(manualProvider.checkAvailability().reason, style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
                    }
                    PocketSecondaryButton(text = "Manage Accounts", onClick = onOpenManualAccounts)
                }
            }
        }

        item {
            PocketCard(modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(csvProvider.providerName, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                            MetricBadge(text = "CSV Import", containerColor = colors.infoBlue, contentColor = colors.infoBlue)
                        }
                        Text(csvProvider.checkAvailability().reason, style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
                    }
                    PocketSecondaryButton(text = "Import CSV", onClick = onOpenCsvImport)
                }
            }
        }

        // Mock Bank Provider (DEMO DATA)
        item {
            PocketCard(
                modifier = Modifier.fillMaxWidth(),
                borderColor = colors.warningAmber.copy(alpha = 0.5f),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Outlined.AccountBalance, contentDescription = null, tint = colors.warningAmber)
                    Text(mockProvider.providerName, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    MetricBadge(text = "DEMO DATA", containerColor = colors.warningAmber, contentColor = colors.warningAmber)
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    "Consent: ${mockConsentState.label} • Status: $mockSyncStatus",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.textSecondary,
                )
                Spacer(modifier = Modifier.height(10.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    PocketPrimaryButton(
                        text = "Approve & Sync Demo",
                        onClick = {
                            scope.launch {
                                errorBanner = null
                                val consent = mockProvider.approveMockConsent()
                                mockConsentState = consent.state
                                runCatching {
                                    val accs = mockProvider.fetchAccounts(consent)
                                    val txs = accs.firstOrNull()?.let { mockProvider.fetchTransactions(it.externalId, consent) }.orEmpty()
                                    demoAccounts = accs
                                    demoTransactions = txs
                                    mockSyncStatus = mockProvider.getSyncStatus()
                                    statusBanner = "Loaded ${accs.size} DEMO accounts and ${txs.size} DEMO transactions."
                                }.onFailure { errorBanner = it.message }
                            }
                        },
                    )
                    if (demoAccounts.isNotEmpty()) {
                        PocketSecondaryButton(
                            text = "Import Demo Into Local DB",
                            onClick = { showImportDemoConfirm = true },
                        )
                    }
                    PocketSecondaryButton(
                        text = "Revoke Consent",
                        enabled = mockConsentState == BankConsentState.GRANTED,
                        onClick = {
                            val revoked = mockProvider.revokeConsent()
                            mockConsentState = revoked.state
                            mockSyncStatus = mockProvider.getSyncStatus()
                            demoAccounts = emptyList()
                            demoTransactions = emptyList()
                            statusBanner = "Mock bank consent revoked."
                        },
                    )
                }
            }
        }

        if (demoAccounts.isNotEmpty()) {
            items(demoAccounts, key = { it.externalId }) { acc ->
                PocketCard(modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text(acc.accountName, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                                MetricBadge(text = "DEMO DATA", containerColor = colors.warningAmber, contentColor = colors.warningAmber)
                            }
                            Text("${acc.institutionName} • ${acc.accountType.label}", style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                        }
                        Text(acc.balance.format(masked = isSensitiveHidden), style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    }
                }
            }
        }

        // Account Aggregator Boundary
        item {
            val avail = aaBoundaryProvider.checkAvailability()
            PocketCard(modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Outlined.WarningAmber, contentDescription = null, tint = colors.textMuted)
                    Text(aaBoundaryProvider.providerName, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    MetricBadge(text = "Boundary Only", containerColor = colors.textMuted, contentColor = colors.textMuted)
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(avail.reason, style = MaterialTheme.typography.bodyMedium, color = colors.textMuted)
            }
        }

        item { Spacer(modifier = Modifier.height(24.dp)) }
    }

    if (showImportDemoConfirm) {
        PocketConfirmDialog(
            title = "Import DEMO Accounts?",
            message = "This will add ${demoAccounts.size} simulated DEMO accounts into your local PocketPilot database. Real accounts remain untouched.",
            confirmLabel = "Import Demo Data",
            onConfirm = {
                showImportDemoConfirm = false
                scope.launch {
                    demoAccounts.forEach { da ->
                        repository.createAccount(
                            name = "[DEMO] ${da.accountName}",
                            type = da.accountType,
                            openingBalance = da.balance,
                        )
                    }
                    statusBanner = "Imported ${demoAccounts.size} [DEMO] accounts into local database."
                }
            },
            onDismiss = { showImportDemoConfirm = false },
        )
    }
}
