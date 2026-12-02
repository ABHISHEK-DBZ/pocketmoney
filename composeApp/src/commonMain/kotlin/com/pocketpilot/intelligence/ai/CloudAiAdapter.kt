package com.pocketpilot.intelligence.ai

import com.pocketpilot.core.money.Money
import com.pocketpilot.domain.analytics.AnalyticsDateRange
import com.pocketpilot.domain.analytics.AnalyticsFilter

/**
 * Minimized, sensitive-data-redacted context for optional Cloud AI providers.
 * Never contains account IDs, raw transactions, passwords, tokens, API keys, or bank credentials.
 */
data class RedactedAiContext(
    val currencyCode: String,
    val savingsRatePercent: Int,
    val netWorthDisplay: String,
    val monthlyExpenseDisplay: String,
    val topCategories: List<String>,
    val budgetAlertCount: Int,
)

object SensitiveDataRedactor {

    private val secretPatterns = listOf(
        Regex("""(?i)(api[_-]?key|token|password|pin|otp|secret)\s*[:=]\s*\S+"""),
        Regex("""\b\d{12,16}\b"""), // Card/account-like digit sequences
    )

    fun redactPrompt(rawPrompt: String): String {
        var sanitized = rawPrompt
        for (pattern in secretPatterns) {
            sanitized = pattern.replace(sanitized, "[REDACTED]")
        }
        return sanitized
    }

    fun buildRedactedContext(
        tools: ReadOnlyFinancialTools,
        redactExactAmounts: Boolean,
    ): RedactedAiContext {
        val summary = tools.getAccountSummary()
        val analytics = tools.getAnalytics(AnalyticsFilter(dateRange = AnalyticsDateRange.THIS_MONTH, currency = tools.getCurrency()))
        val budgets = tools.getBudgetOverview()

        fun formatOrBand(money: Money): String =
            if (redactExactAmounts) money.format(masked = true) else money.format()

        return RedactedAiContext(
            currencyCode = tools.getCurrency().code,
            savingsRatePercent = analytics.savingsRatePercent,
            netWorthDisplay = formatOrBand(summary.netWorth),
            monthlyExpenseDisplay = formatOrBand(analytics.totalExpenses),
            topCategories = analytics.categoryBreakdown.take(3).map { "${it.categoryName} (${it.sharePercent}%)" },
            budgetAlertCount = budgets.warningCount + budgets.exceededCount,
        )
    }
}

interface CloudAiProvider {
    val providerName: String
    val modelName: String
    suspend fun generateExplanation(
        sanitizedQuestion: String,
        redactedContext: RedactedAiContext,
        localBaselineAnswer: String,
    ): String
}

class UnconfiguredCloudAiProvider : CloudAiProvider {
    override val providerName: String = "Backend Proxy (Unconfigured)"
    override val modelName: String = "None"

    override suspend fun generateExplanation(
        sanitizedQuestion: String,
        redactedContext: RedactedAiContext,
        localBaselineAnswer: String,
    ): String {
        throw IllegalStateException("No backend AI proxy configured; using offline deterministic engine.")
    }
}

/**
 * Enforces explicit user consent, redacts sensitive data, and always falls back to LocalAiEngine.
 */
class HybridAiOrchestrator(
    private val cloudProvider: CloudAiProvider = UnconfiguredCloudAiProvider(),
) {
    suspend fun ask(
        rawQuery: String,
        consent: AiConsentSettings,
        tools: ReadOnlyFinancialTools,
    ): AiMessage {
        // Always compute deterministic local answer first (exact integer math, zero network)
        val localAnswer = LocalAiEngine.answer(rawQuery, tools)

        if (!consent.cloudAiEnabled) {
            return localAnswer
        }

        return try {
            val sanitizedQuery = SensitiveDataRedactor.redactPrompt(rawQuery)
            val redactedContext = SensitiveDataRedactor.buildRedactedContext(
                tools = tools,
                redactExactAmounts = consent.redactSensitiveAmounts,
            )
            val cloudText = cloudProvider.generateExplanation(
                sanitizedQuestion = sanitizedQuery,
                redactedContext = redactedContext,
                localBaselineAnswer = localAnswer.text,
            ).trim()

            if (cloudText.isEmpty()) {
                localAnswer.copy(source = AiExecutionSource.LOCAL_FALLBACK)
            } else {
                localAnswer.copy(
                    text = cloudText,
                    source = AiExecutionSource.CLOUD_ENHANCED,
                )
            }
        } catch (_: Throwable) {
            localAnswer.copy(source = AiExecutionSource.LOCAL_FALLBACK)
        }
    }
}
