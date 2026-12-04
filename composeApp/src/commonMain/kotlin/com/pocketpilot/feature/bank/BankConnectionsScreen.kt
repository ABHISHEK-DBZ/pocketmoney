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
import com.pocketpilot.core.ui.components.PocketPageHeader
import com.pocketpilot.core.ui.components.PocketPrimaryButton
import com.pocketpilot.core.ui.components.PocketSecondaryButton
import com.pocketpilot.core.ui.components.PocketResponsivePage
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

    PocketResponsivePage(
        modifier = modifier,
        verticalSpacing = 14.dp,
    ) {
        item(key = "header") {
            PocketPageHeader(
                title = "Bank Links",
                subtitle = "Local-first accounts, CSV statements & AA boundary",
            )
        }
        // Manual & CSV Providers
        item {
            PocketCard(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Manual Accounts", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                        MetricBadge(text = "Active", containerColor = colors.emeraldAccent, contentColor = colors.emeraldAccent)
                    }
                    Text("Track cash, bank accounts, and cards offline.", style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
                    PocketSecondaryButton(
                        text = "Manage Accounts",
                        onClick = onOpenManualAccounts,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }

        item {
            PocketCard(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("CSV Statement Import", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                        MetricBadge(text = "Ready", containerColor = colors.infoBlue, contentColor = colors.infoBlue)
                    }
                    Text("Import transactions directly from bank CSV statements.", style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
                    PocketPrimaryButton(
                        text = "Import CSV",
                        onClick = onOpenCsvImport,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }

        // Automated Bank Sync (Coming Soon)
        item {
            PocketCard(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Automated Bank Sync", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                        MetricBadge(text = "Coming Soon", containerColor = colors.textMuted, contentColor = colors.textMuted)
                    }
                    Text(
                        "Direct Account Aggregator bank linking is planned for a future update. Zero bank passwords or OTPs are ever stored.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textMuted,
                    )
                }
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
