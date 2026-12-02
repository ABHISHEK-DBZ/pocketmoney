package com.pocketpilot.domain.notifications

actual object ReminderScheduler {
    actual suspend fun scheduleReminders(reminders: List<ScheduledReminder>): ReminderScheduleResult =
        ReminderScheduleResult.Unsupported(
            "iOS UNUserNotificationCenter scheduling requires macOS/Xcode setup; ${reminders.size} reminder(s) tracked in-app.",
        )
}
