package com.pocketpilot.intelligence.ai

import com.pocketpilot.core.money.CurrencyCode
import com.pocketpilot.core.money.Money
import com.pocketpilot.domain.budget.BudgetDefinition
import com.pocketpilot.domain.budget.BudgetPeriod
import com.pocketpilot.domain.model.AccountSummary
import com.pocketpilot.domain.model.AccountType
import com.pocketpilot.domain.model.Category
import com.pocketpilot.domain.model.FinancialAccount
import com.pocketpilot.domain.model.TransactionItem
import com.pocketpilot.domain.model.TransactionKind
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class HybridAiEngineTest {

    private fun epochMs(year: Int, month: Int, day: Int): Long =
        LocalDate(year, month, day).atStartOfDayIn(TimeZone.UTC).toEpochMilliseconds() + 43_200_000L

    private fun buildTools(nowMs: Long = epochMs(2026, 12, 10)): SnapshotReadOnlyFinancialTools {
        val inr = CurrencyCode.INR
        val acc = FinancialAccount("acc-1", "Primary Savings", AccountType.SAVINGS, Money.ofMajor(120_000, inr), Money.ofMajor(100_000, inr))
        val cats = listOf(
            Category("cat-food", "Food & Dining", null, TransactionKind.EXPENSE, 0xFF10B981),
            Category("cat-salary", "Salary", null, TransactionKind.INCOME, 0xFF34D399),
        )
        val txs = listOf(
            TransactionItem("t1", "acc-1", "Primary Savings", "cat-salary", "Salary", 0xFF34D399, null, TransactionKind.INCOME, Money.ofMajor(80_000, inr), "Salary", occurredAtEpochMs = epochMs(2026, 12, 1)),
            TransactionItem("t2", "acc-1", "Primary Savings", "cat-food", "Food & Dining", 0xFF10B981, null, TransactionKind.EXPENSE, Money.ofMajor(11_000, inr), "Groceries", occurredAtEpochMs = epochMs(2026, 12, 5)),
            TransactionItem("t3", "acc-1", "Primary Savings", "cat-food", "Food & Dining", 0xFF10B981, null, TransactionKind.EXPENSE, Money.ofMajor(6_000, inr), "Groceries", occurredAtEpochMs = epochMs(2026, 11, 15)),
        )
        val budgets = listOf(
            BudgetDefinition("b1", "Food & Dining", "cat-food", "Food & Dining", null, BudgetPeriod.MONTHLY, Money.ofMajor(10_000, inr), false, nowMs),
        )
        val summary = AccountSummary(inr, Money.ofMajor(120_000, inr), Money.zero(inr), Money.ofMajor(120_000, inr), Money.ofMajor(120_000, inr))
        return SnapshotReadOnlyFinancialTools(inr, nowMs, summary, listOf(acc), cats, txs, budgets, emptyList(), emptyList())
    }

    @Test
    fun localAiClassifiesIntentsExtractsEntitiesAndComputesExactAnswers() {
        val tools = buildTools()

        val spend = LocalAiEngine.answer("How much did I spend this month?", tools)
        assertTrue(spend.text.contains("₹11,000.00"))
        assertEquals(AiExecutionSource.LOCAL_DETERMINISTIC, spend.source)

        val budget = LocalAiEngine.answer("Am I exceeding my food budget?", tools)
        assertTrue(budget.text.contains("exceeded", ignoreCase = true))

        val afford = LocalAiEngine.answer("Can I afford a ₹50,000 laptop?", tools)
        assertTrue(afford.isEstimate)
        assertTrue(afford.text.contains("₹70,000.00"))

        val ambiguous = LocalAiEngine.answer("hmm", tools)
        assertTrue(ambiguous.text.contains("clarify", ignoreCase = true))
    }

    @Test
    fun cloudConsentIsEnforcedAndFailuresFallBackToLocalEngine() = runTest {
        val tools = buildTools()
        var cloudCalled = false
        val failingCloud = object : CloudAiProvider {
            override val providerName = "MockProxy"
            override val modelName = "MockModel"
            override suspend fun generateExplanation(sanitizedQuestion: String, redactedContext: RedactedAiContext, localBaselineAnswer: String): String {
                cloudCalled = true
                throw RuntimeException("Network timeout")
            }
        }

        val orchestrator = HybridAiOrchestrator(failingCloud)

        // With consent disabled, cloud provider must NEVER be called
        val offlineRes = orchestrator.ask("How much did I spend this month?", AiConsentSettings(cloudAiEnabled = false), tools)
        assertFalse(cloudCalled)
        assertEquals(AiExecutionSource.LOCAL_DETERMINISTIC, offlineRes.source)

        // With consent enabled and cloud failing, must fall back cleanly to local answer
        val fallbackRes = orchestrator.ask("How much did I spend this month?", AiConsentSettings(cloudAiEnabled = true), tools)
        assertTrue(cloudCalled)
        assertEquals(AiExecutionSource.LOCAL_FALLBACK, fallbackRes.source)
        assertTrue(fallbackRes.text.contains("₹11,000.00"))
    }

    @Test
    fun sensitiveDataRedactorStripsSecretsAndMasksAmounts() {
        val tools = buildTools()
        val sanitized = SensitiveDataRedactor.redactPrompt("api_key=sk-1234567890 check card 4111222233334444")
        assertFalse(sanitized.contains("sk-1234567890"))
        assertFalse(sanitized.contains("4111222233334444"))
        assertTrue(sanitized.contains("[REDACTED]"))

        val ctx = SensitiveDataRedactor.buildRedactedContext(tools, redactExactAmounts = true)
        assertTrue(ctx.netWorthDisplay.contains("••••••"))
        assertTrue(ctx.monthlyExpenseDisplay.contains("••••••"))
    }
}
