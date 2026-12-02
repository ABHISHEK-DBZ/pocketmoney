package com.pocketpilot.feature.notifications

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.pocketpilot.core.ui.components.EmptyState
import com.pocketpilot.core.ui.components.FilterBar
import com.pocketpilot.core.ui.components.NotificationItem
import com.pocketpilot.core.ui.components.OfflineStatusBanner
import com.pocketpilot.core.ui.components.PocketPilotCard
import com.pocketpilot.core.ui.components.SecondaryButton
import com.pocketpilot.core.ui.theme.PocketPilotThemeTokens
import com.pocketpilot.domain.notifications.AppNotificationItem

@Composable
fun NotificationCentreScreen(
    notifications: List<AppNotificationItem>,
    platformCapabilityMessage: String,
    notificationsEnabled: Boolean,
    onMarkRead: (String) -> Unit,
    onMarkAllRead: () -> Unit,
    onOpenDeepLink: (String) -> Unit,
    onTestLocalReminders: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = PocketPilotThemeTokens.colors
    val unreadCount = notifications.count { !it.isRead }

    LazyColumn(
        modifier = modifier.fillMaxSize().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Notification Centre", style = MaterialTheme.typography.headlineMedium, color = colors.textPrimary)
                    Text(
                        text = if (unreadCount > 0) "$unreadCount unread alert(s)" else "All caught up",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textMuted,
                    )
                }
                if (unreadCount > 0) {
                    SecondaryButton(text = "Mark all read", onClick = onMarkAllRead)
                }
            }
        }

        item {
            OfflineStatusBanner(
                statusLabel = if (notificationsEnabled) "Platform Notification Status" else "In-App Alerts Only",
                detail = "$platformCapabilityMessage Push service not configured (local reminders & in-app alerts only).",
                isWarning = !notificationsEnabled,
            )
        }

        item {
            PocketPilotCard(containerColor = colors.elevatedSurface) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SecondaryButton(text = "Sync OS Reminders", onClick = onTestLocalReminders, modifier = Modifier.weight(1f))
                    SecondaryButton(text = "Alert Settings", onClick = onOpenSettings, modifier = Modifier.weight(1f))
                }
            }
        }

        if (notifications.isEmpty()) {
            item {
                EmptyState(
                    title = "No notifications yet",
                    description = "Upcoming bills, overdue reminders, budget 80%/100% alerts, savings milestones, and sync conflicts appear here automatically.",
                    icon = Icons.Outlined.NotificationsOff,
                )
            }
        } else {
            items(notifications, key = { it.id }) { item ->
                NotificationItem(
                    title = item.title,
                    message = item.message,
                    typeLabel = item.type.label,
                    timestampLabel = if (item.isRead) "Read" else "Unread",
                    isRead = item.isRead,
                    isUrgent = item.type.isUrgent,
                    onOpen = {
                        onMarkRead(item.id)
                        onOpenDeepLink(item.deepLink)
                    },
                    onMarkRead = { onMarkRead(item.id) },
                )
            }
        }

        item { Spacer(modifier = Modifier.height(24.dp)) }
    }
}
