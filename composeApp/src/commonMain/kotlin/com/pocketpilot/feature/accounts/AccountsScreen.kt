package com.pocketpilot.feature.accounts

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.pocketpilot.core.money.CurrencyCode
import com.pocketpilot.core.money.Money
import com.pocketpilot.core.ui.components.CurrencyAmount
import com.pocketpilot.core.ui.components.MetricBadge
import com.pocketpilot.core.ui.components.PocketCard
import com.pocketpilot.core.ui.components.PocketEmptyState
import com.pocketpilot.core.ui.components.PocketPageHeader
import com.pocketpilot.core.ui.components.PocketPrimaryButton
import com.pocketpilot.core.ui.components.PocketSecondaryButton
import com.pocketpilot.core.ui.components.PocketTextField
import com.pocketpilot.core.ui.components.PocketToggle
import com.pocketpilot.core.ui.components.PocketResponsivePage
import com.pocketpilot.core.ui.motion.PocketPhysicsReveal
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

    PocketResponsivePage(
        modifier = modifier,
        verticalSpacing = 14.dp,
    ) {
        item(key = "header") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                PocketPageHeader(
                    title = "Accounts",
                    subtitle = "Assets, wallets & credit cards",
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    PocketSecondaryButton(
                        text = "Transfer",
                        onClick = { showTransferDialog = true },
                        enabled = activeAccounts.size >= 2,
                        modifier = Modifier.weight(1f),
                    )
                    PocketPrimaryButton(
                        text = "+ Add Account",
                        onClick = { showCreateDialog = true },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        item {
            val heroGradient = Brush.linearGradient(
                colors = listOf(Color(0xFF071F15), Color(0xFF0E3E2A), Color(0xFF165B3E)),
            )
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(heroGradient)
                        .padding(18.dp),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "NET WORTH",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.72f),
                        )
                        CurrencyAmount(
                            amount = summary.netWorth,
                            masked = isSensitiveHidden,
                            large = true,
                            color = Color.White,
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    PocketCard(modifier = Modifier.weight(1f)) {
                        Text("Total Assets", style = MaterialTheme.typography.labelSmall, color = colors.textMuted, maxLines = 1)
                        Spacer(modifier = Modifier.height(4.dp))
                        CurrencyAmount(
                            amount = summary.totalAssets,
                            masked = isSensitiveHidden,
                            color = colors.incomeGreen,
                        )
                    }
                    PocketCard(modifier = Modifier.weight(1f)) {
                        Text("Credit Liabilities", style = MaterialTheme.typography.labelSmall, color = colors.textMuted, maxLines = 1)
                        Spacer(modifier = Modifier.height(4.dp))
                        CurrencyAmount(
                            amount = summary.totalLiabilities,
                            masked = isSensitiveHidden,
                            color = colors.expenseCoral,
                        )
                    }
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
                    PocketToggle(
                        checked = showArchived,
                        onCheckedChange = onToggleShowArchived,
                        contentDescriptionText = "Show archived accounts",
                    )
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
                val cardGradient = when {
                    account.isArchived -> listOf(Color(0xFF28322E), Color(0xFF1D2421))
                    account.type == AccountType.SAVINGS -> listOf(Color(0xFF0E3D29), Color(0xFF1A6B47))
                    account.type == AccountType.CURRENT -> listOf(Color(0xFF122B4A), Color(0xFF1E4F85))
                    account.type == AccountType.CREDIT -> listOf(Color(0xFF4A1D24), Color(0xFF8C3540))
                    account.type == AccountType.WALLET -> listOf(Color(0xFF2B224B), Color(0xFF4F3E8A))
                    else -> listOf(Color(0xFF153636), Color(0xFF235C5C))
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(Brush.linearGradient(cardGradient))
                        .background(
                            Brush.linearGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = 0.14f),
                                    Color.Transparent,
                                    Color.White.copy(alpha = 0.05f),
                                ),
                            ),
                        )
                        .padding(18.dp),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                // Minimal metallic card chip accent
                                Box(
                                    modifier = Modifier
                                        .size(width = 26.dp, height = 18.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(Color.White.copy(alpha = 0.24f)),
                                )
                                Text(
                                    text = account.name,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = Color.White.copy(alpha = 0.18f),
                            ) {
                                Text(
                                    text = if (account.isArchived) "Archived" else account.type.label,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = Color.White,
                                    maxLines = 1,
                                    softWrap = false,
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Bottom,
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = if (account.isLiability) "CURRENTLY OWED" else "AVAILABLE BALANCE",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.72f),
                                )
                                CurrencyAmount(
                                    amount = account.currentBalance,
                                    masked = isSensitiveHidden,
                                    large = true,
                                    color = Color.White,
                                )
                                if (account.creditLimit != null) {
                                    Text(
                                        text = "Credit limit: ${account.creditLimit.format(masked = isSensitiveHidden)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White.copy(alpha = 0.78f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Surface(
                                    onClick = { editingAccount = account },
                                    shape = CircleShape,
                                    color = Color.White.copy(alpha = 0.16f),
                                    modifier = Modifier.size(36.dp),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            Icons.Outlined.Edit,
                                            contentDescription = "Edit account",
                                            tint = Color.White,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                                Surface(
                                    onClick = {
                                        scope.launch {
                                            repository.setAccountArchived(account.id, !account.isArchived)
                                        }
                                    },
                                    shape = CircleShape,
                                    color = Color.White.copy(alpha = 0.16f),
                                    modifier = Modifier.size(36.dp),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = if (account.isArchived) Icons.Outlined.Unarchive else Icons.Outlined.Archive,
                                            contentDescription = if (account.isArchived) "Unarchive" else "Archive",
                                            tint = Color.White,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            Text(
                "Recent Transfers",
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
