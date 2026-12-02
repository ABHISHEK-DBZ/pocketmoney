package com.pocketpilot.domain.notifications

import com.pocketpilot.core.money.CurrencyCode
import com.pocketpilot.core.money.Money
import com.pocketpilot.domain.bills.BillFrequency
import com.pocketpilot.domain.bills.BillItem
import com.pocketpilot.domain.bills.BillType
import com.pocketpilot.domain.bills.SubscriptionCycle
import com.pocketpilot.domain.bills.SubscriptionItem
import com.pocketpilot.domain.bills.SubscriptionStatus
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ReminderPlannerTest {

    @Test
    fun plansDeduplicatedRemindersAndRespectsPaidOrPausedStates() = runTest {
        val inr = CurrencyCode.INR
        val nowMs = 1_700_000_000_000L
        val bills = listOf(
            BillItem("b1", "Rent", BillType.RENT, Money.ofMajor(15_000, inr), nowMs + 5 * 86_400_000L, BillFrequency.MONTHLY, isPaid = false, reminderEnabled = true),
            BillItem("b2", "Paid Bill", BillType.WATER, Money.ofMajor(300, inr), nowMs + 2 * 86_400_000L, BillFrequency.MONTHLY, isPaid = true, reminderEnabled = true),
        )
        val subs = listOf(
            SubscriptionItem("s1", "Music", amount = Money.ofMajor(199, inr), cycle = SubscriptionCycle.MONTHLY, nextBillingEpochMs = nowMs + 4 * 86_400_000L, status = SubscriptionStatus.ACTIVE, reminderEnabled = true),
            SubscriptionItem("s2", "Paused", amount = Money.ofMajor(999, inr), cycle = SubscriptionCycle.MONTHLY, nextBillingEpochMs = nowMs + 4 * 86_400_000L, status = SubscriptionStatus.PAUSED, reminderEnabled = true),
        )

        val planned = ReminderPlanner.planReminders(bills, subs, nowMs)
        assertEquals(2, planned.size)
        assertTrue(planned.any { it.title.contains("Rent") })
        assertTrue(planned.any { it.title.contains("Music") })

        val result = ReminderScheduler.scheduleReminders(planned)
        assertTrue(result is ReminderScheduleResult.Unsupported)
    }
}
