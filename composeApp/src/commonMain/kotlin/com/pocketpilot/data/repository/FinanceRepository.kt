package com.pocketpilot.data.repository

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import com.pocketpilot.core.money.CurrencyCode
import com.pocketpilot.core.money.Money
import com.pocketpilot.core.money.sumOrZero
import com.pocketpilot.data.db.PocketPilotDatabase
import com.pocketpilot.domain.bills.BillFrequency
import com.pocketpilot.domain.bills.BillItem
import com.pocketpilot.domain.bills.BillPaymentRecord
import com.pocketpilot.domain.bills.BillType
import com.pocketpilot.domain.bills.BillsSubscriptionsEngine
import com.pocketpilot.domain.bills.SubscriptionCycle
import com.pocketpilot.domain.bills.SubscriptionItem
import com.pocketpilot.domain.bills.SubscriptionStatus
import com.pocketpilot.domain.budget.BudgetDefinition
import com.pocketpilot.domain.budget.BudgetPeriod
import com.pocketpilot.domain.goals.ContributionFrequency
import com.pocketpilot.domain.goals.GoalContribution
import com.pocketpilot.domain.goals.GoalPriority
import com.pocketpilot.domain.goals.GoalStatus
import com.pocketpilot.domain.goals.GoalTemplate
import com.pocketpilot.domain.goals.SavingsGoal
import com.pocketpilot.domain.security.BackupRestorePreview
import com.pocketpilot.domain.security.EncryptedBackupEngine
import com.pocketpilot.domain.security.PinHasher
import com.pocketpilot.domain.sync.ConflictResolution
import com.pocketpilot.domain.sync.SyncBatchResult
import com.pocketpilot.domain.sync.SyncConflictItem
import com.pocketpilot.domain.sync.SyncCoordinator
import com.pocketpilot.domain.sync.SyncEntityType
import com.pocketpilot.domain.sync.SyncOpStatus
import com.pocketpilot.domain.sync.SyncOpType
import com.pocketpilot.domain.sync.SyncOperationItem
import com.pocketpilot.intelligence.ai.AiCalculationStep
import com.pocketpilot.intelligence.ai.AiConsentSettings
import com.pocketpilot.intelligence.ai.AiExecutionSource
import com.pocketpilot.intelligence.ai.AiExplanationPayload
import com.pocketpilot.intelligence.ai.AiMessage
import com.pocketpilot.intelligence.ai.AiMessageRole
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import com.pocketpilot.domain.model.AccountSummary
import com.pocketpilot.domain.model.AccountType
import com.pocketpilot.domain.model.Category
import com.pocketpilot.domain.model.FinancialAccount
import com.pocketpilot.domain.model.TransactionFilter
import com.pocketpilot.domain.model.TransactionItem
import com.pocketpilot.domain.model.TransactionKind
import com.pocketpilot.domain.model.TransactionSort
import com.pocketpilot.domain.model.TransferRecord
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.datetime.Clock

interface FinanceRepository {
    fun observeAccounts(includeArchived: Boolean = false): Flow<List<FinancialAccount>>
    fun observeAccountSummary(currency: CurrencyCode): Flow<AccountSummary>
    fun observeCategories(): Flow<List<Category>>
    fun observeTransactions(
        filter: TransactionFilter = TransactionFilter(),
        sort: TransactionSort = TransactionSort.NEWEST_FIRST,
    ): Flow<List<TransactionItem>>
    fun observeTransfers(): Flow<List<TransferRecord>>
    fun observeBudgets(): Flow<List<BudgetDefinition>>

    suspend fun createBudget(
        name: String,
        categoryId: String?,
        period: BudgetPeriod,
        limit: Money,
        rolloverEnabled: Boolean,
    ): BudgetDefinition

    suspend fun updateBudget(
        budgetId: String,
        name: String,
        categoryId: String?,
        period: BudgetPeriod,
        limit: Money,
        rolloverEnabled: Boolean,
    )

    suspend fun deleteBudget(budgetId: String)

    fun observeSavingsGoals(includeArchived: Boolean = false): Flow<List<SavingsGoal>>
    fun observeAllGoalContributions(): Flow<List<GoalContribution>>

    suspend fun createSavingsGoal(
        title: String,
        description: String,
        template: GoalTemplate,
        targetAmount: Money,
        initialSavedAmount: Money = Money.zero(targetAmount.currency),
        targetDateEpochMs: Long? = null,
        contributionFrequency: ContributionFrequency = ContributionFrequency.MONTHLY,
        plannedContribution: Money = Money.zero(targetAmount.currency),
        priority: GoalPriority = GoalPriority.MEDIUM,
    ): SavingsGoal

    suspend fun updateSavingsGoal(
        goalId: String,
        title: String,
        description: String,
        template: GoalTemplate,
        targetAmount: Money,
        targetDateEpochMs: Long?,
        contributionFrequency: ContributionFrequency,
        plannedContribution: Money,
        priority: GoalPriority,
        status: GoalStatus,
    )

    suspend fun setGoalStatus(goalId: String, status: GoalStatus)
    suspend fun deleteSavingsGoal(goalId: String)

    suspend fun addGoalContribution(
        goalId: String,
        accountId: String,
        amount: Money,
        note: String = "",
        contributedAtEpochMs: Long = Clock.System.now().toEpochMilliseconds(),
    ): GoalContribution

    suspend fun removeGoalContribution(contributionId: String)

    fun observeAIConsent(): Flow<AiConsentSettings>
    suspend fun updateAIConsent(cloudAiEnabled: Boolean, redactSensitiveAmounts: Boolean)
    suspend fun updateExtendedConsent(
        cloudAiEnabled: Boolean,
        redactSensitiveAmounts: Boolean,
        syncConsentEnabled: Boolean,
        policyVersion: String = "1.0",
    )
    fun observeAIConversations(): Flow<List<AiMessage>>
    suspend fun saveAIMessage(message: AiMessage)
    suspend fun clearAIConversations()

    fun observeSecuritySettings(): Flow<SecuritySettingsState>
    suspend fun setAppLockPin(pin: String, timeoutMinutes: Int = 5)
    suspend fun disableAppLock()
    suspend fun setBiometricEnabled(enabled: Boolean)
    suspend fun setInactivityTimeoutMinutes(minutes: Int)

    fun observeSyncOperations(): Flow<List<SyncOperationItem>>
    fun observeSyncConflicts(): Flow<List<SyncConflictItem>>
    suspend fun runSyncNow(): SyncBatchResult
    suspend fun resolveSyncConflict(conflictId: String, resolution: ConflictResolution)

    suspend fun createEncryptedBackup(passphrase: String): String
    fun previewEncryptedBackup(envelopeJson: String, passphrase: String): BackupRestorePreview
    suspend fun restoreEncryptedBackup(preview: BackupRestorePreview)
    suspend fun exportAllDataJson(): String
    suspend fun deleteAllUserData()

    fun observeBills(includeArchived: Boolean = false): Flow<List<BillItem>>
    fun observeBillPayments(): Flow<List<BillPaymentRecord>>
    suspend fun createBill(
        title: String,
        billType: BillType,
        amount: Money,
        dueAtEpochMs: Long,
        frequency: BillFrequency,
        accountId: String?,
        providerReference: String = "",
        reminderEnabled: Boolean = true,
        reminderLeadDays: Int = 3,
    ): BillItem

    suspend fun updateBill(
        billId: String,
        title: String,
        billType: BillType,
        amount: Money,
        dueAtEpochMs: Long,
        frequency: BillFrequency,
        accountId: String?,
        providerReference: String,
        reminderEnabled: Boolean,
        reminderLeadDays: Int,
        isArchived: Boolean,
        isPaid: Boolean,
    )

    suspend fun setBillArchived(billId: String, archived: Boolean)
    suspend fun deleteBill(billId: String)

    suspend fun recordBillPayment(
        billId: String,
        payingAccountId: String,
        amount: Money,
        paidAtEpochMs: Long = Clock.System.now().toEpochMilliseconds(),
        note: String = "",
    ): BillPaymentRecord

    fun observeSubscriptions(): Flow<List<SubscriptionItem>>
    suspend fun createSubscription(
        name: String,
        provider: String,
        categoryId: String?,
        amount: Money,
        cycle: SubscriptionCycle,
        nextBillingEpochMs: Long,
        trialEndEpochMs: Long? = null,
        reminderEnabled: Boolean = true,
        reminderLeadDays: Int = 3,
    ): SubscriptionItem

    suspend fun updateSubscription(
        subscriptionId: String,
        name: String,
        provider: String,
        categoryId: String?,
        amount: Money,
        cycle: SubscriptionCycle,
        nextBillingEpochMs: Long,
        trialEndEpochMs: Long?,
        status: SubscriptionStatus,
        reminderEnabled: Boolean,
        reminderLeadDays: Int,
    )

    suspend fun deleteSubscription(subscriptionId: String)

    suspend fun seedStarterDataIfEmpty()

    suspend fun createAccount(
        name: String,
        type: AccountType,
        openingBalance: Money,
        creditLimit: Money? = null,
    ): FinancialAccount

    suspend fun updateAccount(
        accountId: String,
        name: String,
        type: AccountType,
        creditLimit: Money? = null,
    )

    suspend fun setAccountArchived(accountId: String, archived: Boolean)

    suspend fun createTransfer(
        fromAccountId: String,
        toAccountId: String,
        amount: Money,
        note: String = "",
        occurredAtEpochMs: Long = Clock.System.now().toEpochMilliseconds(),
    ): TransferRecord

    suspend fun createCustomCategory(
        name: String,
        kind: TransactionKind,
        colorHex: Long = 0xFF38BDF8,
    ): Category

    suspend fun addTransaction(
        accountId: String,
        categoryId: String,
        subcategory: String? = null,
        kind: TransactionKind,
        amount: Money,
        title: String,
        notes: String = "",
        tags: List<String> = emptyList(),
        occurredAtEpochMs: Long = Clock.System.now().toEpochMilliseconds(),
        isRecurring: Boolean = false,
    ): TransactionItem

    suspend fun updateTransaction(
        transactionId: String,
        accountId: String,
        categoryId: String,
        subcategory: String? = null,
        kind: TransactionKind,
        amount: Money,
        title: String,
        notes: String = "",
        tags: List<String> = emptyList(),
        occurredAtEpochMs: Long,
    )

    suspend fun deleteTransaction(transactionId: String)

    suspend fun findPotentialDuplicates(
        accountId: String,
        kind: TransactionKind,
        amount: Money,
        title: String,
        occurredAtEpochMs: Long,
    ): List<TransactionItem>

    fun exportTransactionsCsv(transactions: List<TransactionItem>): String
}

data class SecuritySettingsState(
    val appLockEnabled: Boolean = false,
    val pinSalt: String = "",
    val pinHash: String = "",
    val biometricEnabled: Boolean = false,
    val inactivityTimeoutMinutes: Int = 5,
    val lastSyncEpochMs: Long? = null,
    val updatedAtEpochMs: Long = 0L,
)

class SqlDelightFinanceRepository(
    private val db: PocketPilotDatabase,
    private val syncCoordinator: SyncCoordinator = SyncCoordinator(db),
) : FinanceRepository {

    private var idCounter: Long = 0L

    private fun nextId(prefix: String): String {
        idCounter += 1L
        return "$prefix-${Clock.System.now().toEpochMilliseconds()}-$idCounter"
    }

    override fun observeAccounts(includeArchived: Boolean): Flow<List<FinancialAccount>> =
        db.pocketPilotQueries.selectAllAccounts()
            .asFlow()
            .mapToList(Dispatchers.Default)
            .map { rows ->
                rows.filter { includeArchived || it.is_archived == 0L }
                    .map { row ->
                        val currency = CurrencyCode.fromCode(row.currency_code)
                        FinancialAccount(
                            id = row.id,
                            name = row.name,
                            type = AccountType.fromString(row.account_type),
                            currentBalance = Money(row.current_balance_minor, currency),
                            openingBalance = Money(row.opening_balance_minor, currency),
                            creditLimit = row.credit_limit_minor?.let { Money(it, currency) },
                            isArchived = row.is_archived != 0L,
                            createdAtEpochMs = row.created_at_epoch_ms,
                            updatedAtEpochMs = row.updated_at_epoch_ms,
                        )
                    }
            }

    override fun observeAccountSummary(currency: CurrencyCode): Flow<AccountSummary> =
        observeAccounts(includeArchived = false).map { accounts ->
            val matching = accounts.filter { it.currentBalance.currency == currency }
            val assets = matching.filter { !it.isLiability }.map { it.currentBalance }.sumOrZero(currency)
            val liabilities = matching.filter { it.isLiability }.map { it.currentBalance }.sumOrZero(currency)
            AccountSummary(
                currency = currency,
                totalAssets = assets,
                totalLiabilities = liabilities,
                availableBalance = assets,
                netWorth = assets - liabilities,
            )
        }

    override fun observeCategories(): Flow<List<Category>> =
        db.pocketPilotQueries.selectAllCategories()
            .asFlow()
            .mapToList(Dispatchers.Default)
            .map { rows ->
                rows.map { row ->
                    Category(
                        id = row.id,
                        name = row.name,
                        parentId = row.parent_id,
                        kind = TransactionKind.fromString(row.kind),
                        colorHex = row.color_hex,
                        isCustom = row.is_custom != 0L,
                    )
                }
            }

    override fun observeTransactions(
        filter: TransactionFilter,
        sort: TransactionSort,
    ): Flow<List<TransactionItem>> =
        db.pocketPilotQueries.selectAllTransactions()
            .asFlow()
            .mapToList(Dispatchers.Default)
            .map { rows ->
                val mapped = rows.map { row ->
                    val currency = CurrencyCode.fromCode(row.currency_code)
                    TransactionItem(
                        id = row.id,
                        accountId = row.account_id,
                        accountName = row.account_name,
                        categoryId = row.category_id,
                        categoryName = row.category_name,
                        categoryColorHex = row.category_color_hex,
                        subcategory = row.subcategory,
                        kind = TransactionKind.fromString(row.kind),
                        amount = Money(row.amount_minor, currency),
                        title = row.title,
                        notes = row.notes,
                        tags = row.tags_csv.split(',').map { it.trim() }.filter { it.isNotEmpty() },
                        occurredAtEpochMs = row.occurred_at_epoch_ms,
                        isRecurring = row.recurring_rule_id != null,
                        duplicateFingerprint = row.duplicate_fingerprint,
                    )
                }.filter { item ->
                    val matchesQuery = filter.query.isBlank() ||
                        item.title.contains(filter.query, ignoreCase = true) ||
                        item.categoryName.contains(filter.query, ignoreCase = true) ||
                        item.notes.contains(filter.query, ignoreCase = true) ||
                        item.tags.any { it.contains(filter.query, ignoreCase = true) }
                    val matchesKind = filter.kind == null || item.kind == filter.kind
                    val matchesAccount = filter.accountId == null || item.accountId == filter.accountId
                    val matchesCategory = filter.categoryId == null || item.categoryId == filter.categoryId
                    matchesQuery && matchesKind && matchesAccount && matchesCategory
                }

                when (sort) {
                    TransactionSort.NEWEST_FIRST -> mapped.sortedByDescending { it.occurredAtEpochMs }
                    TransactionSort.OLDEST_FIRST -> mapped.sortedBy { it.occurredAtEpochMs }
                    TransactionSort.HIGHEST_AMOUNT -> mapped.sortedByDescending { it.amount.minorUnits }
                    TransactionSort.LOWEST_AMOUNT -> mapped.sortedBy { it.amount.minorUnits }
                }
            }

    override fun observeTransfers(): Flow<List<TransferRecord>> =
        db.pocketPilotQueries.selectAllTransfers()
            .asFlow()
            .mapToList(Dispatchers.Default)
            .map { rows ->
                rows.map { row ->
                    val currency = CurrencyCode.fromCode(row.currency_code)
                    TransferRecord(
                        id = row.id,
                        fromAccountId = row.from_account_id,
                        fromAccountName = row.from_account_name,
                        toAccountId = row.to_account_id,
                        toAccountName = row.to_account_name,
                        amount = Money(row.amount_minor, currency),
                        note = row.note,
                        occurredAtEpochMs = row.occurred_at_epoch_ms,
                    )
                }
            }

    override fun observeBudgets(): Flow<List<BudgetDefinition>> =
        db.pocketPilotQueries.selectAllBudgets()
            .asFlow()
            .mapToList(Dispatchers.Default)
            .map { rows ->
                rows.map { row ->
                    val currency = CurrencyCode.fromCode(row.currency_code)
                    BudgetDefinition(
                        id = row.id,
                        name = row.name,
                        categoryId = row.category_id,
                        categoryName = row.category_name,
                        categoryColorHex = row.category_color_hex,
                        period = BudgetPeriod.fromString(row.period),
                        baseLimit = Money(row.limit_minor, currency),
                        rolloverEnabled = row.rollover_enabled != 0L,
                        createdAtEpochMs = row.created_at_epoch_ms,
                    )
                }
            }

    override suspend fun createBudget(
        name: String,
        categoryId: String?,
        period: BudgetPeriod,
        limit: Money,
        rolloverEnabled: Boolean,
    ): BudgetDefinition {
        val cleanName = name.trim()
        require(cleanName.isNotEmpty()) { "Budget name cannot be empty" }
        require(limit.isPositive) { "Budget limit must be positive" }
        val now = Clock.System.now().toEpochMilliseconds()
        val id = nextId("bdg")
        db.pocketPilotQueries.insertBudget(
            id = id,
            category_id = categoryId,
            name = cleanName,
            period = period.name,
            limit_minor = limit.minorUnits,
            currency_code = limit.currency.code,
            rollover_enabled = if (rolloverEnabled) 1L else 0L,
            created_at_epoch_ms = now,
        )
        val cat = categoryId?.let { db.pocketPilotQueries.selectCategoryById(it).executeAsOneOrNull() }
        return BudgetDefinition(
            id = id,
            name = cleanName,
            categoryId = categoryId,
            categoryName = cat?.name,
            categoryColorHex = cat?.color_hex,
            period = period,
            baseLimit = limit,
            rolloverEnabled = rolloverEnabled,
            createdAtEpochMs = now,
        )
    }

    override suspend fun updateBudget(
        budgetId: String,
        name: String,
        categoryId: String?,
        period: BudgetPeriod,
        limit: Money,
        rolloverEnabled: Boolean,
    ) {
        val cleanName = name.trim()
        require(cleanName.isNotEmpty()) { "Budget name cannot be empty" }
        require(limit.isPositive) { "Budget limit must be positive" }
        db.pocketPilotQueries.updateBudget(
            category_id = categoryId,
            name = cleanName,
            period = period.name,
            limit_minor = limit.minorUnits,
            currency_code = limit.currency.code,
            rollover_enabled = if (rolloverEnabled) 1L else 0L,
            id = budgetId,
        )
    }

    override suspend fun deleteBudget(budgetId: String) {
        db.pocketPilotQueries.deleteBudgetById(budgetId)
    }

    override fun observeSavingsGoals(includeArchived: Boolean): Flow<List<SavingsGoal>> =
        db.pocketPilotQueries.selectAllGoals()
            .asFlow()
            .mapToList(Dispatchers.Default)
            .map { rows ->
                rows.map { row ->
                    val currency = CurrencyCode.fromCode(row.currency_code)
                    SavingsGoal(
                        id = row.id,
                        title = row.title,
                        description = row.description,
                        template = GoalTemplate.fromString(row.template),
                        targetAmount = Money(row.target_minor, currency),
                        currentSavedAmount = Money(row.current_saved_minor, currency),
                        targetDateEpochMs = row.target_date_epoch_ms,
                        contributionFrequency = ContributionFrequency.fromString(row.contribution_frequency),
                        plannedContribution = Money(row.monthly_contribution_minor, currency),
                        priority = GoalPriority.fromRank(row.priority.toInt()),
                        status = GoalStatus.fromString(row.status),
                        createdAtEpochMs = row.created_at_epoch_ms,
                    )
                }.filter { includeArchived || it.status != GoalStatus.ARCHIVED }
            }

    override fun observeAllGoalContributions(): Flow<List<GoalContribution>> =
        db.pocketPilotQueries.selectAllGoalContributions()
            .asFlow()
            .mapToList(Dispatchers.Default)
            .map { rows ->
                rows.map { row ->
                    GoalContribution(
                        id = row.id,
                        goalId = row.goal_id,
                        accountId = row.account_id,
                        accountName = row.account_name,
                        amount = Money(row.amount_minor, CurrencyCode.fromCode(row.currency_code)),
                        note = row.note,
                        contributedAtEpochMs = row.contributed_at_epoch_ms,
                    )
                }
            }

    override suspend fun createSavingsGoal(
        title: String,
        description: String,
        template: GoalTemplate,
        targetAmount: Money,
        initialSavedAmount: Money,
        targetDateEpochMs: Long?,
        contributionFrequency: ContributionFrequency,
        plannedContribution: Money,
        priority: GoalPriority,
    ): SavingsGoal {
        val cleanTitle = title.trim()
        require(cleanTitle.isNotEmpty()) { "Goal title cannot be empty" }
        require(targetAmount.isPositive) { "Target amount must be positive" }
        require(!initialSavedAmount.isNegative) { "Initial saved amount cannot be negative" }
        require(initialSavedAmount.currency == targetAmount.currency) { "Goal currencies must match" }
        require(plannedContribution.currency == targetAmount.currency) { "Planned contribution currency must match" }

        val now = Clock.System.now().toEpochMilliseconds()
        val id = nextId("goal")
        val initialStatus = if (initialSavedAmount >= targetAmount) GoalStatus.COMPLETED else GoalStatus.ACTIVE

        db.pocketPilotQueries.insertGoal(
            id = id,
            title = cleanTitle,
            description = description.trim(),
            template = template.name,
            target_minor = targetAmount.minorUnits,
            current_saved_minor = initialSavedAmount.minorUnits,
            currency_code = targetAmount.currency.code,
            target_date_epoch_ms = targetDateEpochMs,
            contribution_frequency = contributionFrequency.name,
            monthly_contribution_minor = plannedContribution.minorUnits,
            priority = priority.rank.toLong(),
            status = initialStatus.name,
            created_at_epoch_ms = now,
        )
        return SavingsGoal(
            id = id,
            title = cleanTitle,
            description = description.trim(),
            template = template,
            targetAmount = targetAmount,
            currentSavedAmount = initialSavedAmount,
            targetDateEpochMs = targetDateEpochMs,
            contributionFrequency = contributionFrequency,
            plannedContribution = plannedContribution,
            priority = priority,
            status = initialStatus,
            createdAtEpochMs = now,
        )
    }

    override suspend fun updateSavingsGoal(
        goalId: String,
        title: String,
        description: String,
        template: GoalTemplate,
        targetAmount: Money,
        targetDateEpochMs: Long?,
        contributionFrequency: ContributionFrequency,
        plannedContribution: Money,
        priority: GoalPriority,
        status: GoalStatus,
    ) {
        val cleanTitle = title.trim()
        require(cleanTitle.isNotEmpty()) { "Goal title cannot be empty" }
        require(targetAmount.isPositive) { "Target amount must be positive" }
        require(plannedContribution.currency == targetAmount.currency) { "Planned contribution currency must match" }

        db.pocketPilotQueries.updateGoal(
            title = cleanTitle,
            description = description.trim(),
            template = template.name,
            target_minor = targetAmount.minorUnits,
            target_date_epoch_ms = targetDateEpochMs,
            contribution_frequency = contributionFrequency.name,
            monthly_contribution_minor = plannedContribution.minorUnits,
            priority = priority.rank.toLong(),
            status = status.name,
            id = goalId,
        )
    }

    override suspend fun setGoalStatus(goalId: String, status: GoalStatus) {
        val row = db.pocketPilotQueries.selectGoalById(goalId).executeAsOneOrNull() ?: return
        db.pocketPilotQueries.updateGoalSavedAmountAndStatus(
            current_saved_minor = row.current_saved_minor,
            status = status.name,
            id = goalId,
        )
    }

    override suspend fun deleteSavingsGoal(goalId: String) {
        db.pocketPilotQueries.deleteGoalById(goalId)
    }

    override suspend fun addGoalContribution(
        goalId: String,
        accountId: String,
        amount: Money,
        note: String,
        contributedAtEpochMs: Long,
    ): GoalContribution {
        require(amount.isPositive) { "Contribution amount must be positive" }
        val now = Clock.System.now().toEpochMilliseconds()
        val id = nextId("gcontrib")
        lateinit var accountName: String

        db.transaction {
            val goal = db.pocketPilotQueries.selectGoalById(goalId).executeAsOneOrNull()
                ?: throw IllegalArgumentException("Savings goal not found")
            val account = db.pocketPilotQueries.selectAccountById(accountId).executeAsOneOrNull()
                ?: throw IllegalArgumentException("Account not found")

            val goalCurrency = CurrencyCode.fromCode(goal.currency_code)
            val accCurrency = CurrencyCode.fromCode(account.currency_code)
            require(goalCurrency == amount.currency && accCurrency == amount.currency) {
                "Contribution currency (${amount.currency.code}) must match goal (${goalCurrency.code}) and account (${accCurrency.code})"
            }

            val updatedSaved = goal.current_saved_minor + amount.minorUnits
            val updatedStatus = if (updatedSaved >= goal.target_minor) {
                GoalStatus.COMPLETED.name
            } else {
                goal.status
            }

            db.pocketPilotQueries.insertGoalContribution(
                id = id,
                goal_id = goalId,
                account_id = accountId,
                amount_minor = amount.minorUnits,
                currency_code = amount.currency.code,
                note = note.trim(),
                contributed_at_epoch_ms = contributedAtEpochMs,
                created_at_epoch_ms = now,
            )
            db.pocketPilotQueries.updateGoalSavedAmountAndStatus(
                current_saved_minor = updatedSaved,
                status = updatedStatus,
                id = goalId,
            )
            accountName = account.name
        }

        return GoalContribution(
            id = id,
            goalId = goalId,
            accountId = accountId,
            accountName = accountName,
            amount = amount,
            note = note.trim(),
            contributedAtEpochMs = contributedAtEpochMs,
        )
    }

    override suspend fun removeGoalContribution(contributionId: String) {
        db.transaction {
            val contrib = db.pocketPilotQueries.selectContributionById(contributionId).executeAsOneOrNull()
                ?: return@transaction
            val goal = db.pocketPilotQueries.selectGoalById(contrib.goal_id).executeAsOneOrNull()
            if (goal != null) {
                val updatedSaved = (goal.current_saved_minor - contrib.amount_minor).coerceAtLeast(0L)
                val updatedStatus = if (goal.status == GoalStatus.COMPLETED.name && updatedSaved < goal.target_minor) {
                    GoalStatus.ACTIVE.name
                } else {
                    goal.status
                }
                db.pocketPilotQueries.updateGoalSavedAmountAndStatus(
                    current_saved_minor = updatedSaved,
                    status = updatedStatus,
                    id = goal.id,
                )
            }
            db.pocketPilotQueries.deleteGoalContributionById(contributionId)
        }
    }

    override fun observeAIConsent(): Flow<AiConsentSettings> =
        db.pocketPilotQueries.selectAIConsent()
            .asFlow()
            .mapToList(Dispatchers.Default)
            .map { rows ->
                val row = rows.firstOrNull()
                if (row == null) {
                    AiConsentSettings()
                } else {
                    AiConsentSettings(
                        cloudAiEnabled = row.cloud_ai_enabled != 0L,
                        redactSensitiveAmounts = row.redact_sensitive_amounts != 0L,
                        policyVersion = row.policy_version,
                        syncConsentEnabled = row.sync_consent_enabled != 0L,
                        updatedAtEpochMs = row.updated_at_epoch_ms,
                    )
                }
            }

    override suspend fun updateAIConsent(cloudAiEnabled: Boolean, redactSensitiveAmounts: Boolean) {
        val current = db.pocketPilotQueries.selectAIConsent().executeAsOneOrNull()
        updateExtendedConsent(
            cloudAiEnabled = cloudAiEnabled,
            redactSensitiveAmounts = redactSensitiveAmounts,
            syncConsentEnabled = current?.sync_consent_enabled != 0L && current != null,
            policyVersion = current?.policy_version ?: "1.0",
        )
    }

    override suspend fun updateExtendedConsent(
        cloudAiEnabled: Boolean,
        redactSensitiveAmounts: Boolean,
        syncConsentEnabled: Boolean,
        policyVersion: String,
    ) {
        val now = Clock.System.now().toEpochMilliseconds()
        db.pocketPilotQueries.upsertExtendedAIConsent(
            cloud_ai_enabled = if (cloudAiEnabled) 1L else 0L,
            redact_sensitive_amounts = if (redactSensitiveAmounts) 1L else 0L,
            policy_version = policyVersion,
            sync_consent_enabled = if (syncConsentEnabled) 1L else 0L,
            updated_at_epoch_ms = now,
        )
    }

    override fun observeAIConversations(): Flow<List<AiMessage>> =
        db.pocketPilotQueries.selectAllAIConversations()
            .asFlow()
            .mapToList(Dispatchers.Default)
            .map { rows ->
                rows.map { row ->
                    val payload = row.explanation_json?.let {
                        runCatching { Json.decodeFromString<AiExplanationPayload>(it) }.getOrNull()
                    }
                    val source = payload?.source?.let { s ->
                        AiExecutionSource.entries.firstOrNull { it.name == s }
                    } ?: AiExecutionSource.LOCAL_DETERMINISTIC
                    AiMessage(
                        id = row.id,
                        role = AiMessageRole.fromString(row.role),
                        text = row.message,
                        source = source,
                        calculations = payload?.steps ?: emptyList(),
                        followUpPrompts = payload?.followUps ?: emptyList(),
                        isEstimate = payload?.isEstimate ?: false,
                        createdAtEpochMs = row.created_at_epoch_ms,
                    )
                }
            }

    override suspend fun saveAIMessage(message: AiMessage) {
        val now = if (message.createdAtEpochMs > 0L) message.createdAtEpochMs else Clock.System.now().toEpochMilliseconds()
        val id = if (message.id.isNotBlank()) message.id else nextId("ai")
        val payloadJson = Json.encodeToString(
            AiExplanationPayload(
                source = message.source.name,
                isEstimate = message.isEstimate,
                steps = message.calculations,
                followUps = message.followUpPrompts,
            ),
        )
        db.pocketPilotQueries.insertAIConversation(
            id = id,
            role = message.role.name,
            message = message.text,
            explanation_json = payloadJson,
            created_at_epoch_ms = now,
        )
    }

    override suspend fun clearAIConversations() {
        db.pocketPilotQueries.clearAIConversations()
    }

    override fun observeBills(includeArchived: Boolean): Flow<List<BillItem>> =
        db.pocketPilotQueries.selectAllBills()
            .asFlow()
            .mapToList(Dispatchers.Default)
            .map { rows ->
                rows.map { row ->
                    val currency = CurrencyCode.fromCode(row.currency_code)
                    BillItem(
                        id = row.id,
                        title = row.title,
                        billType = BillType.fromString(row.bill_type),
                        amount = Money(row.amount_minor, currency),
                        dueAtEpochMs = row.due_at_epoch_ms,
                        frequency = BillFrequency.fromString(row.frequency),
                        accountId = row.account_id,
                        accountName = row.account_name,
                        providerReference = row.provider_reference,
                        isPaid = row.is_paid != 0L,
                        isArchived = row.is_archived != 0L,
                        reminderEnabled = row.reminder_enabled != 0L,
                        reminderLeadDays = row.reminder_lead_days.toInt(),
                        createdAtEpochMs = row.created_at_epoch_ms,
                    )
                }.filter { includeArchived || !it.isArchived }
            }

    override fun observeBillPayments(): Flow<List<BillPaymentRecord>> =
        db.pocketPilotQueries.selectAllBillPayments()
            .asFlow()
            .mapToList(Dispatchers.Default)
            .map { rows ->
                rows.map { row ->
                    BillPaymentRecord(
                        id = row.id,
                        billId = row.bill_id,
                        billTitle = row.bill_title,
                        accountId = row.account_id,
                        accountName = row.account_name,
                        transactionId = row.transaction_id,
                        transferId = row.transfer_id,
                        amount = Money(row.amount_minor, CurrencyCode.fromCode(row.currency_code)),
                        paidAtEpochMs = row.paid_at_epoch_ms,
                        note = row.note,
                    )
                }
            }

    override suspend fun createBill(
        title: String,
        billType: BillType,
        amount: Money,
        dueAtEpochMs: Long,
        frequency: BillFrequency,
        accountId: String?,
        providerReference: String,
        reminderEnabled: Boolean,
        reminderLeadDays: Int,
    ): BillItem {
        val cleanTitle = title.trim()
        require(cleanTitle.isNotEmpty()) { "Bill title cannot be empty" }
        require(amount.isPositive) { "Bill amount must be positive" }

        val now = Clock.System.now().toEpochMilliseconds()
        val id = nextId("bill")
        db.pocketPilotQueries.insertBill(
            id = id,
            title = cleanTitle,
            bill_type = billType.name,
            amount_minor = amount.minorUnits,
            currency_code = amount.currency.code,
            due_at_epoch_ms = dueAtEpochMs,
            frequency = frequency.name,
            account_id = accountId,
            provider_reference = providerReference.trim(),
            recurring_rule_id = null,
            is_paid = 0L,
            is_archived = 0L,
            reminder_enabled = if (reminderEnabled) 1L else 0L,
            reminder_lead_days = reminderLeadDays.toLong(),
            created_at_epoch_ms = now,
        )
        val accName = accountId?.let { db.pocketPilotQueries.selectAccountById(it).executeAsOneOrNull()?.name }
        return BillItem(
            id = id,
            title = cleanTitle,
            billType = billType,
            amount = amount,
            dueAtEpochMs = dueAtEpochMs,
            frequency = frequency,
            accountId = accountId,
            accountName = accName,
            providerReference = providerReference.trim(),
            isPaid = false,
            isArchived = false,
            reminderEnabled = reminderEnabled,
            reminderLeadDays = reminderLeadDays,
            createdAtEpochMs = now,
        )
    }

    override suspend fun updateBill(
        billId: String,
        title: String,
        billType: BillType,
        amount: Money,
        dueAtEpochMs: Long,
        frequency: BillFrequency,
        accountId: String?,
        providerReference: String,
        reminderEnabled: Boolean,
        reminderLeadDays: Int,
        isArchived: Boolean,
        isPaid: Boolean,
    ) {
        val cleanTitle = title.trim()
        require(cleanTitle.isNotEmpty()) { "Bill title cannot be empty" }
        require(amount.isPositive) { "Bill amount must be positive" }
        db.pocketPilotQueries.updateBill(
            title = cleanTitle,
            bill_type = billType.name,
            amount_minor = amount.minorUnits,
            currency_code = amount.currency.code,
            due_at_epoch_ms = dueAtEpochMs,
            frequency = frequency.name,
            account_id = accountId,
            provider_reference = providerReference.trim(),
            reminder_enabled = if (reminderEnabled) 1L else 0L,
            reminder_lead_days = reminderLeadDays.toLong(),
            is_archived = if (isArchived) 1L else 0L,
            is_paid = if (isPaid) 1L else 0L,
            id = billId,
        )
    }

    override suspend fun setBillArchived(billId: String, archived: Boolean) {
        val row = db.pocketPilotQueries.selectBillById(billId).executeAsOneOrNull() ?: return
        db.pocketPilotQueries.updateBill(
            title = row.title,
            bill_type = row.bill_type,
            amount_minor = row.amount_minor,
            currency_code = row.currency_code,
            due_at_epoch_ms = row.due_at_epoch_ms,
            frequency = row.frequency,
            account_id = row.account_id,
            provider_reference = row.provider_reference,
            reminder_enabled = row.reminder_enabled,
            reminder_lead_days = row.reminder_lead_days,
            is_archived = if (archived) 1L else 0L,
            is_paid = row.is_paid,
            id = billId,
        )
    }

    override suspend fun deleteBill(billId: String) {
        db.pocketPilotQueries.deleteBillById(billId)
    }

    override suspend fun recordBillPayment(
        billId: String,
        payingAccountId: String,
        amount: Money,
        paidAtEpochMs: Long,
        note: String,
    ): BillPaymentRecord {
        require(amount.isPositive) { "Payment amount must be positive" }
        val billRow = db.pocketPilotQueries.selectBillById(billId).executeAsOneOrNull()
            ?: throw IllegalArgumentException("Bill not found")
        require(billRow.is_paid == 0L) { "Bill is already marked as paid for this cycle." }

        val existingPayments = db.pocketPilotQueries.selectBillPaymentsForBill(billId).executeAsList()
        val sameDayDuplicate = existingPayments.any {
            it.amount_minor == amount.minorUnits &&
                (it.paid_at_epoch_ms / 86_400_000L) == (paidAtEpochMs / 86_400_000L)
        }
        require(!sameDayDuplicate) { "Duplicate bill payment detected for today." }

        val billType = BillType.fromString(billRow.bill_type)
        val frequency = BillFrequency.fromString(billRow.frequency)
        val payingAcc = db.pocketPilotQueries.selectAccountById(payingAccountId).executeAsOneOrNull()
            ?: throw IllegalArgumentException("Paying account not found")
        require(CurrencyCode.fromCode(payingAcc.currency_code) == amount.currency) {
            "Payment currency must match paying account currency"
        }

        val linkedAcc = billRow.account_id?.let {
            db.pocketPilotQueries.selectAccountById(it).executeAsOneOrNull()
        }
        val isCreditCardSettlement = billType == BillType.CREDIT_CARD_STATEMENT &&
            linkedAcc != null &&
            AccountType.fromString(linkedAcc.account_type).isLiability &&
            linkedAcc.id != payingAcc.id

        var txId: String? = null
        var trfId: String? = null

        if (isCreditCardSettlement) {
            // Settlement reduces credit card liability via internal transfer (no double-counted expense)
            val transfer = createTransfer(
                fromAccountId = payingAcc.id,
                toAccountId = linkedAcc!!.id,
                amount = amount,
                note = "Bill settlement: ${billRow.title}",
                occurredAtEpochMs = paidAtEpochMs,
            )
            trfId = transfer.id
        } else {
            val catId = when (billType) {
                BillType.RENT -> "cat-housing"
                BillType.ELECTRICITY, BillType.WATER, BillType.INTERNET, BillType.MOBILE_RECHARGE -> "cat-utilities"
                else -> "cat-utilities"
            }
            val tx = addTransaction(
                accountId = payingAcc.id,
                categoryId = catId,
                kind = TransactionKind.EXPENSE,
                amount = amount,
                title = billRow.title,
                notes = note.ifBlank { "Bill payment (${billType.label})" },
                tags = if (billType == BillType.CREDIT_CARD_STATEMENT) listOf("credit-card-payment") else listOf("bill-payment"),
                occurredAtEpochMs = paidAtEpochMs,
            )
            txId = tx.id
        }

        val paymentId = nextId("bpay")
        db.pocketPilotQueries.insertBillPayment(
            id = paymentId,
            bill_id = billId,
            account_id = payingAcc.id,
            transaction_id = txId,
            transfer_id = trfId,
            amount_minor = amount.minorUnits,
            currency_code = amount.currency.code,
            paid_at_epoch_ms = paidAtEpochMs,
            note = note.trim(),
        )

        val nextDue = if (frequency == BillFrequency.ONE_TIME) {
            billRow.due_at_epoch_ms
        } else {
            BillsSubscriptionsEngine.advanceDueDate(billRow.due_at_epoch_ms, frequency)
        }
        val nextPaidFlag = if (frequency == BillFrequency.ONE_TIME) 1L else 0L

        db.pocketPilotQueries.updateBill(
            title = billRow.title,
            bill_type = billRow.bill_type,
            amount_minor = billRow.amount_minor,
            currency_code = billRow.currency_code,
            due_at_epoch_ms = nextDue,
            frequency = billRow.frequency,
            account_id = billRow.account_id,
            provider_reference = billRow.provider_reference,
            reminder_enabled = billRow.reminder_enabled,
            reminder_lead_days = billRow.reminder_lead_days,
            is_archived = billRow.is_archived,
            is_paid = nextPaidFlag,
            id = billId,
        )

        return BillPaymentRecord(
            id = paymentId,
            billId = billId,
            billTitle = billRow.title,
            accountId = payingAcc.id,
            accountName = payingAcc.name,
            transactionId = txId,
            transferId = trfId,
            amount = amount,
            paidAtEpochMs = paidAtEpochMs,
            note = note.trim(),
        )
    }

    override fun observeSubscriptions(): Flow<List<SubscriptionItem>> =
        db.pocketPilotQueries.selectAllSubscriptions()
            .asFlow()
            .mapToList(Dispatchers.Default)
            .map { rows ->
                rows.map { row ->
                    SubscriptionItem(
                        id = row.id,
                        name = row.name,
                        provider = row.provider,
                        categoryId = row.category_id,
                        categoryName = row.category_name,
                        amount = Money(row.amount_minor, CurrencyCode.fromCode(row.currency_code)),
                        cycle = SubscriptionCycle.fromString(row.billing_cycle),
                        nextBillingEpochMs = row.next_billing_epoch_ms,
                        trialEndEpochMs = row.trial_end_epoch_ms,
                        status = SubscriptionStatus.fromString(row.status),
                        reminderEnabled = row.reminder_enabled != 0L,
                        reminderLeadDays = row.reminder_lead_days.toInt(),
                        createdAtEpochMs = row.created_at_epoch_ms,
                    )
                }
            }

    override suspend fun createSubscription(
        name: String,
        provider: String,
        categoryId: String?,
        amount: Money,
        cycle: SubscriptionCycle,
        nextBillingEpochMs: Long,
        trialEndEpochMs: Long?,
        reminderEnabled: Boolean,
        reminderLeadDays: Int,
    ): SubscriptionItem {
        val cleanName = name.trim()
        require(cleanName.isNotEmpty()) { "Subscription name cannot be empty" }
        require(amount.isPositive) { "Subscription amount must be positive" }

        val now = Clock.System.now().toEpochMilliseconds()
        val id = nextId("sub")
        db.pocketPilotQueries.insertSubscription(
            id = id,
            name = cleanName,
            provider = provider.trim(),
            category_id = categoryId,
            amount_minor = amount.minorUnits,
            currency_code = amount.currency.code,
            billing_cycle = cycle.name,
            next_billing_epoch_ms = nextBillingEpochMs,
            trial_end_epoch_ms = trialEndEpochMs,
            status = SubscriptionStatus.ACTIVE.name,
            is_active = 1L,
            reminder_enabled = if (reminderEnabled) 1L else 0L,
            reminder_lead_days = reminderLeadDays.toLong(),
            created_at_epoch_ms = now,
        )
        val catName = categoryId?.let { db.pocketPilotQueries.selectCategoryById(it).executeAsOneOrNull()?.name }
        return SubscriptionItem(
            id = id,
            name = cleanName,
            provider = provider.trim(),
            categoryId = categoryId,
            categoryName = catName,
            amount = amount,
            cycle = cycle,
            nextBillingEpochMs = nextBillingEpochMs,
            trialEndEpochMs = trialEndEpochMs,
            status = SubscriptionStatus.ACTIVE,
            reminderEnabled = reminderEnabled,
            reminderLeadDays = reminderLeadDays,
            createdAtEpochMs = now,
        )
    }

    override suspend fun updateSubscription(
        subscriptionId: String,
        name: String,
        provider: String,
        categoryId: String?,
        amount: Money,
        cycle: SubscriptionCycle,
        nextBillingEpochMs: Long,
        trialEndEpochMs: Long?,
        status: SubscriptionStatus,
        reminderEnabled: Boolean,
        reminderLeadDays: Int,
    ) {
        val cleanName = name.trim()
        require(cleanName.isNotEmpty()) { "Subscription name cannot be empty" }
        require(amount.isPositive) { "Subscription amount must be positive" }
        db.pocketPilotQueries.updateSubscription(
            name = cleanName,
            provider = provider.trim(),
            category_id = categoryId,
            amount_minor = amount.minorUnits,
            currency_code = amount.currency.code,
            billing_cycle = cycle.name,
            next_billing_epoch_ms = nextBillingEpochMs,
            trial_end_epoch_ms = trialEndEpochMs,
            status = status.name,
            is_active = if (status == SubscriptionStatus.ACTIVE) 1L else 0L,
            reminder_enabled = if (reminderEnabled) 1L else 0L,
            reminder_lead_days = reminderLeadDays.toLong(),
            id = subscriptionId,
        )
    }

    override suspend fun deleteSubscription(subscriptionId: String) {
        db.pocketPilotQueries.deleteSubscriptionById(subscriptionId)
    }

    override fun observeSecuritySettings(): Flow<SecuritySettingsState> =
        db.pocketPilotQueries.selectSecuritySettings()
            .asFlow()
            .mapToList(Dispatchers.Default)
            .map { rows ->
                val row = rows.firstOrNull()
                if (row == null) {
                    SecuritySettingsState()
                } else {
                    SecuritySettingsState(
                        appLockEnabled = row.app_lock_enabled != 0L,
                        pinSalt = row.pin_salt,
                        pinHash = row.pin_hash,
                        biometricEnabled = row.biometric_enabled != 0L,
                        inactivityTimeoutMinutes = row.inactivity_timeout_minutes.toInt(),
                        lastSyncEpochMs = row.last_sync_epoch_ms,
                        updatedAtEpochMs = row.updated_at_epoch_ms,
                    )
                }
            }

    override suspend fun setAppLockPin(pin: String, timeoutMinutes: Int) {
        val salt = PinHasher.generateSaltHex()
        val hash = PinHasher.hashPin(pin, salt)
        val existing = db.pocketPilotQueries.selectSecuritySettings().executeAsOneOrNull()
        val now = Clock.System.now().toEpochMilliseconds()
        db.pocketPilotQueries.upsertSecuritySettings(
            app_lock_enabled = 1L,
            pin_salt = salt,
            pin_hash = hash,
            biometric_enabled = existing?.biometric_enabled ?: 0L,
            inactivity_timeout_minutes = timeoutMinutes.coerceIn(1, 60).toLong(),
            last_sync_epoch_ms = existing?.last_sync_epoch_ms,
            updated_at_epoch_ms = now,
        )
    }

    override suspend fun disableAppLock() {
        val existing = db.pocketPilotQueries.selectSecuritySettings().executeAsOneOrNull()
        val now = Clock.System.now().toEpochMilliseconds()
        db.pocketPilotQueries.upsertSecuritySettings(
            app_lock_enabled = 0L,
            pin_salt = "",
            pin_hash = "",
            biometric_enabled = 0L,
            inactivity_timeout_minutes = existing?.inactivity_timeout_minutes ?: 5L,
            last_sync_epoch_ms = existing?.last_sync_epoch_ms,
            updated_at_epoch_ms = now,
        )
    }

    override suspend fun setBiometricEnabled(enabled: Boolean) {
        val existing = db.pocketPilotQueries.selectSecuritySettings().executeAsOneOrNull()
        val now = Clock.System.now().toEpochMilliseconds()
        db.pocketPilotQueries.upsertSecuritySettings(
            app_lock_enabled = existing?.app_lock_enabled ?: 0L,
            pin_salt = existing?.pin_salt ?: "",
            pin_hash = existing?.pin_hash ?: "",
            biometric_enabled = if (enabled) 1L else 0L,
            inactivity_timeout_minutes = existing?.inactivity_timeout_minutes ?: 5L,
            last_sync_epoch_ms = existing?.last_sync_epoch_ms,
            updated_at_epoch_ms = now,
        )
    }

    override suspend fun setInactivityTimeoutMinutes(minutes: Int) {
        val existing = db.pocketPilotQueries.selectSecuritySettings().executeAsOneOrNull()
        val now = Clock.System.now().toEpochMilliseconds()
        db.pocketPilotQueries.upsertSecuritySettings(
            app_lock_enabled = existing?.app_lock_enabled ?: 0L,
            pin_salt = existing?.pin_salt ?: "",
            pin_hash = existing?.pin_hash ?: "",
            biometric_enabled = existing?.biometric_enabled ?: 0L,
            inactivity_timeout_minutes = minutes.coerceIn(1, 60).toLong(),
            last_sync_epoch_ms = existing?.last_sync_epoch_ms,
            updated_at_epoch_ms = now,
        )
    }

    override fun observeSyncOperations(): Flow<List<SyncOperationItem>> =
        db.pocketPilotQueries.selectAllSyncOperations()
            .asFlow()
            .mapToList(Dispatchers.Default)
            .map { rows ->
                rows.map { row ->
                    SyncOperationItem(
                        id = row.id,
                        entityType = SyncEntityType.fromString(row.entity_type),
                        entityId = row.entity_id,
                        operationType = SyncOpType.fromString(row.operation_type),
                        entityVersion = row.entity_version,
                        payloadJson = row.payload_json,
                        idempotencyKey = row.idempotency_key,
                        status = SyncOpStatus.fromString(row.status),
                        retryCount = row.retry_count.toInt(),
                        nextRetryAtEpochMs = row.next_retry_at_epoch_ms,
                        lastErrorCategory = row.last_error_category,
                        createdAtEpochMs = row.created_at_epoch_ms,
                        updatedAtEpochMs = row.updated_at_epoch_ms,
                    )
                }
            }

    override fun observeSyncConflicts(): Flow<List<SyncConflictItem>> =
        db.pocketPilotQueries.selectAllSyncConflicts()
            .asFlow()
            .mapToList(Dispatchers.Default)
            .map { rows ->
                rows.map { row ->
                    SyncConflictItem(
                        id = row.id,
                        operationId = row.operation_id,
                        entityType = SyncEntityType.fromString(row.entity_type),
                        entityId = row.entity_id,
                        localVersion = row.local_version,
                        remoteVersion = row.remote_version,
                        localSummary = row.local_summary,
                        remoteSummary = row.remote_summary,
                        resolution = ConflictResolution.fromString(row.resolution_status),
                        resolvedAtEpochMs = row.resolved_at_epoch_ms,
                        createdAtEpochMs = row.created_at_epoch_ms,
                    )
                }
            }

    override suspend fun runSyncNow(): SyncBatchResult {
        val consent = db.pocketPilotQueries.selectAIConsent().executeAsOneOrNull()
        val syncAllowed = consent?.sync_consent_enabled != 0L && consent != null
        val result = syncCoordinator.processPending(syncConsentEnabled = syncAllowed)
        if (result.syncedCount > 0) {
            val sec = db.pocketPilotQueries.selectSecuritySettings().executeAsOneOrNull()
            val now = Clock.System.now().toEpochMilliseconds()
            db.pocketPilotQueries.upsertSecuritySettings(
                app_lock_enabled = sec?.app_lock_enabled ?: 0L,
                pin_salt = sec?.pin_salt ?: "",
                pin_hash = sec?.pin_hash ?: "",
                biometric_enabled = sec?.biometric_enabled ?: 0L,
                inactivity_timeout_minutes = sec?.inactivity_timeout_minutes ?: 5L,
                last_sync_epoch_ms = now,
                updated_at_epoch_ms = now,
            )
        }
        return result
    }

    override suspend fun resolveSyncConflict(conflictId: String, resolution: ConflictResolution) {
        syncCoordinator.resolveConflict(conflictId, resolution)
    }

    override suspend fun createEncryptedBackup(passphrase: String): String =
        EncryptedBackupEngine.createEncryptedBackup(db, passphrase)

    override fun previewEncryptedBackup(envelopeJson: String, passphrase: String): BackupRestorePreview =
        EncryptedBackupEngine.previewEncryptedBackup(envelopeJson, passphrase)

    override suspend fun restoreEncryptedBackup(preview: BackupRestorePreview) {
        EncryptedBackupEngine.restoreFromPreview(db, preview)
    }

    override suspend fun exportAllDataJson(): String {
        val accounts = db.pocketPilotQueries.selectAllAccounts().executeAsList().size
        val transactions = db.pocketPilotQueries.selectAllTransactions().executeAsList().size
        val budgets = db.pocketPilotQueries.selectAllBudgets().executeAsList().size
        val goals = db.pocketPilotQueries.selectAllGoals().executeAsList().size
        val bills = db.pocketPilotQueries.selectAllBills().executeAsList().size
        val subs = db.pocketPilotQueries.selectAllSubscriptions().executeAsList().size
        return """{"schemaVersion":${PocketPilotDatabase.Schema.version},"accounts":$accounts,"transactions":$transactions,"budgets":$budgets,"goals":$goals,"bills":$bills,"subscriptions":$subs}"""
    }

    override suspend fun deleteAllUserData() {
        db.transaction {
            db.pocketPilotQueries.deleteAllBillPayments()
            db.pocketPilotQueries.deleteAllBills()
            db.pocketPilotQueries.deleteAllSubscriptions()
            db.pocketPilotQueries.deleteAllGoalContributions()
            db.pocketPilotQueries.deleteAllGoals()
            db.pocketPilotQueries.deleteAllBudgets()
            db.pocketPilotQueries.deleteAllTransfers()
            db.pocketPilotQueries.deleteAllTransactions()
            db.pocketPilotQueries.deleteAllAccounts()
            db.pocketPilotQueries.deleteAllCustomCategories()
            db.pocketPilotQueries.clearAIConversations()
            db.pocketPilotQueries.deleteAllAIConsent()
            db.pocketPilotQueries.deleteSecuritySettings()
            db.pocketPilotQueries.deleteAllSyncConflicts()
            db.pocketPilotQueries.deleteAllSyncOperations()
            db.pocketPilotQueries.deleteAllSyncTombstones()
        }
    }

    override suspend fun seedStarterDataIfEmpty() {
        val existingCategories = db.pocketPilotQueries.selectAllCategories().executeAsList()
        if (existingCategories.isEmpty()) {
            val defaults = listOf(
                Category("cat-salary", "Salary & Retainers", null, TransactionKind.INCOME, 0xFF34D399, false),
                Category("cat-freelance", "Freelance Income", null, TransactionKind.INCOME, 0xFF10B981, false),
                Category("cat-housing", "Housing & Rent", null, TransactionKind.EXPENSE, 0xFF38BDF8, false),
                Category("cat-food", "Food & Dining", null, TransactionKind.EXPENSE, 0xFF10B981, false),
                Category("cat-transport", "Transport", null, TransactionKind.EXPENSE, 0xFFFBBF24, false),
                Category("cat-subs", "Subscriptions", null, TransactionKind.EXPENSE, 0xFFA78BFA, false),
                Category("cat-utilities", "Utilities", null, TransactionKind.EXPENSE, 0xFFFB7185, false),
            )
            defaults.forEach { cat ->
                db.pocketPilotQueries.insertCategory(
                    id = cat.id,
                    name = cat.name,
                    parent_id = cat.parentId,
                    kind = cat.kind.name,
                    color_hex = cat.colorHex,
                    is_custom = 0L,
                )
            }
        }

        val existingAccounts = db.pocketPilotQueries.selectAllAccounts().executeAsList()
        if (existingAccounts.isEmpty()) {
            val now = Clock.System.now().toEpochMilliseconds()
            val dayMs = 86_400_000L
            val currency = CurrencyCode.INR

            val savings = createAccount(
                name = "Primary Savings",
                type = AccountType.SAVINGS,
                openingBalance = Money.ofMajor(1_25_000, currency),
            )
            val wallet = createAccount(
                name = "UPI Wallet",
                type = AccountType.WALLET,
                openingBalance = Money.ofMajor(12_800, currency),
            )
            val credit = createAccount(
                name = "Titanium Credit Card",
                type = AccountType.CREDIT,
                openingBalance = Money.ofMajor(8_400, currency),
                creditLimit = Money.ofMajor(1_00_000, currency),
            )

            addTransaction(
                accountId = savings.id,
                categoryId = "cat-freelance",
                kind = TransactionKind.INCOME,
                amount = Money.ofMajor(32_000, currency),
                title = "Client UI Retainer",
                notes = "Milestone 1 payout",
                tags = listOf("freelance", "design"),
                occurredAtEpochMs = now - dayMs / 2,
            )
            addTransaction(
                accountId = savings.id,
                categoryId = "cat-salary",
                kind = TransactionKind.INCOME,
                amount = Money.ofMajor(60_000, currency),
                title = "Monthly Stipend",
                occurredAtEpochMs = now - 5 * dayMs,
            )
            addTransaction(
                accountId = savings.id,
                categoryId = "cat-housing",
                kind = TransactionKind.EXPENSE,
                amount = Money.ofMajor(18_500, currency),
                title = "Apartment Rent",
                occurredAtEpochMs = now - 4 * dayMs,
            )
            addTransaction(
                accountId = wallet.id,
                categoryId = "cat-food",
                kind = TransactionKind.EXPENSE,
                amount = Money.parse("1840.50", currency),
                title = "FreshMart Groceries",
                tags = listOf("groceries"),
                occurredAtEpochMs = now - dayMs,
            )
            addTransaction(
                accountId = wallet.id,
                categoryId = "cat-transport",
                kind = TransactionKind.EXPENSE,
                amount = Money.ofMajor(800, currency),
                title = "Metro Smart Card Top-Up",
                occurredAtEpochMs = now - 2 * dayMs,
            )
            addTransaction(
                accountId = credit.id,
                categoryId = "cat-subs",
                kind = TransactionKind.EXPENSE,
                amount = Money.ofMajor(1_450, currency),
                title = "Cloud Hosting & Domain",
                occurredAtEpochMs = now - 3 * dayMs,
            )

            createBudget(
                name = "Food & Dining",
                categoryId = "cat-food",
                period = BudgetPeriod.MONTHLY,
                limit = Money.ofMajor(12_000, currency),
                rolloverEnabled = true,
            )
            createBudget(
                name = "Transport",
                categoryId = "cat-transport",
                period = BudgetPeriod.WEEKLY,
                limit = Money.ofMajor(950, currency),
                rolloverEnabled = false,
            )
            createBudget(
                name = "Subscriptions",
                categoryId = "cat-subs",
                period = BudgetPeriod.MONTHLY,
                limit = Money.ofMajor(1_600, currency),
                rolloverEnabled = false,
            )

            val emergency = createSavingsGoal(
                title = "Emergency Fund (6 Months)",
                description = "Liquid safety net for unexpected expenses",
                template = GoalTemplate.EMERGENCY_FUND,
                targetAmount = Money.ofMajor(3_00_000, currency),
                initialSavedAmount = Money.ofMajor(1_80_000, currency),
                targetDateEpochMs = now + 150 * dayMs,
                contributionFrequency = ContributionFrequency.MONTHLY,
                plannedContribution = Money.ofMajor(15_000, currency),
                priority = GoalPriority.HIGH,
            )
            addGoalContribution(
                goalId = emergency.id,
                accountId = savings.id,
                amount = Money.ofMajor(15_000, currency),
                note = "December monthly contribution",
                contributedAtEpochMs = now - 2 * dayMs,
            )

            createSavingsGoal(
                title = "Workstation Laptop",
                description = "Upgrade development laptop",
                template = GoalTemplate.LAPTOP,
                targetAmount = Money.ofMajor(1_10_000, currency),
                initialSavedAmount = Money.ofMajor(55_000, currency),
                targetDateEpochMs = now + 180 * dayMs,
                contributionFrequency = ContributionFrequency.MONTHLY,
                plannedContribution = Money.ofMajor(10_000, currency),
                priority = GoalPriority.MEDIUM,
            )

            createBill(
                title = "Apartment Rent",
                billType = BillType.RENT,
                amount = Money.ofMajor(18_500, currency),
                dueAtEpochMs = now + 4 * dayMs,
                frequency = BillFrequency.MONTHLY,
                accountId = savings.id,
                providerReference = "Unit 4B",
            )
            createBill(
                title = "Fiber Internet",
                billType = BillType.INTERNET,
                amount = Money.ofMajor(999, currency),
                dueAtEpochMs = now + 7 * dayMs,
                frequency = BillFrequency.MONTHLY,
                accountId = wallet.id,
                providerReference = "ACT-88421",
            )
            createBill(
                title = "Titanium Card Statement",
                billType = BillType.CREDIT_CARD_STATEMENT,
                amount = Money.ofMajor(8_400, currency),
                dueAtEpochMs = now + 11 * dayMs,
                frequency = BillFrequency.MONTHLY,
                accountId = credit.id,
                providerReference = "Stmt Dec",
            )

            createSubscription(
                name = "Cloud Hosting & Domain",
                provider = "CloudHost",
                categoryId = "cat-subs",
                amount = Money.ofMajor(1_450, currency),
                cycle = SubscriptionCycle.MONTHLY,
                nextBillingEpochMs = now + 12 * dayMs,
            )
            createSubscription(
                name = "Pro Workspace Suite",
                provider = "OfficeCloud",
                categoryId = "cat-subs",
                amount = Money.ofMajor(4_999, currency),
                cycle = SubscriptionCycle.YEARLY,
                nextBillingEpochMs = now + 45 * dayMs,
            )
        }
    }

    override suspend fun createAccount(
        name: String,
        type: AccountType,
        openingBalance: Money,
        creditLimit: Money?,
    ): FinancialAccount {
        val cleanName = name.trim()
        require(cleanName.isNotEmpty()) { "Account name cannot be empty" }
        require(!openingBalance.isNegative) { "Opening balance cannot be negative" }
        if (creditLimit != null) {
            require(creditLimit.currency == openingBalance.currency) {
                "Credit limit currency must match account currency"
            }
        }

        val now = Clock.System.now().toEpochMilliseconds()
        val id = nextId("acc")
        db.pocketPilotQueries.insertAccount(
            id = id,
            name = cleanName,
            account_type = type.name,
            currency_code = openingBalance.currency.code,
            opening_balance_minor = openingBalance.minorUnits,
            current_balance_minor = openingBalance.minorUnits,
            credit_limit_minor = creditLimit?.minorUnits,
            is_archived = 0L,
            created_at_epoch_ms = now,
            updated_at_epoch_ms = now,
        )
        syncCoordinator.enqueue(
            entityType = SyncEntityType.ACCOUNT,
            entityId = id,
            operationType = SyncOpType.UPSERT,
            payloadJson = """{"id":"$id","type":"${type.name}","currency":"${openingBalance.currency.code}"}""",
            nowEpochMs = now,
        )
        return FinancialAccount(
            id = id,
            name = cleanName,
            type = type,
            currentBalance = openingBalance,
            openingBalance = openingBalance,
            creditLimit = creditLimit,
            isArchived = false,
            createdAtEpochMs = now,
            updatedAtEpochMs = now,
        )
    }

    override suspend fun updateAccount(
        accountId: String,
        name: String,
        type: AccountType,
        creditLimit: Money?,
    ) {
        val cleanName = name.trim()
        require(cleanName.isNotEmpty()) { "Account name cannot be empty" }
        val now = Clock.System.now().toEpochMilliseconds()
        db.pocketPilotQueries.updateAccountMetadata(
            name = cleanName,
            account_type = type.name,
            credit_limit_minor = creditLimit?.minorUnits,
            updated_at_epoch_ms = now,
            id = accountId,
        )
    }

    override suspend fun setAccountArchived(accountId: String, archived: Boolean) {
        val now = Clock.System.now().toEpochMilliseconds()
        db.pocketPilotQueries.setAccountArchived(
            is_archived = if (archived) 1L else 0L,
            updated_at_epoch_ms = now,
            id = accountId,
        )
    }

    override suspend fun createTransfer(
        fromAccountId: String,
        toAccountId: String,
        amount: Money,
        note: String,
        occurredAtEpochMs: Long,
    ): TransferRecord {
        require(fromAccountId != toAccountId) { "Source and destination accounts must be different" }
        require(amount.isPositive) { "Transfer amount must be positive" }

        val now = Clock.System.now().toEpochMilliseconds()
        val id = nextId("trf")

        lateinit var fromName: String
        lateinit var toName: String

        db.transaction {
            val fromRow = db.pocketPilotQueries.selectAccountById(fromAccountId).executeAsOneOrNull()
                ?: throw IllegalArgumentException("Source account not found")
            val toRow = db.pocketPilotQueries.selectAccountById(toAccountId).executeAsOneOrNull()
                ?: throw IllegalArgumentException("Destination account not found")

            require(fromRow.is_archived == 0L && toRow.is_archived == 0L) {
                "Cannot transfer using archived accounts"
            }

            val fromCurrency = CurrencyCode.fromCode(fromRow.currency_code)
            val toCurrency = CurrencyCode.fromCode(toRow.currency_code)
            require(fromCurrency == amount.currency && toCurrency == amount.currency) {
                "Transfer currency must match both accounts"
            }

            val fromType = AccountType.fromString(fromRow.account_type)
            val toType = AccountType.fromString(toRow.account_type)

            // Asset accounts decrease when sending and increase when receiving.
            // Credit liability accounts increase balance owed when sending (cash advance)
            // and decrease balance owed when receiving (bill payment).
            val newFromBalance = if (fromType.isLiability) {
                fromRow.current_balance_minor + amount.minorUnits
            } else {
                fromRow.current_balance_minor - amount.minorUnits
            }
            val newToBalance = if (toType.isLiability) {
                toRow.current_balance_minor - amount.minorUnits
            } else {
                toRow.current_balance_minor + amount.minorUnits
            }

            db.pocketPilotQueries.updateAccountBalance(newFromBalance, now, fromAccountId)
            db.pocketPilotQueries.updateAccountBalance(newToBalance, now, toAccountId)
            db.pocketPilotQueries.insertTransfer(
                id = id,
                from_account_id = fromAccountId,
                to_account_id = toAccountId,
                amount_minor = amount.minorUnits,
                currency_code = amount.currency.code,
                note = note.trim(),
                occurred_at_epoch_ms = occurredAtEpochMs,
                created_at_epoch_ms = now,
            )

            fromName = fromRow.name
            toName = toRow.name
        }

        syncCoordinator.enqueue(
            entityType = SyncEntityType.TRANSFER,
            entityId = id,
            operationType = SyncOpType.UPSERT,
            payloadJson = """{"id":"$id","amountMinor":${amount.minorUnits},"currency":"${amount.currency.code}"}""",
            nowEpochMs = now,
        )

        return TransferRecord(
            id = id,
            fromAccountId = fromAccountId,
            fromAccountName = fromName,
            toAccountId = toAccountId,
            toAccountName = toName,
            amount = amount,
            note = note.trim(),
            occurredAtEpochMs = occurredAtEpochMs,
        )
    }

    override suspend fun createCustomCategory(
        name: String,
        kind: TransactionKind,
        colorHex: Long,
    ): Category {
        val cleanName = name.trim()
        require(cleanName.isNotEmpty()) { "Category name cannot be empty" }
        val id = nextId("cat")
        db.pocketPilotQueries.insertCategory(
            id = id,
            name = cleanName,
            parent_id = null,
            kind = kind.name,
            color_hex = colorHex,
            is_custom = 1L,
        )
        return Category(
            id = id,
            name = cleanName,
            parentId = null,
            kind = kind,
            colorHex = colorHex,
            isCustom = true,
        )
    }

    override suspend fun addTransaction(
        accountId: String,
        categoryId: String,
        subcategory: String?,
        kind: TransactionKind,
        amount: Money,
        title: String,
        notes: String,
        tags: List<String>,
        occurredAtEpochMs: Long,
        isRecurring: Boolean,
    ): TransactionItem {
        require(amount.isPositive) { "Transaction amount must be positive" }
        val cleanTitle = title.trim()
        require(cleanTitle.isNotEmpty()) { "Transaction title cannot be empty" }

        val now = Clock.System.now().toEpochMilliseconds()
        val id = nextId("tx")
        val fingerprint = computeFingerprint(accountId, kind, amount, cleanTitle, occurredAtEpochMs)
        val tagsCsv = tags.map { it.trim() }.filter { it.isNotEmpty() }.joinToString(",")

        lateinit var accountName: String
        lateinit var categoryName: String
        var categoryColor = 0xFF10B981L

        db.transaction {
            val accRow = db.pocketPilotQueries.selectAccountById(accountId).executeAsOneOrNull()
                ?: throw IllegalArgumentException("Account not found")
            val catRow = db.pocketPilotQueries.selectCategoryById(categoryId).executeAsOneOrNull()
                ?: throw IllegalArgumentException("Category not found")

            val accCurrency = CurrencyCode.fromCode(accRow.currency_code)
            require(accCurrency == amount.currency) {
                "Transaction currency (${amount.currency.code}) must match account currency (${accCurrency.code})"
            }

            val accType = AccountType.fromString(accRow.account_type)
            val delta = balanceDelta(accType, kind, amount.minorUnits)
            db.pocketPilotQueries.updateAccountBalance(
                current_balance_minor = accRow.current_balance_minor + delta,
                updated_at_epoch_ms = now,
                id = accountId,
            )

            db.pocketPilotQueries.insertTransaction(
                id = id,
                account_id = accountId,
                category_id = categoryId,
                subcategory = subcategory?.trim()?.takeIf { it.isNotEmpty() },
                kind = kind.name,
                amount_minor = amount.minorUnits,
                currency_code = amount.currency.code,
                title = cleanTitle,
                notes = notes.trim(),
                tags_csv = tagsCsv,
                occurred_at_epoch_ms = occurredAtEpochMs,
                recurring_rule_id = null,
                receipt_id = null,
                duplicate_fingerprint = fingerprint,
                created_at_epoch_ms = now,
                updated_at_epoch_ms = now,
            )

            accountName = accRow.name
            categoryName = catRow.name
            categoryColor = catRow.color_hex
        }

        syncCoordinator.enqueue(
            entityType = SyncEntityType.TRANSACTION,
            entityId = id,
            operationType = SyncOpType.UPSERT,
            payloadJson = """{"id":"$id","kind":"${kind.name}","amountMinor":${amount.minorUnits},"currency":"${amount.currency.code}"}""",
            nowEpochMs = now,
        )

        return TransactionItem(
            id = id,
            accountId = accountId,
            accountName = accountName,
            categoryId = categoryId,
            categoryName = categoryName,
            categoryColorHex = categoryColor,
            subcategory = subcategory?.trim()?.takeIf { it.isNotEmpty() },
            kind = kind,
            amount = amount,
            title = cleanTitle,
            notes = notes.trim(),
            tags = tags.map { it.trim() }.filter { it.isNotEmpty() },
            occurredAtEpochMs = occurredAtEpochMs,
            isRecurring = isRecurring,
            duplicateFingerprint = fingerprint,
        )
    }

    override suspend fun updateTransaction(
        transactionId: String,
        accountId: String,
        categoryId: String,
        subcategory: String?,
        kind: TransactionKind,
        amount: Money,
        title: String,
        notes: String,
        tags: List<String>,
        occurredAtEpochMs: Long,
    ) {
        require(amount.isPositive) { "Transaction amount must be positive" }
        val cleanTitle = title.trim()
        require(cleanTitle.isNotEmpty()) { "Transaction title cannot be empty" }

        val now = Clock.System.now().toEpochMilliseconds()
        val fingerprint = computeFingerprint(accountId, kind, amount, cleanTitle, occurredAtEpochMs)
        val tagsCsv = tags.map { it.trim() }.filter { it.isNotEmpty() }.joinToString(",")

        db.transaction {
            val existing = db.pocketPilotQueries.selectTransactionById(transactionId).executeAsOneOrNull()
                ?: throw IllegalArgumentException("Transaction not found")
            val oldAcc = db.pocketPilotQueries.selectAccountById(existing.account_id).executeAsOneOrNull()
                ?: throw IllegalArgumentException("Original account not found")

            val oldType = AccountType.fromString(oldAcc.account_type)
            val oldKind = TransactionKind.fromString(existing.kind)
            val revertDelta = -balanceDelta(oldType, oldKind, existing.amount_minor)
            db.pocketPilotQueries.updateAccountBalance(
                current_balance_minor = oldAcc.current_balance_minor + revertDelta,
                updated_at_epoch_ms = now,
                id = oldAcc.id,
            )

            val newAcc = db.pocketPilotQueries.selectAccountById(accountId).executeAsOneOrNull()
                ?: throw IllegalArgumentException("Target account not found")
            val newCurrency = CurrencyCode.fromCode(newAcc.currency_code)
            require(newCurrency == amount.currency) {
                "Transaction currency must match account currency"
            }
            val newType = AccountType.fromString(newAcc.account_type)
            val applyDelta = balanceDelta(newType, kind, amount.minorUnits)
            db.pocketPilotQueries.updateAccountBalance(
                current_balance_minor = newAcc.current_balance_minor + applyDelta,
                updated_at_epoch_ms = now,
                id = newAcc.id,
            )

            db.pocketPilotQueries.updateTransaction(
                account_id = accountId,
                category_id = categoryId,
                subcategory = subcategory?.trim()?.takeIf { it.isNotEmpty() },
                kind = kind.name,
                amount_minor = amount.minorUnits,
                currency_code = amount.currency.code,
                title = cleanTitle,
                notes = notes.trim(),
                tags_csv = tagsCsv,
                occurred_at_epoch_ms = occurredAtEpochMs,
                duplicate_fingerprint = fingerprint,
                updated_at_epoch_ms = now,
                id = transactionId,
            )
        }
    }

    override suspend fun deleteTransaction(transactionId: String) {
        val now = Clock.System.now().toEpochMilliseconds()
        db.transaction {
            val existing = db.pocketPilotQueries.selectTransactionById(transactionId).executeAsOneOrNull()
                ?: return@transaction
            val acc = db.pocketPilotQueries.selectAccountById(existing.account_id).executeAsOneOrNull()
            if (acc != null) {
                val accType = AccountType.fromString(acc.account_type)
                val kind = TransactionKind.fromString(existing.kind)
                val revertDelta = -balanceDelta(accType, kind, existing.amount_minor)
                db.pocketPilotQueries.updateAccountBalance(
                    current_balance_minor = acc.current_balance_minor + revertDelta,
                    updated_at_epoch_ms = now,
                    id = acc.id,
                )
            }
            db.pocketPilotQueries.deleteTransactionById(transactionId)
        }
        syncCoordinator.enqueue(
            entityType = SyncEntityType.TRANSACTION,
            entityId = transactionId,
            operationType = SyncOpType.DELETE,
            payloadJson = """{"id":"$transactionId","deleted":true}""",
            nowEpochMs = now,
        )
    }

    override suspend fun findPotentialDuplicates(
        accountId: String,
        kind: TransactionKind,
        amount: Money,
        title: String,
        occurredAtEpochMs: Long,
    ): List<TransactionItem> {
        val fp = computeFingerprint(accountId, kind, amount, title.trim(), occurredAtEpochMs)
        val matches = db.pocketPilotQueries.selectTransactionsByFingerprint(fp).executeAsList()
        return matches.map { row ->
            TransactionItem(
                id = row.id,
                accountId = row.account_id,
                accountName = "",
                categoryId = row.category_id,
                categoryName = "",
                categoryColorHex = 0xFF10B981L,
                subcategory = row.subcategory,
                kind = TransactionKind.fromString(row.kind),
                amount = Money(row.amount_minor, CurrencyCode.fromCode(row.currency_code)),
                title = row.title,
                notes = row.notes,
                tags = emptyList(),
                occurredAtEpochMs = row.occurred_at_epoch_ms,
                duplicateFingerprint = row.duplicate_fingerprint,
            )
        }
    }

    override fun exportTransactionsCsv(transactions: List<TransactionItem>): String {
        val header = "id,title,kind,amount,currency,account,category,subcategory,tags,notes,occurred_at_epoch_ms"
        val rows = transactions.joinToString("\n") { tx ->
            listOf(
                tx.id,
                csvEscape(tx.title),
                tx.kind.name,
                tx.amount.minorUnits.toString(),
                tx.amount.currency.code,
                csvEscape(tx.accountName),
                csvEscape(tx.categoryName),
                csvEscape(tx.subcategory ?: ""),
                csvEscape(tx.tags.joinToString(";")),
                csvEscape(tx.notes),
                tx.occurredAtEpochMs.toString(),
            ).joinToString(",")
        }
        return if (rows.isEmpty()) header else "$header\n$rows"
    }

    private fun balanceDelta(
        accountType: AccountType,
        kind: TransactionKind,
        amountMinor: Long,
    ): Long = if (accountType.isLiability) {
        when (kind) {
            TransactionKind.EXPENSE -> amountMinor
            TransactionKind.INCOME -> -amountMinor
        }
    } else {
        when (kind) {
            TransactionKind.INCOME -> amountMinor
            TransactionKind.EXPENSE -> -amountMinor
        }
    }

    private fun computeFingerprint(
        accountId: String,
        kind: TransactionKind,
        amount: Money,
        title: String,
        occurredAtEpochMs: Long,
    ): String {
        val dayBucket = occurredAtEpochMs / 86_400_000L
        return "$accountId|${kind.name}|${amount.minorUnits}|${amount.currency.code}|${title.lowercase()}|$dayBucket"
    }

    private fun csvEscape(raw: String): String {
        val escaped = raw.replace("\"", "\"\"")
        return "\"$escaped\""
    }
}
