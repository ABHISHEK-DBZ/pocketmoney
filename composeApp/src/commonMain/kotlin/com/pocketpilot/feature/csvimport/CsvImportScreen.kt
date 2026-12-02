package com.pocketpilot.feature.csvimport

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
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.pocketpilot.core.ui.components.MetricBadge
import com.pocketpilot.core.ui.components.PocketCard
import com.pocketpilot.core.ui.components.PocketConfirmDialog
import com.pocketpilot.core.ui.components.PocketEmptyState
import com.pocketpilot.core.ui.components.PocketErrorState
import com.pocketpilot.core.ui.components.PocketLoadingState
import com.pocketpilot.core.ui.components.PocketPrimaryButton
import com.pocketpilot.core.ui.components.PocketSecondaryButton
import com.pocketpilot.core.ui.components.PocketTextField
import com.pocketpilot.core.ui.theme.PocketPilotThemeTokens
import com.pocketpilot.data.repository.FinanceRepository
import com.pocketpilot.domain.csv.CsvColumnMapping
import com.pocketpilot.domain.csv.CsvDateFormat
import com.pocketpilot.domain.csv.CsvFilePicker
import com.pocketpilot.domain.csv.CsvImportConfig
import com.pocketpilot.domain.csv.CsvImportEngine
import com.pocketpilot.domain.csv.CsvImportPreview
import com.pocketpilot.domain.csv.CsvImportResult
import com.pocketpilot.domain.csv.CsvRowStatus
import com.pocketpilot.domain.model.Category
import com.pocketpilot.domain.model.FinancialAccount
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val SAMPLE_BANK_CSV = """
Date,Description,Debit,Credit,Category
2026-12-01,FreshMart Groceries,1250.00,,Food & Dining
2026-12-01,Client Milestone Payout,,25000.00,Freelance Income
2026-12-02,Metro Smart Card,450.00,,Transport
2026-12-02,Invalid Future Row,abc,,Utilities
2026-12-02,Metro Smart Card,450.00,,Transport
""".trimIndent()

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CsvImportScreen(
    accounts: List<FinancialAccount>,
    categories: List<Category>,
    repository: FinanceRepository,
    isSensitiveHidden: Boolean,
    onImportCompleted: (CsvImportResult) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = PocketPilotThemeTokens.colors
    val scope = rememberCoroutineScope()
    val activeAccounts = accounts.filter { !it.isArchived }

    var selectedAccountId by remember(activeAccounts) {
        mutableStateOf(activeAccounts.firstOrNull()?.id ?: "")
    }
    var fileName by remember { mutableStateOf("statement.csv") }
    var rawCsvText by remember { mutableStateOf("") }
    var hasHeaderRow by remember { mutableStateOf(true) }
    var dateFormat by remember { mutableStateOf(CsvDateFormat.AUTO) }
    var overrideMapping by remember { mutableStateOf<CsvColumnMapping?>(null) }

    var preview by remember { mutableStateOf<CsvImportPreview?>(null) }
    var isParsing by remember { mutableStateOf(false) }
    var isImporting by remember { mutableStateOf(false) }
    var showConfirmDialog by remember { mutableStateOf(false) }
    var importResult by remember { mutableStateOf<CsvImportResult?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val selectedAccount = activeAccounts.firstOrNull { it.id == selectedAccountId } ?: activeAccounts.firstOrNull()

    LaunchedEffect(rawCsvText, selectedAccountId, hasHeaderRow, dateFormat, overrideMapping) {
        if (rawCsvText.isBlank() || selectedAccount == null) {
            preview = null
            return@LaunchedEffect
        }
        isParsing = true
        errorMessage = null
        try {
            val built = withContext(Dispatchers.Default) {
                CsvImportEngine.buildPreview(
                    fileName = fileName,
                    rawText = rawCsvText,
                    config = CsvImportConfig(
                        hasHeaderRow = hasHeaderRow,
                        dateFormat = dateFormat,
                        currency = selectedAccount.currentBalance.currency,
                    ),
                    overrideMapping = overrideMapping,
                    targetAccountId = selectedAccount.id,
                    repository = repository,
                )
            }
            preview = built
        } catch (e: Throwable) {
            errorMessage = e.message ?: "Failed to parse CSV"
        } finally {
            isParsing = false
        }
    }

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
                    Text("CSV Statement Importer", style = MaterialTheme.typography.headlineMedium, color = colors.textPrimary)
                    Text(
                        "Preview, map columns, validate, and confirm before saving",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textMuted,
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PocketSecondaryButton(
                        text = "Load Sample",
                        onClick = {
                            fileName = "sample_bank_statement.csv"
                            overrideMapping = null
                            importResult = null
                            rawCsvText = SAMPLE_BANK_CSV
                        },
                    )
                    PocketPrimaryButton(
                        text = "Select CSV File",
                        onClick = {
                            scope.launch {
                                val picked = CsvFilePicker.pickCsvFile()
                                if (picked != null) {
                                    fileName = picked.fileName
                                    overrideMapping = null
                                    importResult = null
                                    rawCsvText = picked.content
                                } else {
                                    errorMessage = "No file selected (you can also paste CSV text or load the sample below)."
                                }
                            }
                        },
                    )
                }
            }
        }

        if (activeAccounts.isEmpty()) {
            item {
                PocketEmptyState(
                    title = "No active accounts",
                    description = "Create an active account before importing bank statements.",
                    icon = Icons.Outlined.UploadFile,
                )
            }
        } else {
            item {
                PocketCard(modifier = Modifier.fillMaxWidth()) {
                    Text("1. Target Account & Parsing Settings", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Target Account", style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        activeAccounts.forEach { acc ->
                            FilterChip(
                                selected = acc.id == selectedAccountId,
                                onClick = { selectedAccountId = acc.id },
                                label = { Text("${acc.name} (${acc.currentBalance.currency.code})") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = colors.emeraldContainer,
                                    selectedLabelColor = colors.emeraldAccent,
                                ),
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Date Format", style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        CsvDateFormat.entries.forEach { fmt ->
                            FilterChip(
                                selected = dateFormat == fmt,
                                onClick = { dateFormat = fmt },
                                label = { Text(fmt.label) },
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("First row contains column headers", style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
                        Switch(checked = hasHeaderRow, onCheckedChange = {
                            hasHeaderRow = it
                            overrideMapping = null
                        })
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    PocketTextField(
                        value = rawCsvText,
                        onValueChange = {
                            importResult = null
                            rawCsvText = it
                        },
                        label = "CSV Content ($fileName)",
                        placeholder = "Paste CSV lines or click Select CSV File…",
                        singleLine = false,
                    )
                }
            }
        }

        if (errorMessage != null) {
            item { PocketErrorState(message = errorMessage!!) }
        }

        if (importResult != null) {
            val res = importResult!!
            item {
                PocketCard(
                    containerColor = colors.elevatedSurface,
                    borderColor = colors.emeraldAccent,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Outlined.CheckCircle, contentDescription = null, tint = colors.emeraldAccent)
                        Text("Import Confirmed & Saved", style = MaterialTheme.typography.titleMedium, color = colors.emeraldAccent)
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        "Imported ${res.importedCount} transactions from ${res.fileName}. " +
                            "Skipped ${res.duplicateCount} duplicates and ${res.rejectedCount} invalid rows.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textPrimary,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        "Inflow: ${res.totalIncome.format(masked = isSensitiveHidden)} • Outflow: ${res.totalExpense.format(masked = isSensitiveHidden)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.textSecondary,
                    )
                }
            }
        }

        if (isParsing) {
            item { PocketLoadingState("Parsing & validating CSV rows…") }
        } else if (preview != null && preview!!.headers.isNotEmpty()) {
            val p = preview!!
            item {
                PocketCard(modifier = Modifier.fillMaxWidth()) {
                    Text("2. Column Mapping (${p.headers.size} columns detected)", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    Spacer(modifier = Modifier.height(8.dp))
                    ColumnMappingSelector(
                        label = "Date Column",
                        headers = p.headers,
                        selectedIndex = p.mapping.dateColumn,
                        onSelect = { overrideMapping = p.mapping.copy(dateColumn = it) },
                    )
                    ColumnMappingSelector(
                        label = "Description Column",
                        headers = p.headers,
                        selectedIndex = p.mapping.titleColumn,
                        onSelect = { overrideMapping = p.mapping.copy(titleColumn = it) },
                    )
                    ColumnMappingSelector(
                        label = "Amount Column (optional if Debit/Credit mapped)",
                        headers = p.headers,
                        selectedIndex = p.mapping.amountColumn,
                        onSelect = { overrideMapping = p.mapping.copy(amountColumn = it) },
                    )
                    ColumnMappingSelector(
                        label = "Debit Column (optional)",
                        headers = p.headers,
                        selectedIndex = p.mapping.debitColumn,
                        onSelect = { overrideMapping = p.mapping.copy(debitColumn = it) },
                    )
                    ColumnMappingSelector(
                        label = "Credit Column (optional)",
                        headers = p.headers,
                        selectedIndex = p.mapping.creditColumn,
                        onSelect = { overrideMapping = p.mapping.copy(creditColumn = it) },
                    )
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    SummaryCountCard("Valid", p.validRows.size, colors.incomeGreen, Modifier.weight(1f))
                    SummaryCountCard("Duplicates", p.duplicateRows.size, colors.warningAmber, Modifier.weight(1f))
                    SummaryCountCard("Rejected", p.rejectedRows.size, colors.expenseCoral, Modifier.weight(1f))
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("3. Row-Level Validation Preview", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    PocketPrimaryButton(
                        text = if (isImporting) "Importing…" else "Confirm & Import (${p.validRows.size})",
                        enabled = p.validRows.isNotEmpty() && !isImporting && selectedAccount != null,
                        onClick = { showConfirmDialog = true },
                    )
                }
            }

            items(p.rows.take(100), key = { it.rowNumber }) { row ->
                val (badgeText, badgeColor) = when (row.status) {
                    CsvRowStatus.VALID -> "VALID" to colors.incomeGreen
                    CsvRowStatus.DUPLICATE -> "DUPLICATE" to colors.warningAmber
                    CsvRowStatus.REJECTED -> "REJECTED" to colors.expenseCoral
                }
                PocketCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text("Row ${row.rowNumber}", style = MaterialTheme.typography.labelMedium, color = colors.textMuted)
                                MetricBadge(text = badgeText, containerColor = badgeColor, contentColor = badgeColor)
                                if (row.title.isNotEmpty()) {
                                    Text(row.title, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                                }
                            }
                            if (row.errorReason != null) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Icon(Icons.Outlined.WarningAmber, contentDescription = null, tint = badgeColor)
                                    Text(row.errorReason, style = MaterialTheme.typography.labelSmall, color = badgeColor)
                                }
                            }
                        }
                        if (row.amount != null) {
                            Text(
                                text = row.amount.format(masked = isSensitiveHidden),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = colors.textPrimary,
                            )
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(24.dp)) }
    }

    if (showConfirmDialog && preview != null && selectedAccount != null) {
        val p = preview!!
        PocketConfirmDialog(
            title = "Confirm CSV Import",
            message = "Import ${p.validRows.size} valid transactions into '${selectedAccount.name}'? " +
                "${p.duplicateRows.size} duplicates and ${p.rejectedRows.size} invalid rows will be skipped.",
            confirmLabel = "Import Now",
            onConfirm = {
                showConfirmDialog = false
                isImporting = true
                scope.launch {
                    try {
                        val res = CsvImportEngine.commitImport(
                            preview = p,
                            targetAccountId = selectedAccount.id,
                            categories = categories,
                            repository = repository,
                        )
                        importResult = res
                        rawCsvText = ""
                        preview = null
                        onImportCompleted(res)
                    } catch (e: Throwable) {
                        errorMessage = e.message ?: "Import failed"
                    } finally {
                        isImporting = false
                    }
                }
            },
            onDismiss = { showConfirmDialog = false },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ColumnMappingSelector(
    label: String,
    headers: List<String>,
    selectedIndex: Int?,
    onSelect: (Int?) -> Unit,
) {
    val colors = PocketPilotThemeTokens.colors
    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            FilterChip(
                selected = selectedIndex == null,
                onClick = { onSelect(null) },
                label = { Text("None") },
            )
            headers.forEachIndexed { idx, header ->
                FilterChip(
                    selected = selectedIndex == idx,
                    onClick = { onSelect(idx) },
                    label = { Text(header) },
                )
            }
        }
        HorizontalDivider(color = colors.cardBorder.copy(alpha = 0.4f), modifier = Modifier.padding(top = 4.dp))
    }
}

@Composable
private fun SummaryCountCard(
    label: String,
    count: Int,
    accent: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier,
) {
    val colors = PocketPilotThemeTokens.colors
    PocketCard(modifier = modifier) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = colors.textMuted)
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = count.toString(),
            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
            color = accent,
        )
    }
}
