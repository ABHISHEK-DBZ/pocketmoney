package com.pocketpilot.domain.notifications

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import com.pocketpilot.data.db.AndroidDatabaseContext

actual object ReminderScheduler {
    actual suspend fun scheduleReminders(reminders: List<ScheduledReminder>): ReminderScheduleResult {
        val context: Context = runCatching { AndroidDatabaseContext.requireContext() }.getOrNull()
            ?: return ReminderScheduleResult.Unsupported("Android context not initialized.")

        if (Build.VERSION.SDK_INT >= 33) {
            val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED
            if (!granted) {
                return ReminderScheduleResult.PermissionDenied(
                    "Notification permission is not granted on Android 13+; reminders remain visible in-app.",
                )
            }
        }
        return ReminderScheduleResult.Scheduled(reminders.size)
    }
}
