package com.pocketpilot.intelligence.ai

import com.pocketpilot.core.money.CurrencyCode
import com.pocketpilot.core.money.Money
import com.pocketpilot.domain.analytics.AnalyticsDateRange
import com.pocketpilot.domain.analytics.AnalyticsFilter
import com.pocketpilot.domain.budget.BudgetAlertLevel
import com.pocketpilot.domain.goals.GoalStatus
import kotlinx.datetime.Clock

object LocalAiEngine {

    val suggestedQuestions: List<String> = listOf(
        "How much did I spend this month?",
        "Where is most of my money going?",
        "How much did I save last month?",
        "Am I exceeding my food budget?",
        "Which subscriptions are costing me the most?",
        "Can I afford a ₹50,000 laptop?",
        "How much should I save each month to reach my goal?",
        "How much money do I have across my accounts?",
        "Why did my expenses increase?",
    )

    fun parseQuery(
        rawQuery: String,
        tools: ReadOnlyFinancialTools,
    ): ParsedAiQuery {
        val lower = rawQuery.trim().lowercase()
        val currency = tools.getCurrency()
        val dateRange = extractDateRange(lower)
        val amount = extractAmount(rawQuery, currency)
        val categoryHint = tools.getCategories()
            .firstOrNull { cat -> lower.contains(cat.name.lowercase().substringBefore(" ")) }
            ?.name
        val accountHint = tools.getAccounts()
            .firstOrNull { acc -> lower.contains(acc.name.lowercase()) }
            ?.name

        val intent = when {
            lower.isBlank() || lower.length < 4 -> AiIntent.AMBIGUOUS
            lower.contains("afford") || (amount != null && (lower.contains("buy") || lower.contains("laptop") || lower.contains("purchase"))) ->
                AiIntent.AFFORDABILITY_CHECK
            lower.contains("why") && (lower.contains("increase") || lower.contains("higher") || lower.contains("more")) ->
                AiIntent.EXPENSE_INCREASE_REASON
            lower.contains("subscription") || lower.contains("recurring") ->
                AiIntent.SUBSCRIPTION_COSTS
            lower.contains("budget") || lower.contains("exceed") || lower.contains("limit") ->
                AiIntent.BUDGET_STATUS
            lower.contains("goal") || (lower.contains("how much") && lower.contains("save") && lower.contains("reach")) ->
                AiIntent.GOAL_CONTRIBUTION_ADVICE
            lower.contains("account") || lower.contains("net worth") || lower.contains("balance") || lower.contains("how much money do i have") ->
                AiIntent.ACCOUNT_BALANCES
            lower.contains("save") || lower.contains("saving") ->
                AiIntent.SAVINGS_SUMMARY
            lower.contains("where") || lower.contains("biggest") || lower.contains("most of my money") || lower.contains("top categor") ->
                AiIntent.TOP_CATEGORIES
            lower.contains("spend") || lower.contains("spent") || lower.contains("expense") ->
                AiIntent.SPENDING_SUMMARY
            else -> AiIntent.AMBIGUOUS
        }

        return ParsedAiQuery(
            rawQuery = rawQuery,
            intent = intent,
            extractedAmount = amount,
            dateRange = dateRange,
            categoryHint = categoryHint,
            accountHint = accountHint,
        )
    }

    fun answer(
        rawQuery: String,
        tools: ReadOnlyFinancialTools,
        id: String = "ai-${Clock.System.now().toEpochMilliseconds()}",
    ): AiMessage {
        val parsed = parseQuery(rawQuery, tools)
        val nowMs = tools.getNowEpochMs()
        val currency = tools.getCurrency()

        val matchedCategoryId = parsed.categoryHint?.let { hint ->
            tools.getCategories().firstOrNull { it.name.equals(hint, ignoreCase = true) }?.id
        }
        val matchedAccountId = parsed.accountHint?.let { hint ->
            tools.getAccounts().firstOrNull { it.name.equals(hint, ignoreCase = true) }?.id
        }

        return when (parsed.intent) {
            AiIntent.SPENDING_SUMMARY -> {
                val report = tools.getAnalytics(
                    AnalyticsFilter(
                        dateRange = parsed.dateRange,
                        accountId = matchedAccountId,
                        categoryId = matchedCategoryId,
                        currency = currency,
                    ),
                )
                val text = if (report.totalExpenses.isZero) {
                    "You have no recorded expenses for ${parsed.dateRange.label.lowercase()}."
                } else {
                    "You spent ${report.totalExpenses.format()} during ${parsed.dateRange.label.lowercase()} " +
                        "against ${report.totalIncome.format()} in recorded income (internal transfers excluded)."
                }
                AiMessage(
                    id = id,
                    role = AiMessageRole.ASSISTANT,
                    text = text,
                    source = AiExecutionSource.LOCAL_DETERMINISTIC,
                    calculations = listOf(
                        AiCalculationStep("Period", parsed.dateRange.label),
                        AiCalculationStep("Total Expenses", report.totalExpenses.format()),
                        AiCalculationStep("Total Income", report.totalIncome.format()),
                        AiCalculationStep("Net Savings", report.netSavings.format()),
                    ),
                    followUpPrompts = listOf("Where is most of my money going?", "Why did my expenses increase?"),
                    createdAtEpochMs = nowMs,
                )
            }

            AiIntent.TOP_CATEGORIES -> {
                val report = tools.getAnalytics(AnalyticsFilter(dateRange = parsed.dateRange, currency = currency))
                if (report.categoryBreakdown.isEmpty()) {
                    insufficientData(id, nowMs, "No categorized expenses found for ${parsed.dateRange.label.lowercase()}.")
                } else {
                    val top = report.categoryBreakdown.take(3)
                    val summary = top.joinToString(", ") { "${it.categoryName} (${it.amount.format()}, ${it.sharePercent}%)" }
                    AiMessage(
                        id = id,
                        role = AiMessageRole.ASSISTANT,
                        text = "Your top spending categories in ${parsed.dateRange.label.lowercase()} are: $summary.",
                        source = AiExecutionSource.LOCAL_DETERMINISTIC,
                        calculations = top.map { AiCalculationStep(it.categoryName, "${it.amount.format()} (${it.sharePercent}%)") },
                        followUpPrompts = listOf("Am I exceeding my food budget?", "How much did I spend this month?"),
                        createdAtEpochMs = nowMs,
                    )
                }
            }

            AiIntent.SAVINGS_SUMMARY -> {
                val range = if (parsed.rawQuery.contains("last month", ignoreCase = true)) {
                    AnalyticsDateRange.LAST_MONTH
                } else {
                    parsed.dateRange
                }
                val report = tools.getAnalytics(AnalyticsFilter(dateRange = range, currency = currency))
                val text = if (report.totalIncome.isZero && report.totalExpenses.isZero) {
                    "There are no recorded transactions for ${range.label.lowercase()} to compute savings."
                } else {
                    "In ${range.label.lowercase()}, your net savings were ${report.netSavings.format()} " +
                        "(${report.savingsRatePercent}% savings rate)."
                }
                AiMessage(
                    id = id,
                    role = AiMessageRole.ASSISTANT,
                    text = text,
                    source = AiExecutionSource.LOCAL_DETERMINISTIC,
                    calculations = listOf(
                        AiCalculationStep("Income (${range.label})", report.totalIncome.format()),
                        AiCalculationStep("Expenses (${range.label})", report.totalExpenses.format()),
                        AiCalculationStep("Net Savings", report.netSavings.format()),
                        AiCalculationStep("Savings Rate", "${report.savingsRatePercent}%"),
                    ),
                    followUpPrompts = listOf("How much should I save each month to reach my goal?"),
                    createdAtEpochMs = nowMs,
                )
            }

            AiIntent.BUDGET_STATUS -> {
                val overview = tools.getBudgetOverview()
                val targetEval = parsed.categoryHint?.let { hint ->
                    overview.evaluations.firstOrNull {
                        it.definition.name.contains(hint, ignoreCase = true) ||
                            (it.definition.categoryName?.contains(hint, ignoreCase = true) == true)
                    }
                }
                if (overview.evaluations.isEmpty()) {
                    insufficientData(id, nowMs, "No budgets are configured yet. Create a budget in the Budgets tab first.")
                } else if (targetEval != null) {
                    val statusWord = when (targetEval.alertLevel) {
                        BudgetAlertLevel.EXCEEDED_100 -> "exceeded"
                        BudgetAlertLevel.WARNING_80 -> "nearing its limit (80%+)"
                        BudgetAlertLevel.OK -> "within limit"
                    }
                    AiMessage(
                        id = id,
                        role = AiMessageRole.ASSISTANT,
                        text = "Your ${targetEval.definition.name} budget is $statusWord at ${targetEval.utilizationPercent}% " +
                            "(${targetEval.spent.format()} of ${targetEval.effectiveLimit.format()}).",
                        source = AiExecutionSource.LOCAL_DETERMINISTIC,
                        calculations = listOf(
                            AiCalculationStep("Budget", targetEval.definition.name),
                            AiCalculationStep("Actual Spent", targetEval.spent.format()),
                            AiCalculationStep("Effective Limit", targetEval.effectiveLimit.format()),
                            AiCalculationStep("Remaining", targetEval.remaining.format()),
                        ),
                        followUpPrompts = listOf("Where is most of my money going?"),
                        createdAtEpochMs = nowMs,
                    )
                } else {
                    AiMessage(
                        id = id,
                        role = AiMessageRole.ASSISTANT,
                        text = "Overall budget utilization is ${overview.overallUtilizationBasisPoints / 100}% " +
                            "(${overview.totalSpent.format()} / ${overview.totalEffectiveLimit.format()}). " +
                            "${overview.exceededCount} exceeded, ${overview.warningCount} at 80%+ warning.",
                        source = AiExecutionSource.LOCAL_DETERMINISTIC,
                        calculations = overview.evaluations.map {
                            AiCalculationStep(it.definition.name, "${it.spent.format()} / ${it.effectiveLimit.format()} (${it.utilizationPercent}%)")
                        },
                        createdAtEpochMs = nowMs,
                    )
                }
            }

            AiIntent.SUBSCRIPTION_COSTS -> {
                val report = tools.getAnalytics(AnalyticsFilter(dateRange = AnalyticsDateRange.LAST_3_MONTHS, currency = currency))
                val subs = report.recurringExpenses
                if (subs.isEmpty()) {
                    insufficientData(id, nowMs, "No recurring expense patterns detected yet (requires 2+ transactions with the same merchant/title).")
                } else {
                    val top = subs.first()
                    AiMessage(
                        id = id,
                        role = AiMessageRole.ASSISTANT,
                        text = "Your highest detected recurring expense is '${top.title}' at ~${top.averageAmount.format()} (${top.occurrences} occurrences).",
                        source = AiExecutionSource.LOCAL_DETERMINISTIC,
                        calculations = subs.map { AiCalculationStep("${it.title} (${it.occurrences}x)", it.averageAmount.format()) },
                        createdAtEpochMs = nowMs,
                    )
                }
            }

            AiIntent.AFFORDABILITY_CHECK -> {
                val price = parsed.extractedAmount
                    ?: return AiMessage(
                        id = id,
                        role = AiMessageRole.ASSISTANT,
                        text = "Please specify the purchase amount (e.g., \"Can I afford a ₹50,000 laptop?\") so I can check affordability against your available balance.",
                        source = AiExecutionSource.LOCAL_DETERMINISTIC,
                        followUpPrompts = listOf("Can I afford a ₹50,000 laptop?"),
                        createdAtEpochMs = nowMs,
                    )
                val summary = tools.getAccountSummary()
                val remainingAfter = summary.availableBalance - price
                val reserveThreshold = Money.ofMajor(25_000, currency)
                val verdict = when {
                    remainingAfter.isNegative -> "Not currently affordable in cash (${remainingAfter.format()} shortfall)."
                    remainingAfter < reserveThreshold -> "Tight fit: purchasing now leaves ${remainingAfter.format()}, below a ₹25,000 safety buffer."
                    else -> "Affordable in cash: ${remainingAfter.format()} would remain in liquid accounts."
                }
                AiMessage(
                    id = id,
                    role = AiMessageRole.ASSISTANT,
                    text = "$verdict (Estimate based on current liquid balance; does not alter any account.)",
                    source = AiExecutionSource.LOCAL_DETERMINISTIC,
                    isEstimate = true,
                    calculations = listOf(
                        AiCalculationStep("Purchase Cost", price.format()),
                        AiCalculationStep("Available Liquid Balance", summary.availableBalance.format()),
                        AiCalculationStep("Projected Post-Purchase", remainingAfter.format()),
                    ),
                    followUpPrompts = listOf("How much money do I have across my accounts?"),
                    createdAtEpochMs = nowMs,
                )
            }

            AiIntent.GOAL_CONTRIBUTION_ADVICE -> {
                val activeGoals = tools.getGoalEvaluations().filter { it.goal.status == GoalStatus.ACTIVE }
                if (activeGoals.isEmpty()) {
                    insufficientData(id, nowMs, "No active savings goals found. Create a goal in Savings Goals to get monthly contribution estimates.")
                } else {
                    val primary = activeGoals.first()
                    val months = primary.estimatedMonthsRemaining
                    val paceText = if (months != null && months > 0) {
                        "At ${primary.actualMonthlyPace.format()}/mo, '${primary.goal.title}' reaches ${primary.goal.targetAmount.format()} in ~$months month(s)."
                    } else {
                        "Set a monthly contribution target for '${primary.goal.title}' (${primary.remainingAmount.format()} remaining)."
                    }
                    AiMessage(
                        id = id,
                        role = AiMessageRole.ASSISTANT,
                        text = paceText,
                        source = AiExecutionSource.LOCAL_DETERMINISTIC,
                        isEstimate = true,
                        calculations = activeGoals.map {
                            AiCalculationStep(it.goal.title, "${it.remainingAmount.format()} left • ${it.estimatedCompletionLabel}")
                        },
                        createdAtEpochMs = nowMs,
                    )
                }
            }

            AiIntent.ACCOUNT_BALANCES -> {
                val summary = tools.getAccountSummary()
                val accounts = tools.getAccounts().filter { !it.isArchived }
                AiMessage(
                    id = id,
                    role = AiMessageRole.ASSISTANT,
                    text = "Across ${accounts.size} active accounts, your total assets are ${summary.totalAssets.format()}, " +
                        "credit liabilities are ${summary.totalLiabilities.format()}, and net worth is ${summary.netWorth.format()}.",
                    source = AiExecutionSource.LOCAL_DETERMINISTIC,
                    calculations = accounts.map {
                        AiCalculationStep("${it.name} (${it.type.label})", it.currentBalance.format())
                    },
                    createdAtEpochMs = nowMs,
                )
            }

            AiIntent.EXPENSE_INCREASE_REASON -> {
                val thisMonth = tools.getAnalytics(AnalyticsFilter(dateRange = AnalyticsDateRange.THIS_MONTH, currency = currency))
                val lastMonth = tools.getAnalytics(AnalyticsFilter(dateRange = AnalyticsDateRange.LAST_MONTH, currency = currency))
                val delta = thisMonth.totalExpenses - lastMonth.totalExpenses
                val text = when {
                    lastMonth.totalExpenses.isZero ->
                        "No prior-month expenses recorded to compare against this month's ${thisMonth.totalExpenses.format()}."
                    delta.isPositive -> {
                        val topCat = thisMonth.categoryBreakdown.firstOrNull()
                        "Expenses are ${delta.format()} higher than last month (${lastMonth.totalExpenses.format()} → ${thisMonth.totalExpenses.format()}). " +
                            (topCat?.let { "Largest driver this month: ${it.categoryName} at ${it.amount.format()}." } ?: "")
                    }
                    else ->
                        "Expenses actually decreased by ${(-delta).format()} compared to last month (${lastMonth.totalExpenses.format()} → ${thisMonth.totalExpenses.format()})."
                }
                AiMessage(
                    id = id,
                    role = AiMessageRole.ASSISTANT,
                    text = text,
                    source = AiExecutionSource.LOCAL_DETERMINISTIC,
                    calculations = listOf(
                        AiCalculationStep("Last Month Expenses", lastMonth.totalExpenses.format()),
                        AiCalculationStep("This Month Expenses", thisMonth.totalExpenses.format()),
                        AiCalculationStep("Difference", delta.format(includeSign = true)),
                    ),
                    createdAtEpochMs = nowMs,
                )
            }

            AiIntent.AMBIGUOUS -> AiMessage(
                id = id,
                role = AiMessageRole.ASSISTANT,
                text = "Could you clarify what you'd like to check? I can calculate spending, savings, budgets, account balances, goal timelines, or purchase affordability from your local data.",
                source = AiExecutionSource.LOCAL_DETERMINISTIC,
                followUpPrompts = suggestedQuestions.take(4),
                createdAtEpochMs = nowMs,
            )
        }
    }

    private fun insufficientData(id: String, nowMs: Long, message: String): AiMessage = AiMessage(
        id = id,
        role = AiMessageRole.ASSISTANT,
        text = message,
        source = AiExecutionSource.LOCAL_DETERMINISTIC,
        followUpPrompts = listOf("How much money do I have across my accounts?"),
        createdAtEpochMs = nowMs,
    )

    private fun extractDateRange(lower: String): AnalyticsDateRange = when {
        lower.contains("this week") -> AnalyticsDateRange.THIS_WEEK
        lower.contains("last month") -> AnalyticsDateRange.LAST_MONTH
        lower.contains("3 month") -> AnalyticsDateRange.LAST_3_MONTHS
        lower.contains("6 month") -> AnalyticsDateRange.LAST_6_MONTHS
        lower.contains("this year") -> AnalyticsDateRange.THIS_YEAR
        else -> AnalyticsDateRange.THIS_MONTH
    }

    fun extractAmount(raw: String, currency: CurrencyCode): Money? {
        val regex = Regex("""[₹$€£¥]?\s*(\d[\d,]*(?:\.\d{1,2})?)""")
        val match = regex.find(raw) ?: return null
        val numeric = match.groupValues[1].replace(",", "")
        return runCatching { Money.parse(numeric, currency) }.getOrNull()
    }
}
