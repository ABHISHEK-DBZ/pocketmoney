package com.pocketpilot.domain.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import com.pocketpilot.MainActivity
import com.pocketpilot.R
import com.pocketpilot.data.db.AndroidDatabaseContext

actual object ReminderScheduler {
    private const val CHANNEL_ID = "pocketpilot_reminders"
    private const val CHANNEL_NAME = "Bills & Financial Reminders"

    actual suspend fun scheduleReminders(reminders: List<ScheduledReminder>): ReminderScheduleResult {
        val context: Context = runCatching { AndroidDatabaseContext.requireContext() }.getOrNull()
            ?: return ReminderScheduleResult.Unsupported("Android context not initialized.")

        if (Build.VERSION.SDK_INT >= 33) {
            val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED
            if (!granted) {
                return ReminderScheduleResult.PermissionDenied(
                    "Notification permission not granted on Android 13+; reminders remain active in-app.",
                )
            }
        }

        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return ReminderScheduleResult.Unsupported("NotificationManager unavailable.")

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                CHANNEL_NAME,
                NotificationManager.IMPORTANCE_DEFAULT,
            ).apply {
                description = "Local reminders for bills, subscriptions, and budget alerts."
            }
            manager.createNotificationChannel(channel)
        }

        val tapIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            0,
            tapIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val itemsToPost = if (reminders.isEmpty()) {
            listOf(
                ScheduledReminder(
                    dedupKey = "pocketpilot-active-check",
                    title = "PocketPilot AI Alerts Active",
                    body = "Bill reminders and budget alerts are enabled on this device.",
                    triggerAtEpochMs = System.currentTimeMillis(),
                ),
            )
        } else {
            reminders.take(5)
        }

        var posted = 0
        itemsToPost.forEach { reminder ->
            val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                android.app.Notification.Builder(context, CHANNEL_ID)
            } else {
                @Suppress("DEPRECATION")
                android.app.Notification.Builder(context)
            }
            val notification = builder
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentTitle(reminder.title)
                .setContentText(reminder.body)
                .setContentIntent(pendingIntent)
                .setAutoCancel(true)
                .build()
            manager.notify(reminder.dedupKey.hashCode(), notification)
            posted++
        }

        return ReminderScheduleResult.Scheduled(posted)
    }
}
