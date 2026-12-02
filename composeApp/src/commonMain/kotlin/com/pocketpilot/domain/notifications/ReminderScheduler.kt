package com.pocketpilot.domain.notifications

import com.pocketpilot.domain.bills.BillDisplayStatus
import com.pocketpilot.domain.bills.BillItem
import com.pocketpilot.domain.bills.BillsSubscriptionsEngine
import com.pocketpilot.domain.bills.SubscriptionItem
import com.pocketpilot.domain.bills.SubscriptionStatus
import kotlinx.datetime.TimeZone

data class ScheduledReminder(
    val dedupKey: String,
    val title: String,
    val body: String,
    val triggerAtEpochMs: Long,
)

sealed interface ReminderScheduleResult {
    data class Scheduled(val count: Int) : ReminderScheduleResult
    data class PermissionDenied(val reason: String) : ReminderScheduleResult
    data class Unsupported(val reason: String) : ReminderScheduleResult
}

object ReminderPlanner {

    private const val DAY_MS = 86_400_000L

    fun planReminders(
        bills: List<BillItem>,
        subscriptions: List<SubscriptionItem>,
        nowEpochMs: Long,
        timeZone: TimeZone = TimeZone.UTC,
    ): List<ScheduledReminder> {
        val seenKeys = HashSet<String>()
        val planned = mutableListOf<ScheduledReminder>()

        bills.filter { !it.isArchived && !it.isPaid && it.reminderEnabled }.forEach { bill ->
            val status = BillsSubscriptionsEngine.computeBillStatus(bill, nowEpochMs, timeZone)
            val triggerMs = (bill.dueAtEpochMs - bill.reminderLeadDays * DAY_MS).coerceAtLeast(nowEpochMs)
            val key = "bill|${bill.id}|${bill.dueAtEpochMs}"
            if (seenKeys.add(key)) {
                val prefix = if (status == BillDisplayStatus.OVERDUE) "Overdue Bill" else "Upcoming Bill"
                planned.add(
                    ScheduledReminder(
                        dedupKey = key,
                        title = "$prefix: ${bill.title}",
                        body = "${bill.amount.format()} due (${bill.billType.label})",
                        triggerAtEpochMs = triggerMs,
                    ),
                )
            }
        }

        subscriptions.filter { it.status == SubscriptionStatus.ACTIVE && it.reminderEnabled }.forEach { sub ->
            val triggerMs = (sub.nextBillingEpochMs - sub.reminderLeadDays * DAY_MS).coerceAtLeast(nowEpochMs)
            val key = "sub|${sub.id}|${sub.nextBillingEpochMs}"
            if (seenKeys.add(key)) {
                planned.add(
                    ScheduledReminder(
                        dedupKey = key,
                        title = "Subscription Renewal: ${sub.name}",
                        body = "${sub.amount.format()} (${sub.cycle.label})",
                        triggerAtEpochMs = triggerMs,
                    ),
                )
            }
        }

        return planned.sortedBy { it.triggerAtEpochMs }
    }
}

expect object ReminderScheduler {
    suspend fun scheduleReminders(reminders: List<ScheduledReminder>): ReminderScheduleResult
}
