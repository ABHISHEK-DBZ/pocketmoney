package com.pocketpilot.feature.accounts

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
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.Unarchive
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.pocketpilot.core.money.CurrencyCode
import com.pocketpilot.core.money.Money
import com.pocketpilot.core.ui.components.MetricBadge
import com.pocketpilot.core.ui.components.PocketCard
import com.pocketpilot.core.ui.components.PocketEmptyState
import com.pocketpilot.core.ui.components.PocketPrimaryButton
import com.pocketpilot.core.ui.components.PocketSecondaryButton
import com.pocketpilot.core.ui.components.PocketTextField
import com.pocketpilot.core.ui.theme.PocketPilotThemeTokens
import com.pocketpilot.data.repository.FinanceRepository
import com.pocketpilot.domain.model.AccountSummary
import com.pocketpilot.domain.model.AccountType
import com.pocketpilot.domain.model.FinancialAccount
import com.pocketpilot.domain.model.TransferRecord
import kotlinx.coroutines.launch

@Composable
fun AccountsScreen(
    accounts: List<FinancialAccount>,
    summary: AccountSummary,
    transfers: List<TransferRecord>,
    showArchived: Boolean,
    onToggleShowArchived: (Boolean) -> Unit,
    repository: FinanceRepository,
    isSensitiveHidden: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = PocketPilotThemeTokens.colors
    val scope = rememberCoroutineScope()

    var showCreateDialog by remember { mutableStateOf(false) }
    var editingAccount by remember { mutableStateOf<FinancialAccount?>(null) }
    var showTransferDialog by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val activeAccounts = accounts.filter { !it.isArchived }

    LazyColumn(
        modifier = modifier.fillMaxSize().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text("Accounts & Transfers", style = MaterialTheme.typography.headlineMedium, color = colors.textPrimary)
                    Text(
                        "Assets and credit liabilities tracked separately",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textMuted,
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PocketSecondaryButton(
                        text = "Transfer",
                        onClick = { showTransferDialog = true },
                        enabled = activeAccounts.size >= 2,
                    )
                    PocketPrimaryButton(
                        text = "Add Account",
                        onClick = { showCreateDialog = true },
                    )
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                PocketCard(modifier = Modifier.weight(1f)) {
                    Text("Total Assets", style = MaterialTheme.typography.labelMedium, color = colors.textMuted)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        summary.totalAssets.format(masked = isSensitiveHidden),
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = colors.incomeGreen,
                    )
                }
                PocketCard(modifier = Modifier.weight(1f)) {
                    Text("Credit Liabilities", style = MaterialTheme.typography.labelMedium, color = colors.textMuted)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        summary.totalLiabilities.format(masked = isSensitiveHidden),
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = colors.expenseCoral,
                    )
                }
                PocketCard(modifier = Modifier.weight(1f)) {
                    Text("Net Worth", style = MaterialTheme.typography.labelMedium, color = colors.textMuted)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        summary.netWorth.format(masked = isSensitiveHidden),
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = colors.textPrimary,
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

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Your Accounts (${accounts.size})", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text("Show archived", style = MaterialTheme.typography.labelMedium, color = colors.textMuted)
                    Switch(checked = showArchived, onCheckedChange = onToggleShowArchived)
                }
            }
        }

        if (accounts.isEmpty()) {
            item {
                PocketEmptyState(
                    title = "No accounts yet",
                    description = "Create a Cash, Savings, Current, Credit, or Wallet account to start tracking balances.",
                    actionLabel = "Add Account",
                    onAction = { showCreateDialog = true },
                )
            }
        } else {
            items(accounts, key = { it.id }) { account ->
                PocketCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = account.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colors.textPrimary,
                                )
                                MetricBadge(
                                    text = account.type.label,
                                    containerColor = if (account.isLiability) colors.expenseCoral else colors.infoBlue,
                                    contentColor = if (account.isLiability) colors.expenseCoral else colors.infoBlue,
                                )
                                if (account.isArchived) {
                                    MetricBadge(
                                        text = "Archived",
                                        containerColor = colors.textMuted,
                                        contentColor = colors.textMuted,
                                    )
                                }
                            }
                            if (account.creditLimit != null) {
                                Text(
                                    text = "Credit limit: ${account.creditLimit.format(masked = isSensitiveHidden)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.textMuted,
                                )
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = if (account.isLiability) "Owed" else "Balance",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.textMuted,
                                )
                                Text(
                                    text = account.currentBalance.format(masked = isSensitiveHidden),
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = if (account.isLiability) colors.expenseCoral else colors.incomeGreen,
                                )
                            }
                            IconButton(onClick = { editingAccount = account }) {
                                Icon(Icons.Outlined.Edit, contentDescription = "Edit account", tint = colors.textSecondary)
                            }
                            IconButton(onClick = {
                                scope.launch {
                                    repository.setAccountArchived(account.id, !account.isArchived)
                                }
                            }) {
                                Icon(
                                    imageVector = if (account.isArchived) Icons.Outlined.Unarchive else Icons.Outlined.Archive,
                                    contentDescription = if (account.isArchived) "Unarchive" else "Archive",
                                    tint = colors.textMuted,
                                )
                            }
                        }
                    }
                }
            }
        }

        item {
            Text(
                "Internal Transfers (Excluded from Income & Expenses)",
                style = MaterialTheme.typography.titleMedium,
                color = colors.textPrimary,
            )
        }

        if (transfers.isEmpty()) {
            item {
                PocketCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        "No internal transfers recorded yet.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textMuted,
                    )
                }
            }
        } else {
            item {
                PocketCard(modifier = Modifier.fillMaxWidth()) {
                    transfers.take(10).forEachIndexed { index, trf ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(Icons.Outlined.SwapHoriz, contentDescription = null, tint = colors.infoBlue)
                                Column {
                                    Text(
                                        "${trf.fromAccountName} → ${trf.toAccountName}",
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = colors.textPrimary,
                                    )
                                    if (trf.note.isNotEmpty()) {
                                        Text(trf.note, style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                                    }
                                }
                            }
                            Text(
                                text = trf.amount.format(masked = isSensitiveHidden),
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.infoBlue,
                            )
                        }
                        if (index < transfers.take(10).lastIndex) {
                            HorizontalDivider(color = colors.cardBorder.copy(alpha = 0.6f))
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(24.dp)) }
    }

    if (showCreateDialog || editingAccount != null) {
        AccountEditorDialog(
            initial = editingAccount,
            onDismiss = {
                showCreateDialog = false
                editingAccount = null
            },
            onSave = { name, type, currency, openingText, limitText ->
                scope.launch {
                    try {
                        errorMessage = null
                        val limit = limitText.trim().takeIf { it.isNotEmpty() }?.let { Money.parse(it, currency) }
                        if (editingAccount == null) {
                            val opening = Money.parse(openingText.ifBlank { "0" }, currency)
                            repository.createAccount(name, type, opening, limit)
                        } else {
                            repository.updateAccount(editingAccount!!.id, name, type, limit)
                        }
                        showCreateDialog = false
                        editingAccount = null
                    } catch (e: Exception) {
                        errorMessage = e.message ?: "Failed to save account"
                    }
                }
            },
        )
    }

    if (showTransferDialog && activeAccounts.size >= 2) {
        TransferDialog(
            accounts = activeAccounts,
            onDismiss = { showTransferDialog = false },
            onTransfer = { fromId, toId, amountText, note ->
                scope.launch {
                    try {
                        errorMessage = null
                        val fromAcc = activeAccounts.first { it.id == fromId }
                        val amount = Money.parse(amountText, fromAcc.currentBalance.currency)
                        repository.createTransfer(fromId, toId, amount, note)
                        showTransferDialog = false
                    } catch (e: Exception) {
                        errorMessage = e.message ?: "Transfer failed"
                    }
                }
            },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AccountEditorDialog(
    initial: FinancialAccount?,
    onDismiss: () -> Unit,
    onSave: (name: String, type: AccountType, currency: CurrencyCode, openingText: String, limitText: String) -> Unit,
) {
    val colors = PocketPilotThemeTokens.colors
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var type by remember { mutableStateOf(initial?.type ?: AccountType.SAVINGS) }
    var currency by remember { mutableStateOf(initial?.currentBalance?.currency ?: CurrencyCode.INR) }
    var openingText by remember { mutableStateOf("0") }
    var limitText by remember { mutableStateOf(initial?.creditLimit?.let { (it.minorUnits / currency.minorFactor).toString() } ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.deepSurface,
        title = { Text(if (initial == null) "New Account" else "Edit Account", color = colors.textPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                PocketTextField(value = name, onValueChange = { name = it }, label = "Account Name")
                Text("Account Type", style = MaterialTheme.typography.labelMedium, color = colors.textMuted)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    AccountType.entries.forEach { t ->
                        FilterChip(
                            selected = type == t,
                            onClick = { type = t },
                            label = { Text(t.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = colors.emeraldContainer,
                                selectedLabelColor = colors.emeraldAccent,
                            ),
                        )
                    }
                }
                if (initial == null) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        CurrencyCode.entries.forEach { c ->
                            FilterChip(
                                selected = currency == c,
                                onClick = { currency = c },
                                label = { Text(c.code) },
                            )
                        }
                    }
                    PocketTextField(
                        value = openingText,
                        onValueChange = { openingText = it },
                        label = if (type.isLiability) "Opening Balance Owed (${currency.code})" else "Opening Balance (${currency.code})",
                    )
                }
                if (type == AccountType.CREDIT) {
                    PocketTextField(
                        value = limitText,
                        onValueChange = { limitText = it },
                        label = "Credit Limit (optional)",
                    )
                }
            }
        },
        confirmButton = {
            PocketPrimaryButton(
                text = "Save",
                enabled = name.isNotBlank(),
                onClick = { onSave(name, type, currency, openingText, limitText) },
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = colors.textMuted) }
        },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TransferDialog(
    accounts: List<FinancialAccount>,
    onDismiss: () -> Unit,
    onTransfer: (fromId: String, toId: String, amountText: String, note: String) -> Unit,
) {
    val colors = PocketPilotThemeTokens.colors
    var fromId by remember { mutableStateOf(accounts.first().id) }
    var toId by remember { mutableStateOf(accounts.getOrNull(1)?.id ?: accounts.first().id) }
    var amountText by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.deepSurface,
        title = { Text("Internal Account Transfer", color = colors.textPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("From Account", style = MaterialTheme.typography.labelMedium, color = colors.textMuted)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    accounts.forEach { acc ->
                        FilterChip(
                            selected = fromId == acc.id,
                            onClick = { fromId = acc.id },
                            label = { Text(acc.name) },
                        )
                    }
                }
                Text("To Account", style = MaterialTheme.typography.labelMedium, color = colors.textMuted)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    accounts.forEach { acc ->
                        FilterChip(
                            selected = toId == acc.id,
                            onClick = { toId = acc.id },
                            label = { Text(acc.name) },
                        )
                    }
                }
                PocketTextField(value = amountText, onValueChange = { amountText = it }, label = "Amount")
                PocketTextField(value = note, onValueChange = { note = it }, label = "Note (optional)")
            }
        },
        confirmButton = {
            PocketPrimaryButton(
                text = "Transfer",
                enabled = fromId != toId && amountText.isNotBlank(),
                onClick = { onTransfer(fromId, toId, amountText, note) },
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = colors.textMuted) }
        },
    )
}
