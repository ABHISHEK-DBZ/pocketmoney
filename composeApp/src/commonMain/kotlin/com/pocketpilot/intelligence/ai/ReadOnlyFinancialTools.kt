package com.pocketpilot.intelligence.ai

import com.pocketpilot.core.money.CurrencyCode
import com.pocketpilot.domain.analytics.AnalyticsEngine
import com.pocketpilot.domain.analytics.AnalyticsFilter
import com.pocketpilot.domain.analytics.AnalyticsReport
import com.pocketpilot.domain.budget.BudgetDefinition
import com.pocketpilot.domain.budget.BudgetEngine
import com.pocketpilot.domain.budget.BudgetOverview
import com.pocketpilot.domain.goals.GoalContribution
import com.pocketpilot.domain.goals.GoalEvaluation
import com.pocketpilot.domain.goals.SavingsGoal
import com.pocketpilot.domain.goals.SavingsGoalEngine
import com.pocketpilot.domain.model.AccountSummary
import com.pocketpilot.domain.model.Category
import com.pocketpilot.domain.model.FinancialAccount
import com.pocketpilot.domain.model.TransactionItem

/**
 * Strict read-only snapshot passed to the AI engine.
 * Contains zero mutation methods so the AI can never alter balances, transactions, budgets, or goals.
 */
interface ReadOnlyFinancialTools {
    fun getCurrency(): CurrencyCode
    fun getNowEpochMs(): Long
    fun getAccountSummary(): AccountSummary
    fun getAccounts(): List<FinancialAccount>
    fun getCategories(): List<Category>
    fun getTransactions(): List<TransactionItem>
    fun getAnalytics(filter: AnalyticsFilter): AnalyticsReport
    fun getBudgetOverview(): BudgetOverview
    fun getGoalEvaluations(): List<GoalEvaluation>
}

class SnapshotReadOnlyFinancialTools(
    private val currency: CurrencyCode,
    private val nowEpochMs: Long,
    private val accountSummary: AccountSummary,
    private val accounts: List<FinancialAccount>,
    private val categories: List<Category>,
    private val transactions: List<TransactionItem>,
    private val budgets: List<BudgetDefinition>,
    private val goals: List<SavingsGoal>,
    private val goalContributions: List<GoalContribution>,
) : ReadOnlyFinancialTools {

    override fun getCurrency(): CurrencyCode = currency
    override fun getNowEpochMs(): Long = nowEpochMs
    override fun getAccountSummary(): AccountSummary = accountSummary
    override fun getAccounts(): List<FinancialAccount> = accounts
    override fun getCategories(): List<Category> = categories
    override fun getTransactions(): List<TransactionItem> = transactions

    override fun getAnalytics(filter: AnalyticsFilter): AnalyticsReport =
        AnalyticsEngine.analyze(
            transactions = transactions,
            budgetEvaluations = getBudgetOverview().evaluations,
            filter = filter,
            nowEpochMs = nowEpochMs,
        )

    override fun getBudgetOverview(): BudgetOverview =
        BudgetEngine.evaluateAll(
            budgets = budgets,
            transactions = transactions,
            nowEpochMs = nowEpochMs,
            currency = currency,
        )

    override fun getGoalEvaluations(): List<GoalEvaluation> =
        goals.map { SavingsGoalEngine.evaluate(it, goalContributions, nowEpochMs) }
}
