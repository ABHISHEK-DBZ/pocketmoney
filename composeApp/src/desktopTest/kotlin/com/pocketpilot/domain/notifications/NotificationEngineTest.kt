package com.pocketpilot.domain.notifications

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.pocketpilot.core.money.CurrencyCode
import com.pocketpilot.core.money.Money
import com.pocketpilot.data.db.DatabaseFactory
import com.pocketpilot.data.repository.SqlDelightFinanceRepository
import com.pocketpilot.domain.bills.BillFrequency
import com.pocketpilot.domain.bills.BillItem
import com.pocketpilot.domain.bills.BillType
import com.pocketpilot.domain.bills.SubscriptionCycle
import com.pocketpilot.domain.bills.SubscriptionItem
import com.pocketpilot.domain.bills.SubscriptionStatus
import com.pocketpilot.domain.budget.BudgetAlertLevel
import com.pocketpilot.domain.budget.BudgetDefinition
import com.pocketpilot.domain.budget.BudgetEvaluation
import com.pocketpilot.domain.budget.BudgetOverview
import com.pocketpilot.domain.budget.BudgetPeriod
import com.pocketpilot.domain.sync.ConflictResolution
import com.pocketpilot.domain.sync.SyncConflictItem
import com.pocketpilot.domain.sync.SyncEntityType
import com.pocketpilot.domain.sync.SyncOpStatus
import com.pocketpilot.domain.sync.SyncOpType
import com.pocketpilot.domain.sync.SyncOperationItem
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import java.util.Properties
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class NotificationEngineTest {

    @Test
    fun evaluatesCandidatesAndPersistsWithDedupAndReadState() = runTest {
        val props = Properties().apply { put("foreign_keys", "true") }
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, props)
        val db = DatabaseFactory.createDatabase(driver)
        val repo = SqlDelightFinanceRepository(db)
        repo.seedDefaultCategoriesIfEmpty()

        val now = 1_700_000_000_000L
        val dayMs = 86_400_000L
        val bills = listOf(
            BillItem(
                id = "b1",
                title = "Electricity",
                billType = BillType.ELECTRICITY,
                amount = Money.ofMajor(1200, CurrencyCode.INR),
                dueAtEpochMs = now - dayMs,
                frequency = BillFrequency.MONTHLY,
            ),
            BillItem(
                id = "b2",
                title = "Internet",
                billType = BillType.INTERNET,
                amount = Money.ofMajor(999, CurrencyCode.INR),
                dueAtEpochMs = now + 2 * dayMs,
                frequency = BillFrequency.MONTHLY,
            ),
        )
        val subs = listOf(
            SubscriptionItem(
                id = "s1",
                name = "Cloud",
                provider = "Host",
                categoryId = null,
                categoryName = null,
                amount = Money.ofMajor(500, CurrencyCode.INR),
                cycle = SubscriptionCycle.MONTHLY,
                nextBillingEpochMs = now + dayMs,
                status = SubscriptionStatus.ACTIVE,
            ),
        )
        val budget = BudgetDefinition("bd1", "Food", "cat-food", "Food", null, BudgetPeriod.MONTHLY, Money.ofMajor(1000, CurrencyCode.INR), false, now)
        val budgetOverview = BudgetOverview(
            currency = CurrencyCode.INR,
            totalEffectiveLimit = Money.ofMajor(1000, CurrencyCode.INR),
            totalSpent = Money.ofMajor(900, CurrencyCode.INR),
            totalRemaining = Money.ofMajor(100, CurrencyCode.INR),
            overallUtilizationBasisPoints = 9_000,
            warningCount = 1,
            exceededCount = 0,
            evaluations = listOf(
                BudgetEvaluation(
                    definition = budget,
                    effectiveLimit = Money.ofMajor(1000, CurrencyCode.INR),
                    rolloverBonus = Money.zero(CurrencyCode.INR),
                    spent = Money.ofMajor(900, CurrencyCode.INR),
                    remaining = Money.ofMajor(100, CurrencyCode.INR),
                    previousPeriodSpent = Money.zero(CurrencyCode.INR),
                    utilizationBasisPoints = 9_000,
                    alertLevel = BudgetAlertLevel.WARNING_80,
                    recommendation = "Slow down",
                ),
            ),
        )
        val syncOps = listOf(
            SyncOperationItem("op1", SyncEntityType.TRANSACTION, "tx1", SyncOpType.UPSERT, 1L, "{}", "k1", SyncOpStatus.FAILED, 1, now, "NETWORK", now, now),
        )
        val conflicts = listOf(
            SyncConflictItem("c1", "op1", SyncEntityType.TRANSACTION, "tx1", 1L, 2L, "local", "remote", ConflictResolution.OPEN, null, now),
        )

        val candidates = NotificationEngine.evaluateCandidates(
            bills = bills,
            subscriptions = subs,
            budgetOverview = budgetOverview,
            goalEvaluations = emptyList(),
            syncOperations = syncOps,
            syncConflicts = conflicts,
            leadDays = 3,
            nowEpochMs = now,
        )
        assertEquals(6, candidates.size)

        repo.syncNotifications(candidates)
        repo.syncNotifications(candidates) // Duplicate call must not create duplicates

        val stored = repo.observeNotifications().first()
        assertEquals(6, stored.size)
        assertEquals(6, stored.count { !it.isRead })

        repo.markNotificationRead(stored.first().id)
        val afterOneRead = repo.observeNotifications().first()
        assertEquals(5, afterOneRead.count { !it.isRead })

        repo.markAllNotificationsRead()
        val afterAllRead = repo.observeNotifications().first()
        assertEquals(0, afterAllRead.count { !it.isRead })
    }

    @Test
    fun desktopReminderSchedulerReportsHonestUnsupportedFallback() = runTest {
        val result = ReminderScheduler.scheduleReminders(
            listOf(ScheduledReminder("k1", "Rent", "Due soon", 1_700_000_000_000L)),
        )
        assertTrue(result is ReminderScheduleResult.Unsupported)
    }
}
