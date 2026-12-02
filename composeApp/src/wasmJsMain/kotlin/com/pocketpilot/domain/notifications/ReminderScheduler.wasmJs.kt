package com.pocketpilot.domain.notifications

private fun hasBrowserNotificationSupport(): Boolean =
    js("""typeof window !== 'undefined' && window.isSecureContext === true && 'Notification' in window && 'serviceWorker' in navigator""")

private fun browserNotificationPermission(): String =
    js("""(typeof window !== 'undefined' && 'Notification' in window) ? Notification.permission : 'unsupported'""")

actual object ReminderScheduler {
    actual suspend fun scheduleReminders(reminders: List<ScheduledReminder>): ReminderScheduleResult {
        if (!hasBrowserNotificationSupport()) {
            return ReminderScheduleResult.Unsupported(
                "Web background notifications require HTTPS + Service Worker; ${reminders.size} reminder(s) tracked in-app.",
            )
        }
        return when (browserNotificationPermission()) {
            "denied" -> ReminderScheduleResult.PermissionDenied(
                "Browser notification permission denied; reminders remain tracked in-app.",
            )
            "default" -> ReminderScheduleResult.PermissionDenied(
                "Browser notification permission not yet granted; enable from Notification Settings.",
            )
            else -> ReminderScheduleResult.Unsupported(
                "No Service Worker registered for background web push; ${reminders.size} reminder(s) tracked in-app.",
            )
        }
    }
}
