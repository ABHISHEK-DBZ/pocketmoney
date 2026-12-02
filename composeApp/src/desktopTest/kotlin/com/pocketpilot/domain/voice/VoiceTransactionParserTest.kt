package com.pocketpilot.domain.voice

import com.pocketpilot.core.money.CurrencyCode
import com.pocketpilot.core.money.Money
import com.pocketpilot.domain.model.AccountType
import com.pocketpilot.domain.model.Category
import com.pocketpilot.domain.model.FinancialAccount
import com.pocketpilot.domain.model.TransactionKind
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class VoiceTransactionParserTest {

    private val nowMs = 1_700_000_000_000L
    private val accounts = listOf(
        FinancialAccount("acc-sav", "Primary Savings", AccountType.SAVINGS, Money.ofMajor(50_000, CurrencyCode.INR), Money.ofMajor(50_000, CurrencyCode.INR)),
        FinancialAccount("acc-cc", "HDFC Credit Card", AccountType.CREDIT, Money.ofMajor(5_000, CurrencyCode.INR), Money.ofMajor(5_000, CurrencyCode.INR)),
    )
    private val categories = listOf(
        Category("cat-food", "Food & Dining", null, TransactionKind.EXPENSE, 0xFF10B981),
        Category("cat-trans", "Transport", null, TransactionKind.EXPENSE, 0xFFFBBF24),
        Category("cat-util", "Utilities", null, TransactionKind.EXPENSE, 0xFFFB7185),
        Category("cat-sal", "Salary & Retainers", null, TransactionKind.INCOME, 0xFF34D399),
        Category("cat-free", "Freelance Income", null, TransactionKind.INCOME, 0xFF10B981),
    )

    @Test
    fun parsesNaturalLanguageExpenseAndIncomeExamples() {
        val food = VoiceTransactionParser.parse("Spent 250 rupees on food today.", CurrencyCode.INR, accounts, categories, nowMs)
        assertEquals(TransactionKind.EXPENSE, food.kind)
        assertEquals(Money.ofMajor(250, CurrencyCode.INR), food.amount)
        assertEquals("cat-food", food.categoryId)
        assertTrue(food.isReadyToConfirm)

        val salary = VoiceTransactionParser.parse("Received 15,000 rupees salary yesterday.", CurrencyCode.INR, accounts, categories, nowMs)
        assertEquals(TransactionKind.INCOME, salary.kind)
        assertEquals(Money.ofMajor(15_000, CurrencyCode.INR), salary.amount)
        assertEquals("cat-sal", salary.categoryId)
        assertEquals(nowMs - 86_400_000L, salary.occurredAtEpochMs)

        val credit = VoiceTransactionParser.parse("Bought groceries for 1,200 rupees using HDFC credit card.", CurrencyCode.INR, accounts, categories, nowMs)
        assertEquals(Money.ofMajor(1_200, CurrencyCode.INR), credit.amount)
        assertEquals("acc-cc", credit.accountId)
    }

    @Test
    fun missingAmountRequiresClarificationAndCannotConfirm() {
        val missing = VoiceTransactionParser.parse("Paid for electricity today", CurrencyCode.INR, accounts, categories, nowMs)
        assertNull(missing.amount)
        assertNotNull(missing.clarificationNeeded)
        assertFalse(missing.isReadyToConfirm)
    }
}
