package com.pocketpilot.domain.notifications

actual object ReminderScheduler {
    actual suspend fun scheduleReminders(reminders: List<ScheduledReminder>): ReminderScheduleResult =
        ReminderScheduleResult.Unsupported(
            "Desktop JVM does not schedule OS push notifications; ${reminders.size} reminder(s) are tracked in-app.",
        )
}
