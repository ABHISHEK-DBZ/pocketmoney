package com.pocketpilot.domain.voice

import com.pocketpilot.core.money.CurrencyCode
import com.pocketpilot.core.money.Money
import com.pocketpilot.domain.model.Category
import com.pocketpilot.domain.model.FinancialAccount
import com.pocketpilot.domain.model.TransactionKind

data class VoiceTransactionDraft(
    val rawTranscript: String,
    val kind: TransactionKind,
    val amount: Money?,
    val title: String,
    val categoryId: String?,
    val accountId: String?,
    val occurredAtEpochMs: Long,
    val notes: String = "",
    val clarificationNeeded: String? = null,
) {
    val isReadyToConfirm: Boolean
        get() = amount != null && amount.isPositive && title.isNotBlank() && categoryId != null && accountId != null
}

object VoiceTransactionParser {

    private const val DAY_MS = 86_400_000L

    fun parse(
        transcript: String,
        defaultCurrency: CurrencyCode,
        accounts: List<FinancialAccount>,
        categories: List<Category>,
        nowEpochMs: Long,
    ): VoiceTransactionDraft {
        val clean = transcript.trim()
        val lower = clean.lowercase()

        if (clean.isEmpty()) {
            return VoiceTransactionDraft(
                rawTranscript = transcript,
                kind = TransactionKind.EXPENSE,
                amount = null,
                title = "",
                categoryId = categories.firstOrNull { it.kind == TransactionKind.EXPENSE }?.id,
                accountId = accounts.firstOrNull { !it.isArchived }?.id,
                occurredAtEpochMs = nowEpochMs,
                clarificationNeeded = "Please speak or enter a transaction description (for example: \"Spent 250 rupees on food today\").",
            )
        }

        val currency = detectCurrency(lower, defaultCurrency)
        val amount = extractAmount(clean, currency)
        val kind = detectKind(lower)
        val occurredAt = detectDate(lower, nowEpochMs)
        val matchedAccount = matchAccount(lower, accounts)
        val matchedCategory = matchCategory(lower, kind, categories)
        val title = extractTitle(clean, lower)

        val clarification = when {
            amount == null || !amount.isPositive ->
                "Could not detect a valid amount. Please enter the exact amount before confirming."
            title.isBlank() ->
                "Could not detect a description. Please add a short title."
            else -> null
        }

        return VoiceTransactionDraft(
            rawTranscript = clean,
            kind = kind,
            amount = amount,
            title = title,
            categoryId = matchedCategory?.id ?: categories.firstOrNull { it.kind == kind }?.id,
            accountId = matchedAccount?.id ?: accounts.firstOrNull { !it.isArchived }?.id,
            occurredAtEpochMs = occurredAt,
            notes = "Voice/text entry: \"$clean\"",
            clarificationNeeded = clarification,
        )
    }

    private fun detectCurrency(lower: String, fallback: CurrencyCode): CurrencyCode = when {
        lower.contains("₹") || lower.contains("rupee") || lower.contains("inr") || lower.contains("rs") -> CurrencyCode.INR
        lower.contains("$") || lower.contains("dollar") || lower.contains("usd") -> CurrencyCode.USD
        lower.contains("€") || lower.contains("euro") || lower.contains("eur") -> CurrencyCode.EUR
        lower.contains("£") || lower.contains("pound") || lower.contains("gbp") -> CurrencyCode.GBP
        lower.contains("¥") || lower.contains("yen") || lower.contains("jpy") -> CurrencyCode.JPY
        else -> fallback
    }

    private fun extractAmount(raw: String, currency: CurrencyCode): Money? {
        val regex = Regex("""[₹$€£¥]?\s*(\d[\d,]*(?:\.\d{1,2})?)""")
        val match = regex.find(raw) ?: return null
        val numeric = match.groupValues[1].replace(",", "")
        return runCatching { Money.parse(numeric, currency) }.getOrNull()
    }

    private fun detectKind(lower: String): TransactionKind {
        val incomeKeywords = listOf("received", "earned", "salary", "stipend", "refund", "got paid", "income", "credited", "bonus")
        return if (incomeKeywords.any { lower.contains(it) }) {
            TransactionKind.INCOME
        } else {
            TransactionKind.EXPENSE
        }
    }

    private fun detectDate(lower: String, nowEpochMs: Long): Long = when {
        lower.contains("yesterday") -> nowEpochMs - DAY_MS
        lower.contains("2 days ago") -> nowEpochMs - 2 * DAY_MS
        else -> nowEpochMs
    }

    private fun matchAccount(lower: String, accounts: List<FinancialAccount>): FinancialAccount? {
        val active = accounts.filter { !it.isArchived }
        active.firstOrNull { lower.contains(it.name.lowercase()) }?.let { return it }
        if (lower.contains("credit card") || lower.contains("card")) {
            active.firstOrNull { it.isLiability }?.let { return it }
        }
        if (lower.contains("upi") || lower.contains("wallet")) {
            active.firstOrNull { it.name.contains("wallet", ignoreCase = true) || it.name.contains("upi", ignoreCase = true) }
                ?.let { return it }
        }
        if (lower.contains("cash")) {
            active.firstOrNull { it.name.contains("cash", ignoreCase = true) }?.let { return it }
        }
        return null
    }

    private fun matchCategory(lower: String, kind: TransactionKind, categories: List<Category>): Category? {
        val sameKind = categories.filter { it.kind == kind }
        val rules = listOf(
            listOf("food", "grocer", "lunch", "dinner", "breakfast", "coffee", "cafe", "swiggy", "zomato", "restaurant") to "Food",
            listOf("uber", "ola", "metro", "bus", "train", "flight", "fuel", "petrol", "cab", "auto", "transport") to "Transport",
            listOf("electric", "water", "internet", "wifi", "fiber", "gas", "bill", "recharge", "utility") to "Utilities",
            listOf("rent", "housing", "lease", "apartment") to "Housing",
            listOf("netflix", "spotify", "prime", "subscription", "cloud") to "Subscriptions",
            listOf("salary", "stipend", "payroll") to "Salary",
            listOf("freelance", "client", "retainer", "rahul", "project") to "Freelance",
        )
        for ((keywords, catHint) in rules) {
            if (keywords.any { lower.contains(it) }) {
                sameKind.firstOrNull { it.name.contains(catHint, ignoreCase = true) }?.let { return it }
            }
        }
        return sameKind.firstOrNull()
    }

    private fun extractTitle(raw: String, lower: String): String {
        val prepositionRegex = Regex("""(?i)\b(?:on|for|from|at)\s+([a-zA-Z0-9 &'-]+?)(?=\s+(?:today|yesterday|using|via|with|by)\b|[.,!?]|$)""")
        val prepMatch = prepositionRegex.find(raw)
        if (prepMatch != null) {
            val extracted = prepMatch.groupValues[1].trim()
            if (extracted.isNotEmpty()) {
                return extracted.replaceFirstChar { it.uppercase() }
            }
        }
        if (lower.contains("salary")) return "Salary"
        if (lower.contains("groceries")) return "Groceries"

        val cleaned = raw
            .replace(Regex("""(?i)\b(spent|paid|bought|received|earned|rupees|inr|rs|usd|dollars|today|yesterday)\b"""), "")
            .replace(Regex("""[₹$€£¥]?\s*\d[\d,]*(?:\.\d{1,2})?"""), "")
            .replace(Regex("""\s+"""), " ")
            .trim()
            .trim('.', ',', '!')
        return cleaned.replaceFirstChar { it.uppercase() }
    }
}
