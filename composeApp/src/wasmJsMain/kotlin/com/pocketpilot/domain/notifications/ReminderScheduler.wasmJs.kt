package com.pocketpilot.domain.notifications

actual object ReminderScheduler {
    actual suspend fun scheduleReminders(reminders: List<ScheduledReminder>): ReminderScheduleResult =
        ReminderScheduleResult.Unsupported(
            "Web Wasm does not schedule background OS notifications; ${reminders.size} reminder(s) tracked in-app.",
        )
}
