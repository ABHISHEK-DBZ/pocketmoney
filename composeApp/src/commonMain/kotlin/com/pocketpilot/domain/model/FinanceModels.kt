package com.pocketpilot.domain.model

import com.pocketpilot.core.money.CurrencyCode
import com.pocketpilot.core.money.Money

enum class AccountType(val label: String, val isLiability: Boolean) {
    CASH("Cash", isLiability = false),
    SAVINGS("Savings", isLiability = false),
    CURRENT("Current", isLiability = false),
    CREDIT("Credit Card", isLiability = true),
    WALLET("Wallet", isLiability = false),
    CUSTOM("Custom", isLiability = false);

    companion object {
        fun fromString(raw: String): AccountType =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: CUSTOM
    }
}

data class FinancialAccount(
    val id: String,
    val name: String,
    val type: AccountType,
    val currentBalance: Money,
    val openingBalance: Money,
    val creditLimit: Money? = null,
    val isArchived: Boolean = false,
    val createdAtEpochMs: Long = 0L,
    val updatedAtEpochMs: Long = 0L,
) {
    val isLiability: Boolean get() = type.isLiability
}

data class AccountSummary(
    val currency: CurrencyCode,
    val totalAssets: Money,
    val totalLiabilities: Money,
    val availableBalance: Money,
    val netWorth: Money,
)

enum class TransactionKind {
    INCOME,
    EXPENSE;

    companion object {
        fun fromString(raw: String): TransactionKind =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: EXPENSE
    }
}

data class Category(
    val id: String,
    val name: String,
    val parentId: String? = null,
    val kind: TransactionKind,
    val colorHex: Long,
    val isCustom: Boolean = false,
)

data class TransactionItem(
    val id: String,
    val accountId: String,
    val accountName: String,
    val categoryId: String,
    val categoryName: String,
    val categoryColorHex: Long,
    val subcategory: String? = null,
    val kind: TransactionKind,
    val amount: Money,
    val title: String,
    val notes: String = "",
    val tags: List<String> = emptyList(),
    val occurredAtEpochMs: Long,
    val isRecurring: Boolean = false,
    val duplicateFingerprint: String = "",
)

data class TransferRecord(
    val id: String,
    val fromAccountId: String,
    val fromAccountName: String,
    val toAccountId: String,
    val toAccountName: String,
    val amount: Money,
    val note: String,
    val occurredAtEpochMs: Long,
)

enum class TransactionSort(val label: String) {
    NEWEST_FIRST("Newest"),
    OLDEST_FIRST("Oldest"),
    HIGHEST_AMOUNT("Highest"),
    LOWEST_AMOUNT("Lowest"),
}

data class TransactionFilter(
    val query: String = "",
    val kind: TransactionKind? = null,
    val accountId: String? = null,
    val categoryId: String? = null,
)
