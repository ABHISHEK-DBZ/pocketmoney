package com.pocketpilot.domain.simulator

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.pocketpilot.core.money.CurrencyCode
import com.pocketpilot.core.money.Money
import com.pocketpilot.data.db.DatabaseFactory
import com.pocketpilot.data.repository.SqlDelightFinanceRepository
import com.pocketpilot.domain.goals.GoalPriority
import com.pocketpilot.domain.goals.GoalTemplate
import com.pocketpilot.domain.model.AccountType
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import java.util.Properties
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class WhatIfSimulatorTest {

    private val inr = CurrencyCode.INR
    private val baseline = SimulatorBaseline(
        currency = inr,
        availableBalance = Money.ofMajor(100_000, inr),
        monthlyIncome = Money.ofMajor(80_000, inr),
        monthlyExpenses = Money.ofMajor(50_000, inr),
        reserveBuffer = Money.ofMajor(30_000, inr),
    )

    @Test
    fun simulatesSavingsExpenseIncreaseIncomeDropPurchaseAndEmergencyFund() {
        val savings = WhatIfSimulator.simulateMonthlySavings(baseline, Money.ofMajor(25_000, inr), Money.ofMajor(100_000, inr))
        assertTrue(savings.isEstimate)
        assertEquals(6, savings.projectionChart.size)
        assertTrue(savings.explanation.contains("4 month"))

        val expUp = WhatIfSimulator.simulateExpenseIncrease(baseline, 2_000) // +20% -> 60k exp, 20k savings
        assertEquals(Money.ofMajor(20_000, inr), expUp.simulatedMetric)

        val incDrop = WhatIfSimulator.simulateIncomeReduction(baseline, 5_000) // -50% -> 40k inc, -10k deficit
        assertNotNull(incDrop.warningMessage)

        val purchase = WhatIfSimulator.simulateLargePurchase(baseline, Money.ofMajor(80_000, inr))
        assertEquals(Money.ofMajor(20_000, inr), purchase.simulatedMetric)
        assertNotNull(purchase.warningMessage) // below 30k reserve

        val emergency = WhatIfSimulator.simulateEmergencyFund(baseline, 6, Money.ofMajor(100_000, inr))
        assertEquals(Money.ofMajor(300_000, inr), emergency.simulatedMetric)
        assertEquals(Money.ofMajor(200_000, inr), emergency.deltaMetric)
    }

    @Test
    fun rejectsCurrencyMismatchAndNegativeValues() {
        assertFailsWith<IllegalArgumentException> {
            WhatIfSimulator.simulateLargePurchase(baseline, Money.ofMajor(500, CurrencyCode.USD))
        }
        assertFailsWith<IllegalArgumentException> {
            WhatIfSimulator.simulateMonthlySavings(baseline, Money(-100L, inr), Money.ofMajor(1_000, inr))
        }
    }

    @Test
    fun runningSimulationsNeverModifiesDatabaseRecords() = runTest {
        val props = Properties().apply { put("foreign_keys", "true") }
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, props)
        val db = DatabaseFactory.createDatabase(driver)
        val repo = SqlDelightFinanceRepository(db)
        repo.createAccount("Savings", AccountType.SAVINGS, Money.ofMajor(100_000, inr))
        val goal = repo.createSavingsGoal(
            title = "Laptop",
            description = "",
            template = GoalTemplate.LAPTOP,
            targetAmount = Money.ofMajor(100_000, inr),
            plannedContribution = Money.ofMajor(10_000, inr),
            priority = GoalPriority.HIGH,
        )

        val balanceBefore = repo.observeAccounts().first().single().currentBalance
        WhatIfSimulator.simulateGoalProjection(goal, emptyList(), Money.ofMajor(25_000, inr), 1_700_000_000_000L)
        val balanceAfter = repo.observeAccounts().first().single().currentBalance
        assertEquals(balanceBefore, balanceAfter)
    }
}
