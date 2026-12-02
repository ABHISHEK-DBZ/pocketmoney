package com.pocketpilot.intelligence.ai

import com.pocketpilot.core.money.Money
import com.pocketpilot.domain.analytics.AnalyticsDateRange
import kotlinx.serialization.Serializable

enum class AiIntent {
    SPENDING_SUMMARY,
    TOP_CATEGORIES,
    SAVINGS_SUMMARY,
    BUDGET_STATUS,
    SUBSCRIPTION_COSTS,
    AFFORDABILITY_CHECK,
    GOAL_CONTRIBUTION_ADVICE,
    ACCOUNT_BALANCES,
    EXPENSE_INCREASE_REASON,
    AMBIGUOUS,
}

enum class AiMessageRole {
    USER,
    ASSISTANT;

    companion object {
        fun fromString(raw: String): AiMessageRole =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: ASSISTANT
    }
}

enum class AiExecutionSource(val label: String) {
    LOCAL_DETERMINISTIC("Local Offline AI"),
    CLOUD_ENHANCED("Cloud AI (Consented)"),
    LOCAL_FALLBACK("Local Fallback"),
}

@Serializable
data class AiCalculationStep(
    val label: String,
    val value: String,
)

@Serializable
data class AiExplanationPayload(
    val source: String,
    val isEstimate: Boolean = false,
    val steps: List<AiCalculationStep> = emptyList(),
    val followUps: List<String> = emptyList(),
)

data class AiMessage(
    val id: String,
    val role: AiMessageRole,
    val text: String,
    val source: AiExecutionSource = AiExecutionSource.LOCAL_DETERMINISTIC,
    val calculations: List<AiCalculationStep> = emptyList(),
    val followUpPrompts: List<String> = emptyList(),
    val isEstimate: Boolean = false,
    val createdAtEpochMs: Long = 0L,
)

data class AiConsentSettings(
    val cloudAiEnabled: Boolean = false,
    val redactSensitiveAmounts: Boolean = true,
    val policyVersion: String = "1.0",
    val syncConsentEnabled: Boolean = false,
    val providerName: String = "Backend Proxy (Unconfigured)",
    val modelName: String = "Local Deterministic",
    val updatedAtEpochMs: Long = 0L,
)

data class ParsedAiQuery(
    val rawQuery: String,
    val intent: AiIntent,
    val extractedAmount: Money? = null,
    val dateRange: AnalyticsDateRange = AnalyticsDateRange.THIS_MONTH,
    val categoryHint: String? = null,
    val accountHint: String? = null,
)
