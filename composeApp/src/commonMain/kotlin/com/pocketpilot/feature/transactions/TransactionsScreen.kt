package com.pocketpilot.feature.transactions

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import com.pocketpilot.core.money.Money
import com.pocketpilot.core.ui.charts.CategoryAvatarIcon
import com.pocketpilot.core.ui.components.CurrencyAmount
import com.pocketpilot.core.ui.components.FilterBar
import com.pocketpilot.core.ui.components.MetricBadge
import com.pocketpilot.core.ui.components.PocketCard
import com.pocketpilot.core.ui.components.PocketConfirmDialog
import com.pocketpilot.core.ui.components.PocketEmptyState
import com.pocketpilot.core.ui.components.PocketPageHeader
import com.pocketpilot.core.ui.components.PocketPrimaryButton
import com.pocketpilot.core.ui.components.PocketSecondaryButton
import com.pocketpilot.core.ui.components.PocketTextField
import com.pocketpilot.core.ui.components.PocketResponsivePage
import com.pocketpilot.core.ui.motion.PocketPhysicsReveal
import com.pocketpilot.core.ui.theme.PocketPilotThemeTokens
import com.pocketpilot.data.repository.FinanceRepository
import com.pocketpilot.domain.model.Category
import com.pocketpilot.domain.model.FinancialAccount
import com.pocketpilot.domain.model.TransactionFilter
import com.pocketpilot.domain.model.TransactionItem
import com.pocketpilot.domain.model.TransactionKind
import com.pocketpilot.domain.model.TransactionSort
import kotlinx.coroutines.launch
import kotlinx.datetime.Clock

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TransactionsScreen(
    transactions: List<TransactionItem>,
    accounts: List<FinancialAccount>,
    categories: List<Category>,
    filter: TransactionFilter,
    sort: TransactionSort,
    onFilterChange: (TransactionFilter) -> Unit,
    onSortChange: (TransactionSort) -> Unit,
    repository: FinanceRepository,
    isSensitiveHidden: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = PocketPilotThemeTokens.colors
    val scope = rememberCoroutineScope()

    var showEditor by remember { mutableStateOf(false) }
    var editingTx by remember { mutableStateOf<TransactionItem?>(null) }
    var pendingDelete by remember { mutableStateOf<TransactionItem?>(null) }
    var exportedCsv by remember { mutableStateOf<String?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val activeAccounts = accounts.filter { !it.isArchived }

    PocketResponsivePage(
        modifier = modifier,
        verticalSpacing = 12.dp,
    ) {
        item(key = "header") {
            PocketPageHeader(
                title = "Transactions",
                subtitle = "Search, filter & manage your ledger",
            )
        }

        item(key = "actions") {
            PocketPhysicsReveal(index = 1) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    PocketSecondaryButton(
                        text = "Export CSV",
                        onClick = { exportedCsv = repository.exportTransactionsCsv(transactions) },
                        modifier = Modifier.weight(1f),
                    )
                    PocketPrimaryButton(
                        text = "+ Add Entry",
                        enabled = activeAccounts.isNotEmpty() && categories.isNotEmpty(),
                        onClick = {
                            editingTx = null
                            showEditor = true
                        },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        item {
            PocketTextField(
                value = filter.query,
                onValueChange = { onFilterChange(filter.copy(query = it)) },
                label = "Search transactions…",
            )
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterBar(
                    items = listOf(
                        "All" to (filter.kind == null),
                        "Income" to (filter.kind == TransactionKind.INCOME),
                        "Expenses" to (filter.kind == TransactionKind.EXPENSE),
                    ),
                    onSelect = { idx ->
                        val nextKind = when (idx) {
                            1 -> TransactionKind.INCOME
                            2 -> TransactionKind.EXPENSE
                            else -> null
                        }
                        onFilterChange(filter.copy(kind = nextKind))
                    },
                )
                FilterBar(
                    items = TransactionSort.entries.map { it.label to (sort == it) },
                    onSelect = { idx -> onSortChange(TransactionSort.entries[idx]) },
                )
            }
        }

        if (errorMessage != null) {
            item {
                PocketCard(borderColor = colors.expenseCoral) {
                    Text(errorMessage!!, color = colors.expenseCoral, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }

        if (transactions.isEmpty()) {
            item {
                PocketEmptyState(
                    title = "No matching transactions",
                    description = "Adjust your filters or add a new income/expense entry.",
                    actionLabel = "Add Transaction",
                    onAction = {
                        editingTx = null
                        showEditor = true
                    },
                )
            }
        } else {
            items(transactions, key = { it.id }) { tx ->
                PocketCard(modifier = Modifier.fillMaxWidth().animateItem()) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        // Row 1: Category Avatar + Title + 1-line Amount (zero wrapping)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            CategoryAvatarIcon(
                                categoryName = tx.categoryName,
                                isIncome = tx.kind == TransactionKind.INCOME,
                                size = 40.dp,
                            )
                            Text(
                                text = tx.title,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = colors.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            CurrencyAmount(
                                amount = tx.amount,
                                masked = isSensitiveHidden,
                                prefix = if (tx.kind == TransactionKind.INCOME) "+" else "-",
                                color = if (tx.kind == TransactionKind.INCOME) colors.incomeGreen else colors.expenseCoral,
                            )
                        }

                        // Row 2: Category badge + Account/Tags + Edit/Delete actions
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                MetricBadge(
                                    text = tx.categoryName,
                                    containerColor = colors.infoBlue,
                                    contentColor = colors.infoBlue,
                                )
                                Text(
                                    text = buildString {
                                        append(tx.accountName)
                                        if (!tx.subcategory.isNullOrBlank()) append(" • ${tx.subcategory}")
                                        if (tx.tags.isNotEmpty()) append(" • #${tx.tags.joinToString(" #")}")
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.textMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(onClick = {
                                    editingTx = tx
                                    showEditor = true
                                }) {
                                    Icon(Icons.Outlined.Edit, contentDescription = "Edit transaction", tint = colors.textSecondary)
                                }
                                IconButton(onClick = { pendingDelete = tx }) {
                                    Icon(Icons.Outlined.Delete, contentDescription = "Delete transaction", tint = colors.expenseCoral)
                                }
                            }
                        }

                        if (tx.notes.isNotBlank()) {
                            Text(
                                text = tx.notes,
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textSecondary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(24.dp)) }
    }

    if (showEditor && activeAccounts.isNotEmpty()) {
        TransactionEditorDialog(
            initial = editingTx,
            accounts = activeAccounts,
            categories = categories,
            repository = repository,
            onDismiss = {
                showEditor = false
                editingTx = null
            },
            onSave = { accountId, categoryId, subcategory, kind, amount, title, notes, tags ->
                scope.launch {
                    try {
                        errorMessage = null
                        if (editingTx == null) {
                            repository.addTransaction(
                                accountId = accountId,
                                categoryId = categoryId,
                                subcategory = subcategory,
                                kind = kind,
                                amount = amount,
                                title = title,
                                notes = notes,
                                tags = tags,
                            )
                        } else {
                            repository.updateTransaction(
                                transactionId = editingTx!!.id,
                                accountId = accountId,
                                categoryId = categoryId,
                                subcategory = subcategory,
                                kind = kind,
                                amount = amount,
                                title = title,
                                notes = notes,
                                tags = tags,
                                occurredAtEpochMs = editingTx!!.occurredAtEpochMs,
                            )
                        }
                        showEditor = false
                        editingTx = null
                    } catch (e: Exception) {
                        errorMessage = e.message ?: "Failed to save transaction"
                    }
                }
            },
        )
    }

    if (pendingDelete != null) {
        PocketConfirmDialog(
            title = "Delete Transaction",
            message = "Delete '${pendingDelete!!.title}' (${pendingDelete!!.amount.format()})? Account balance will be adjusted.",
            confirmLabel = "Delete",
            onConfirm = {
                val id = pendingDelete!!.id
                pendingDelete = null
                scope.launch { repository.deleteTransaction(id) }
            },
            onDismiss = { pendingDelete = null },
        )
    }

    if (exportedCsv != null) {
        AlertDialog(
            onDismissRequest = { exportedCsv = null },
            containerColor = colors.deepSurface,
            title = {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Outlined.Download, contentDescription = null, tint = colors.emeraldAccent)
                    Text("CSV Export (${transactions.size} rows)", color = colors.textPrimary)
                }
            },
            text = {
                PocketTextField(
                    value = exportedCsv!!,
                    onValueChange = {},
                    label = "CSV Output",
                    singleLine = false,
                )
            },
            confirmButton = {
                PocketPrimaryButton(text = "Close", onClick = { exportedCsv = null })
            },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TransactionEditorDialog(
    initial: TransactionItem?,
    accounts: List<FinancialAccount>,
    categories: List<Category>,
    repository: FinanceRepository,
    onDismiss: () -> Unit,
    onSave: (
        accountId: String,
        categoryId: String,
        subcategory: String?,
        kind: TransactionKind,
        amount: Money,
        title: String,
        notes: String,
        tags: List<String>,
    ) -> Unit,
) {
    val colors = PocketPilotThemeTokens.colors
    val scope = rememberCoroutineScope()

    var kind by remember { mutableStateOf(initial?.kind ?: TransactionKind.EXPENSE) }
    var accountId by remember { mutableStateOf(initial?.accountId ?: accounts.first().id) }
    val matchingCategories = categories.filter { it.kind == kind }
    var categoryId by remember {
        mutableStateOf(
            initial?.categoryId ?: matchingCategories.firstOrNull()?.id ?: categories.first().id,
        )
    }
    var title by remember { mutableStateOf(initial?.title ?: "") }
    var amountText by remember {
        mutableStateOf(
            initial?.let {
                val factor = it.amount.currency.minorFactor
                val major = it.amount.minorUnits / factor
                val minor = it.amount.minorUnits % factor
                if (minor == 0L) major.toString() else "$major.${minor.toString().padStart(2, '0')}"
            } ?: "",
        )
    }
    var subcategory by remember { mutableStateOf(initial?.subcategory ?: "") }
    var notes by remember { mutableStateOf(initial?.notes ?: "") }
    var tagsText by remember { mutableStateOf(initial?.tags?.joinToString(", ") ?: "") }
    var customCategoryName by remember { mutableStateOf("") }
    var duplicateWarning by remember { mutableStateOf(false) }

    val selectedAccount = accounts.firstOrNull { it.id == accountId } ?: accounts.first()

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.deepSurface,
        title = { Text(if (initial == null) "Add Transaction" else "Edit Transaction", color = colors.textPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TransactionKind.entries.forEach { k ->
                        FilterChip(
                            selected = kind == k,
                            onClick = {
                                kind = k
                                categories.firstOrNull { it.kind == k }?.let { categoryId = it.id }
                            },
                            label = { Text(k.name) },
                        )
                    }
                }
                PocketTextField(value = title, onValueChange = { title = it }, label = "Title")
                PocketTextField(
                    value = amountText,
                    onValueChange = { amountText = it },
                    label = "Amount (${selectedAccount.currentBalance.currency.code})",
                )
                Text("Account", style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    accounts.forEach { acc ->
                        FilterChip(
                            selected = accountId == acc.id,
                            onClick = { accountId = acc.id },
                            label = { Text(acc.name) },
                        )
                    }
                }
                Text("Category", style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    matchingCategories.forEach { cat ->
                        FilterChip(
                            selected = categoryId == cat.id,
                            onClick = { categoryId = cat.id },
                            label = { Text(cat.name) },
                        )
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    PocketTextField(
                        value = customCategoryName,
                        onValueChange = { customCategoryName = it },
                        label = "New custom category",
                        modifier = Modifier.weight(1f),
                    )
                    PocketSecondaryButton(
                        text = "Add",
                        enabled = customCategoryName.isNotBlank(),
                        onClick = {
                            scope.launch {
                                val created = repository.createCustomCategory(customCategoryName, kind)
                                categoryId = created.id
                                customCategoryName = ""
                            }
                        },
                    )
                }
                PocketTextField(value = subcategory, onValueChange = { subcategory = it }, label = "Subcategory (optional)")
                PocketTextField(value = tagsText, onValueChange = { tagsText = it }, label = "Tags (comma-separated)")
                PocketTextField(value = notes, onValueChange = { notes = it }, label = "Notes")

                if (duplicateWarning) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Outlined.WarningAmber, contentDescription = null, tint = colors.warningAmber)
                        Text(
                            "Possible duplicate detected for today. Click Save again to confirm.",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.warningAmber,
                        )
                    }
                }
            }
        },
        confirmButton = {
            PocketPrimaryButton(
                text = "Save",
                enabled = title.isNotBlank() && amountText.isNotBlank(),
                onClick = {
                    scope.launch {
                        val parsedAmount = Money.parse(amountText, selectedAccount.currentBalance.currency)
                        if (initial == null && !duplicateWarning) {
                            val dupes = repository.findPotentialDuplicates(
                                accountId = accountId,
                                kind = kind,
                                amount = parsedAmount,
                                title = title,
                                occurredAtEpochMs = Clock.System.now().toEpochMilliseconds(),
                            )
                            if (dupes.isNotEmpty()) {
                                duplicateWarning = true
                                return@launch
                            }
                        }
                        val tags = tagsText.split(',').map { it.trim() }.filter { it.isNotEmpty() }
                        onSave(accountId, categoryId, subcategory.ifBlank { null }, kind, parsedAmount, title, notes, tags)
                    }
                },
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = colors.textMuted) }
        },
    )
}
