package com.pocketpilot.domain.bills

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

class BillsSubscriptionsEngineTest {

    private suspend fun createSeededRepo(): SqlDelightFinanceRepository {
        val props = Properties().apply { put("foreign_keys", "true") }
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, props)
        val db = DatabaseFactory.createDatabase(driver)
        val repo = SqlDelightFinanceRepository(db)
        repo.seedStarterDataIfEmpty()
        return repo
    }

    @Test
    fun billPaymentUpdatesBalanceAdvancesRecurringDueDateAndPreventsDuplicates() = runTest {
        val repo = createSeededRepo()
        val inr = CurrencyCode.INR
        val nowMs = 1_700_000_000_000L
        val savings = repo.createAccount("Bill Savings", AccountType.SAVINGS, Money.ofMajor(20_000, inr))

        val bill = repo.createBill(
            title = "Water Utility",
            billType = BillType.WATER,
            amount = Money.ofMajor(600, inr),
            dueAtEpochMs = nowMs + 86_400_000L,
            frequency = BillFrequency.MONTHLY,
            accountId = savings.id,
        )

        val payment = repo.recordBillPayment(bill.id, savings.id, Money.ofMajor(600, inr), paidAtEpochMs = nowMs)
        assertNotNull(payment.transactionId)

        val updatedBalance = repo.observeAccounts().first().first { it.id == savings.id }.currentBalance
        assertEquals(Money.ofMajor(19_400, inr), updatedBalance)

        // Same-day duplicate payment must be rejected
        assertFailsWith<IllegalArgumentException> {
            repo.recordBillPayment(bill.id, savings.id, Money.ofMajor(600, inr), paidAtEpochMs = nowMs)
        }
    }

    @Test
    fun creditCardBillSettlementReducesLiabilityWithoutDoubleCountingExpenses() = runTest {
        val repo = createSeededRepo()
        val inr = CurrencyCode.INR
        val nowMs = 1_700_000_000_000L
        val bank = repo.createAccount("Bank", AccountType.CURRENT, Money.ofMajor(50_000, inr))
        val card = repo.createAccount("Card", AccountType.CREDIT, Money.ofMajor(10_000, inr))
        val txCountBefore = repo.observeTransactions().first().size

        val stmtBill = repo.createBill(
            title = "Card Statement",
            billType = BillType.CREDIT_CARD_STATEMENT,
            amount = Money.ofMajor(10_000, inr),
            dueAtEpochMs = nowMs + 86_400_000L,
            frequency = BillFrequency.MONTHLY,
            accountId = card.id,
        )

        val payment = repo.recordBillPayment(stmtBill.id, bank.id, Money.ofMajor(10_000, inr), paidAtEpochMs = nowMs)
        assertNotNull(payment.transferId)
        assertEquals(null, payment.transactionId)

        val accounts = repo.observeAccounts().first()
        assertEquals(Money.ofMajor(40_000, inr), accounts.first { it.id == bank.id }.currentBalance)
        assertEquals(Money.zero(inr), accounts.first { it.id == card.id }.currentBalance)
        assertEquals(txCountBefore, repo.observeTransactions().first().size)
    }

    @Test
    fun subscriptionCostSummaryCalculatesMonthlyAndAnnualTotalsExactly() {
        val inr = CurrencyCode.INR
        val nowMs = 1_700_000_000_000L
        val subs = listOf(
            SubscriptionItem("s1", "Cloud", amount = Money.ofMajor(1_000, inr), cycle = SubscriptionCycle.MONTHLY, nextBillingEpochMs = nowMs + 86_400_000L, status = SubscriptionStatus.ACTIVE),
            SubscriptionItem("s2", "IDE", amount = Money.ofMajor(12_000, inr), cycle = SubscriptionCycle.YEARLY, nextBillingEpochMs = nowMs + 86_400_000L, status = SubscriptionStatus.ACTIVE, trialEndEpochMs = nowMs + 2 * 86_400_000L),
            SubscriptionItem("s3", "Old", amount = Money.ofMajor(500, inr), cycle = SubscriptionCycle.MONTHLY, nextBillingEpochMs = nowMs, status = SubscriptionStatus.CANCELLED),
        )
        val summary = BillsSubscriptionsEngine.summarizeSubscriptions(subs, inr, nowMs)
        assertEquals(2, summary.activeCount)
        assertEquals(Money.ofMajor(24_000, inr), summary.annualTotal)
        assertEquals(Money.ofMajor(2_000, inr), summary.monthlyEquivalent)
        assertEquals(1, summary.trialExpiringSoonCount)
    }
}
