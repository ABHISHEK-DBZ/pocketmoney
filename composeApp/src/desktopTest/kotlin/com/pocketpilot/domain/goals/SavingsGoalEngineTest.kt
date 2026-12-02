package com.pocketpilot.domain.goals

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.pocketpilot.core.money.CurrencyCode
import com.pocketpilot.core.money.Money
import com.pocketpilot.data.db.DatabaseFactory
import com.pocketpilot.data.repository.SqlDelightFinanceRepository
import com.pocketpilot.domain.model.AccountType
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import java.util.Properties
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class SavingsGoalEngineTest {

    private suspend fun createRepo(): SqlDelightFinanceRepository {
        val props = Properties().apply { put("foreign_keys", "true") }
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, props)
        val db = DatabaseFactory.createDatabase(driver)
        return SqlDelightFinanceRepository(db)
    }

    @Test
    fun goalCreationEditingContributionsAndCompletionWorkAtomically() = runTest {
        val repo = createRepo()
        val inr = CurrencyCode.INR
        val savings = repo.createAccount("Savings", AccountType.SAVINGS, Money.ofMajor(100_000, inr))

        val goal = repo.createSavingsGoal(
            title = "Laptop",
            description = "Work machine",
            template = GoalTemplate.LAPTOP,
            targetAmount = Money.ofMajor(50_000, inr),
            initialSavedAmount = Money.ofMajor(10_000, inr),
            plannedContribution = Money.ofMajor(10_000, inr),
            priority = GoalPriority.HIGH,
        )
        assertEquals(GoalStatus.ACTIVE, goal.status)

        // Contribution of 40,000 completes the 50,000 goal without altering account balance
        val contrib = repo.addGoalContribution(goal.id, savings.id, Money.ofMajor(40_000, inr), "Bonus")
        val updatedGoal = repo.observeSavingsGoals().first().single { it.id == goal.id }
        assertEquals(Money.ofMajor(50_000, inr), updatedGoal.currentSavedAmount)
        assertEquals(GoalStatus.COMPLETED, updatedGoal.status)
        assertEquals(Money.ofMajor(100_000, inr), repo.observeAccounts().first().single().currentBalance)

        // Removing contribution reverts saved amount and sets status back to ACTIVE
        repo.removeGoalContribution(contrib.id)
        val reverted = repo.observeSavingsGoals().first().single { it.id == goal.id }
        assertEquals(Money.ofMajor(10_000, inr), reverted.currentSavedAmount)
        assertEquals(GoalStatus.ACTIVE, reverted.status)
    }

    @Test
    fun evaluationComputesProgressMilestonesAndPausedCompletion() {
        val inr = CurrencyCode.INR
        val nowMs = 1_700_000_000_000L
        val activeGoal = SavingsGoal(
            id = "g1",
            title = "Emergency",
            targetAmount = Money.ofMajor(100_000, inr),
            currentSavedAmount = Money.ofMajor(60_000, inr),
            plannedContribution = Money.ofMajor(10_000, inr),
            status = GoalStatus.ACTIVE,
        )
        val eval = SavingsGoalEngine.evaluate(activeGoal, emptyList(), nowMs)
        assertEquals(60, eval.progressPercent)
        assertEquals(Money.ofMajor(40_000, inr), eval.remainingAmount)
        assertEquals(GoalMilestone.HALFWAY_50, eval.highestMilestone)
        assertEquals(4, eval.estimatedMonthsRemaining)
        assertNotNull(eval.estimatedCompletionEpochMs)

        val paused = activeGoal.copy(status = GoalStatus.PAUSED)
        val pausedEval = SavingsGoalEngine.evaluate(paused, emptyList(), nowMs)
        assertNull(pausedEval.estimatedMonthsRemaining)
        assertEquals("Paused", pausedEval.estimatedCompletionLabel)
    }

    @Test
    fun contributionCurrencyMismatchIsRejected() = runTest {
        val repo = createRepo()
        val inrAcc = repo.createAccount("INR", AccountType.SAVINGS, Money.ofMajor(10_000, CurrencyCode.INR))
        val usdGoal = repo.createSavingsGoal(
            title = "USD Travel",
            description = "",
            template = GoalTemplate.TRAVEL,
            targetAmount = Money.ofMajor(1_000, CurrencyCode.USD),
        )

        assertFailsWith<IllegalArgumentException> {
            repo.addGoalContribution(usdGoal.id, inrAcc.id, Money.ofMajor(100, CurrencyCode.USD))
        }
    }
}
