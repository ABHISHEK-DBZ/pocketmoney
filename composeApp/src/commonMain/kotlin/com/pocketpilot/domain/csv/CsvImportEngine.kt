package com.pocketpilot.domain.csv

import com.pocketpilot.core.money.CurrencyCode
import com.pocketpilot.core.money.Money
import com.pocketpilot.core.money.sumOrZero
import com.pocketpilot.data.repository.FinanceRepository
import com.pocketpilot.domain.model.Category
import com.pocketpilot.domain.model.TransactionKind
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atTime
import kotlinx.datetime.toInstant

enum class CsvDateFormat(val label: String, val patternHint: String) {
    AUTO("Auto-detect", "yyyy-MM-dd or dd/MM/yyyy"),
    ISO_YYYY_MM_DD("YYYY-MM-DD", "2026-12-01"),
    DMY_SLASH("DD/MM/YYYY", "01/12/2026"),
    MDY_SLASH("MM/DD/YYYY", "12/01/2026"),
    DMY_DASH("DD-MM-YYYY", "01-12-2026"),
}

data class CsvColumnMapping(
    val dateColumn: Int? = null,
    val titleColumn: Int? = null,
    val amountColumn: Int? = null,
    val debitColumn: Int? = null,
    val creditColumn: Int? = null,
    val typeColumn: Int? = null,
    val categoryColumn: Int? = null,
) {
    val hasRequiredColumns: Boolean
        get() = dateColumn != null &&
            titleColumn != null &&
            (amountColumn != null || (debitColumn != null && creditColumn != null) || debitColumn != null || creditColumn != null)
}

data class CsvImportConfig(
    val hasHeaderRow: Boolean = true,
    val dateFormat: CsvDateFormat = CsvDateFormat.AUTO,
    val currency: CurrencyCode = CurrencyCode.INR,
)

enum class CsvRowStatus {
    VALID,
    DUPLICATE,
    REJECTED,
}

data class ParsedCsvRow(
    val rowNumber: Int,
    val rawColumns: List<String>,
    val status: CsvRowStatus,
    val occurredAtEpochMs: Long? = null,
    val title: String = "",
    val kind: TransactionKind? = null,
    val amount: Money? = null,
    val categoryHint: String? = null,
    val errorReason: String? = null,
)

data class CsvImportPreview(
    val fileName: String,
    val headers: List<String>,
    val sampleRows: List<List<String>>,
    val mapping: CsvColumnMapping,
    val config: CsvImportConfig,
    val rows: List<ParsedCsvRow>,
) {
    val validRows: List<ParsedCsvRow> get() = rows.filter { it.status == CsvRowStatus.VALID }
    val duplicateRows: List<ParsedCsvRow> get() = rows.filter { it.status == CsvRowStatus.DUPLICATE }
    val rejectedRows: List<ParsedCsvRow> get() = rows.filter { it.status == CsvRowStatus.REJECTED }
}

data class CsvImportResult(
    val fileName: String,
    val importedCount: Int,
    val duplicateCount: Int,
    val rejectedCount: Int,
    val totalIncome: Money,
    val totalExpense: Money,
)

object CsvImportEngine {

    const val MAX_CSV_CHARS: Int = 2 * 1024 * 1024
    const val MAX_CSV_ROWS: Int = 10_000

    /**
     * Neutralizes spreadsheet formula injection (=, +, -, @, tab, CR) and quotes RFC-4180 CSV cells.
     */
    fun sanitizeCsvCell(raw: String): String {
        val trimmedStart = raw.trimStart()
        val safe = if (trimmedStart.startsWith("=") ||
            trimmedStart.startsWith("+") ||
            trimmedStart.startsWith("-") ||
            trimmedStart.startsWith("@") ||
            raw.startsWith("\t") ||
            raw.startsWith("\r")
        ) {
            "'$raw"
        } else {
            raw
        }
        val escaped = safe.replace("\"", "\"\"")
        return "\"$escaped\""
    }

    fun parseRawCsv(rawText: String): List<List<String>> {
        require(rawText.length <= MAX_CSV_CHARS) {
            "CSV file exceeds maximum allowed size (${MAX_CSV_CHARS / (1024 * 1024)} MiB)."
        }
        val normalized = rawText.replace("\r\n", "\n").replace("\r", "\n")
        val rows = mutableListOf<List<String>>()
        val currentRow = mutableListOf<String>()
        val currentField = StringBuilder()
        var inQuotes = false
        var i = 0

        while (i < normalized.length) {
            val ch = normalized[i]
            when {
                inQuotes -> {
                    if (ch == '"') {
                        if (i + 1 < normalized.length && normalized[i + 1] == '"') {
                            currentField.append('"')
                            i++
                        } else {
                            inQuotes = false
                        }
                    } else {
                        currentField.append(ch)
                    }
                }
                ch == '"' -> inQuotes = true
                ch == ',' -> {
                    currentRow.add(currentField.toString().trim())
                    currentField.clear()
                }
                ch == '\n' -> {
                    currentRow.add(currentField.toString().trim())
                    currentField.clear()
                    if (currentRow.any { it.isNotEmpty() }) {
                        require(rows.size < MAX_CSV_ROWS) {
                            "CSV exceeds maximum allowed row count ($MAX_CSV_ROWS rows)."
                        }
                        rows.add(currentRow.toList())
                    }
                    currentRow.clear()
                }
                else -> currentField.append(ch)
            }
            i++
        }

        if (currentField.isNotEmpty() || currentRow.isNotEmpty()) {
            currentRow.add(currentField.toString().trim())
            if (currentRow.any { it.isNotEmpty() }) {
                rows.add(currentRow.toList())
            }
        }
        return rows
    }

    fun detectMapping(headers: List<String>): CsvColumnMapping {
        fun findIndex(vararg keywords: String): Int? =
            headers.indexOfFirst { h ->
                val lower = h.lowercase().trim()
                keywords.any { kw -> lower == kw || lower.contains(kw) }
            }.takeIf { it >= 0 }

        return CsvColumnMapping(
            dateColumn = findIndex("txn date", "transaction date", "value date", "date", "posted"),
            titleColumn = findIndex("description", "narration", "particulars", "merchant", "title", "memo", "details"),
            amountColumn = findIndex("amount", "amt", "transaction amount"),
            debitColumn = findIndex("debit", "withdrawal", "dr amt", "outflow"),
            creditColumn = findIndex("credit", "deposit", "cr amt", "inflow"),
            typeColumn = findIndex("dr/cr", "drcr", "type", "direction"),
            categoryColumn = findIndex("category", "cat"),
        )
    }

    suspend fun buildPreview(
        fileName: String,
        rawText: String,
        config: CsvImportConfig,
        overrideMapping: CsvColumnMapping? = null,
        targetAccountId: String,
        repository: FinanceRepository,
    ): CsvImportPreview {
        val allRows = parseRawCsv(rawText)
        if (allRows.isEmpty()) {
            return CsvImportPreview(
                fileName = fileName,
                headers = emptyList(),
                sampleRows = emptyList(),
                mapping = CsvColumnMapping(),
                config = config,
                rows = emptyList(),
            )
        }

        val headers = if (config.hasHeaderRow) {
            allRows.first()
        } else {
            allRows.first().indices.map { "Column ${it + 1}" }
        }
        val dataRows = if (config.hasHeaderRow) allRows.drop(1) else allRows
        val mapping = overrideMapping ?: detectMapping(headers)
        val seenBatchFingerprints = HashSet<String>()

        val parsed = mutableListOf<ParsedCsvRow>()
        dataRows.forEachIndexed { idx, cols ->
            val rowNum = if (config.hasHeaderRow) idx + 2 else idx + 1
            val row = parseSingleRow(
                rowNumber = rowNum,
                cols = cols,
                mapping = mapping,
                config = config,
                targetAccountId = targetAccountId,
                seenBatchFingerprints = seenBatchFingerprints,
                repository = repository,
            )
            parsed.add(row)
        }

        return CsvImportPreview(
            fileName = fileName,
            headers = headers,
            sampleRows = dataRows.take(5),
            mapping = mapping,
            config = config,
            rows = parsed,
        )
    }

    suspend fun commitImport(
        preview: CsvImportPreview,
        targetAccountId: String,
        categories: List<Category>,
        repository: FinanceRepository,
    ): CsvImportResult {
        val valid = preview.validRows
        val importedIncome = mutableListOf<Money>()
        val importedExpense = mutableListOf<Money>()

        for (row in valid) {
            val kind = row.kind ?: continue
            val amount = row.amount ?: continue
            val occurredAt = row.occurredAtEpochMs ?: continue

            val categoryId = resolveCategoryId(
                hint = row.categoryHint,
                title = row.title,
                kind = kind,
                categories = categories,
            )

            repository.addTransaction(
                accountId = targetAccountId,
                categoryId = categoryId,
                kind = kind,
                amount = amount,
                title = row.title,
                notes = "Imported from ${preview.fileName} (row ${row.rowNumber})",
                tags = listOf("csv-import"),
                occurredAtEpochMs = occurredAt,
            )

            if (kind == TransactionKind.INCOME) importedIncome.add(amount) else importedExpense.add(amount)
        }

        return CsvImportResult(
            fileName = preview.fileName,
            importedCount = valid.size,
            duplicateCount = preview.duplicateRows.size,
            rejectedCount = preview.rejectedRows.size,
            totalIncome = importedIncome.sumOrZero(preview.config.currency),
            totalExpense = importedExpense.sumOrZero(preview.config.currency),
        )
    }

    private suspend fun parseSingleRow(
        rowNumber: Int,
        cols: List<String>,
        mapping: CsvColumnMapping,
        config: CsvImportConfig,
        targetAccountId: String,
        seenBatchFingerprints: MutableSet<String>,
        repository: FinanceRepository,
    ): ParsedCsvRow {
        if (!mapping.hasRequiredColumns) {
            return ParsedCsvRow(
                rowNumber = rowNumber,
                rawColumns = cols,
                status = CsvRowStatus.REJECTED,
                errorReason = "Required columns (Date, Description, and Amount or Debit/Credit) are not mapped.",
            )
        }

        val rawDate = mapping.dateColumn?.let { cols.getOrNull(it) }.orEmpty()
        val occurredAt = parseDateEpochMs(rawDate, config.dateFormat)
            ?: return ParsedCsvRow(
                rowNumber = rowNumber,
                rawColumns = cols,
                status = CsvRowStatus.REJECTED,
                errorReason = "Invalid date '$rawDate' for format ${config.dateFormat.label}.",
            )

        val title = mapping.titleColumn?.let { cols.getOrNull(it) }?.trim().orEmpty()
        if (title.isEmpty()) {
            return ParsedCsvRow(
                rowNumber = rowNumber,
                rawColumns = cols,
                status = CsvRowStatus.REJECTED,
                occurredAtEpochMs = occurredAt,
                errorReason = "Missing transaction description/title.",
            )
        }

        val amountResult = parseKindAndAmount(cols, mapping, config.currency)
        if (amountResult.error != null || amountResult.amount == null || amountResult.kind == null) {
            return ParsedCsvRow(
                rowNumber = rowNumber,
                rawColumns = cols,
                status = CsvRowStatus.REJECTED,
                occurredAtEpochMs = occurredAt,
                title = title,
                errorReason = amountResult.error ?: "Invalid amount.",
            )
        }

        val kind = amountResult.kind
        val amount = amountResult.amount
        val categoryHint = mapping.categoryColumn?.let { cols.getOrNull(it) }?.trim()?.takeIf { it.isNotEmpty() }

        val dayBucket = occurredAt / 86_400_000L
        val batchKey = "$targetAccountId|${kind.name}|${amount.minorUnits}|${amount.currency.code}|${title.lowercase()}|$dayBucket"
        val isBatchDuplicate = !seenBatchFingerprints.add(batchKey)
        val existingDuplicates = repository.findPotentialDuplicates(
            accountId = targetAccountId,
            kind = kind,
            amount = amount,
            title = title,
            occurredAtEpochMs = occurredAt,
        )

        val status = if (isBatchDuplicate || existingDuplicates.isNotEmpty()) {
            CsvRowStatus.DUPLICATE
        } else {
            CsvRowStatus.VALID
        }

        return ParsedCsvRow(
            rowNumber = rowNumber,
            rawColumns = cols,
            status = status,
            occurredAtEpochMs = occurredAt,
            title = title,
            kind = kind,
            amount = amount,
            categoryHint = categoryHint,
            errorReason = if (status == CsvRowStatus.DUPLICATE) "Duplicate of existing or earlier row." else null,
        )
    }

    private data class AmountParseResult(
        val kind: TransactionKind? = null,
        val amount: Money? = null,
        val error: String? = null,
    )

    private fun parseKindAndAmount(
        cols: List<String>,
        mapping: CsvColumnMapping,
        currency: CurrencyCode,
    ): AmountParseResult {
        val debitRaw = mapping.debitColumn?.let { cols.getOrNull(it) }?.trim().orEmpty()
        val creditRaw = mapping.creditColumn?.let { cols.getOrNull(it) }?.trim().orEmpty()

        if (mapping.debitColumn != null || mapping.creditColumn != null) {
            val debitMoney = parseCleanMoneyOrNull(debitRaw, currency)
            val creditMoney = parseCleanMoneyOrNull(creditRaw, currency)

            if (debitRaw.isNotEmpty() && debitMoney == null) {
                return AmountParseResult(error = "Invalid debit amount '$debitRaw'.")
            }
            if (creditRaw.isNotEmpty() && creditMoney == null) {
                return AmountParseResult(error = "Invalid credit amount '$creditRaw'.")
            }

            val hasDebit = debitMoney != null && debitMoney.isPositive
            val hasCredit = creditMoney != null && creditMoney.isPositive
            return when {
                hasDebit && hasCredit -> AmountParseResult(error = "Both Debit and Credit are non-zero on the same row.")
                hasDebit -> AmountParseResult(TransactionKind.EXPENSE, debitMoney)
                hasCredit -> AmountParseResult(TransactionKind.INCOME, creditMoney)
                else -> AmountParseResult(error = "Missing or zero Debit/Credit amount.")
            }
        }

        val amountRaw = mapping.amountColumn?.let { cols.getOrNull(it) }?.trim().orEmpty()
        val parsed = parseCleanMoneyOrNull(amountRaw, currency)
            ?: return AmountParseResult(error = "Invalid amount '$amountRaw'.")

        if (parsed.isZero) {
            return AmountParseResult(error = "Zero amount row rejected.")
        }

        val typeRaw = mapping.typeColumn?.let { cols.getOrNull(it) }?.trim()?.lowercase().orEmpty()
        val kind = when {
            typeRaw in setOf("cr", "credit", "in", "income", "+") -> TransactionKind.INCOME
            typeRaw in setOf("dr", "debit", "out", "expense", "-") -> TransactionKind.EXPENSE
            parsed.isNegative -> TransactionKind.EXPENSE
            else -> TransactionKind.INCOME
        }

        return AmountParseResult(kind, parsed.abs())
    }

    private fun parseCleanMoneyOrNull(raw: String, currency: CurrencyCode): Money? {
        if (raw.isBlank() || raw == "-" || raw == "--") return null
        val cleaned = raw
            .replace("₹", "")
            .replace("$", "")
            .replace("€", "")
            .replace("£", "")
            .replace("¥", "")
            .replace(currency.code, "", ignoreCase = true)
            .replace(" ", "")
            .trim()
        return runCatching { Money.parse(cleaned, currency) }.getOrNull()
    }

    fun parseDateEpochMs(raw: String, format: CsvDateFormat): Long? {
        val text = raw.trim()
        if (text.isEmpty()) return null

        val datePart = text.substringBefore(' ').substringBefore('T')
        val localDate = when (format) {
            CsvDateFormat.ISO_YYYY_MM_DD -> parseIsoDate(datePart)
            CsvDateFormat.DMY_SLASH -> parseDelimitedDate(datePart, '/', dayFirst = true)
            CsvDateFormat.MDY_SLASH -> parseDelimitedDate(datePart, '/', dayFirst = false)
            CsvDateFormat.DMY_DASH -> parseDelimitedDate(datePart, '-', dayFirst = true)
            CsvDateFormat.AUTO -> parseIsoDate(datePart)
                ?: parseDelimitedDate(datePart, '/', dayFirst = true)
                ?: parseDelimitedDate(datePart, '-', dayFirst = true)
                ?: parseDelimitedDate(datePart, '/', dayFirst = false)
        } ?: return null

        return localDate.atTime(12, 0).toInstant(TimeZone.UTC).toEpochMilliseconds()
    }

    private fun parseIsoDate(text: String): LocalDate? {
        val parts = text.split('-')
        if (parts.size != 3 || parts[0].length != 4) return null
        val y = parts[0].toIntOrNull() ?: return null
        val m = parts[1].toIntOrNull() ?: return null
        val d = parts[2].toIntOrNull() ?: return null
        return runCatching { LocalDate(y, m, d) }.getOrNull()
    }

    private fun parseDelimitedDate(text: String, sep: Char, dayFirst: Boolean): LocalDate? {
        val parts = text.split(sep)
        if (parts.size != 3) return null
        val p0 = parts[0].toIntOrNull() ?: return null
        val p1 = parts[1].toIntOrNull() ?: return null
        val year = parts[2].toIntOrNull() ?: return null
        if (year < 1900 || year > 2100) return null
        val day = if (dayFirst) p0 else p1
        val month = if (dayFirst) p1 else p0
        return runCatching { LocalDate(year, month, day) }.getOrNull()
    }

    private fun resolveCategoryId(
        hint: String?,
        title: String,
        kind: TransactionKind,
        categories: List<Category>,
    ): String {
        val matchingKind = categories.filter { it.kind == kind }
        if (!hint.isNullOrBlank()) {
            matchingKind.firstOrNull { it.name.contains(hint, ignoreCase = true) }?.let { return it.id }
        }
        val lower = title.lowercase()
        val keywordMap = listOf(
            listOf("swiggy", "zomato", "grocery", "groceries", "cafe", "coffee", "food", "restaurant") to "Food",
            listOf("uber", "ola", "metro", "fuel", "petrol", "bus", "flight", "transport") to "Transport",
            listOf("rent", "housing", "apartment", "lease") to "Housing",
            listOf("netflix", "spotify", "hosting", "subscription", "cloud", "prime") to "Subscriptions",
            listOf("electric", "water", "internet", "fiber", "bill", "utility") to "Utilities",
            listOf("salary", "payroll", "stipend") to "Salary",
            listOf("freelance", "retainer", "client", "invoice") to "Freelance",
        )
        for ((keywords, catKeyword) in keywordMap) {
            if (keywords.any { lower.contains(it) }) {
                matchingKind.firstOrNull { it.name.contains(catKeyword, ignoreCase = true) }?.let { return it.id }
            }
        }
        return matchingKind.firstOrNull()?.id ?: categories.first().id
    }
}
