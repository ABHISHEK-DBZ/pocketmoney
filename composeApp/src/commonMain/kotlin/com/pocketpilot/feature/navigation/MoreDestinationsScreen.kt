package com.pocketpilot.feature.navigation

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.pocketpilot.core.ui.components.MetricBadge
import com.pocketpilot.core.ui.components.PocketPageHeader
import com.pocketpilot.core.ui.components.PocketPilotCard
import com.pocketpilot.core.ui.components.PocketResponsivePage
import com.pocketpilot.core.ui.motion.PocketPhysicsReveal
import com.pocketpilot.core.ui.theme.PocketPilotThemeTokens

/**
 * Visual Bento Hub organizing all 12 secondary modules cleanly:
 * - Featured AI & Voice bento strip
 * - Money Planning 2x2 grid
 * - Data & Health 3-tile row
 * - App & Security grouped card
 */
@Composable
fun MoreDestinationsScreen(
    unreadNotificationsCount: Int,
    demoModeEnabled: Boolean,
    onNavigate: (PocketPilotDestination) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = PocketPilotThemeTokens.colors

    PocketResponsivePage(
        modifier = modifier,
        verticalSpacing = 16.dp,
    ) {
        item(key = "hub_header") {
            PocketPageHeader(
                title = "Hub",
                subtitle = "Smart tools, planning & controls",
            )
        }

        // 1. Featured AI & Voice Bento Strip
        item(key = "ai_strip") {
            PocketPhysicsReveal(index = 1) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                FeaturedBentoTile(
                    title = "AI Assistant",
                    subtitle = "Private copilot",
                    icon = PocketPilotDestination.AI_ASSISTANT.icon,
                    gradient = listOf(Color(0xFF0E3E2A), Color(0xFF1A6D48)),
                    onClick = { onNavigate(PocketPilotDestination.AI_ASSISTANT) },
                    modifier = Modifier.weight(1f),
                )
                FeaturedBentoTile(
                    title = "Voice Entry",
                    subtitle = "Speak to log",
                    icon = PocketPilotDestination.VOICE_ENTRY.icon,
                    gradient = listOf(Color(0xFF132D4F), Color(0xFF20548F)),
                    onClick = { onNavigate(PocketPilotDestination.VOICE_ENTRY) },
                    modifier = Modifier.weight(1f),
                )
            }
            }
        }

        // 2. Money Planning (2x2 Bento Grid)
        item(key = "planning_section") {
            PocketPhysicsReveal(index = 2) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "PLANNING",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = colors.textMuted,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    BentoGridCard(
                        title = "Budgets",
                        subtitle = "Monthly limits",
                        icon = PocketPilotDestination.BUDGETS.icon,
                        accent = colors.emeraldAccent,
                        onClick = { onNavigate(PocketPilotDestination.BUDGETS) },
                        modifier = Modifier.weight(1f),
                    )
                    BentoGridCard(
                        title = "Savings Goals",
                        subtitle = "Track targets",
                        icon = PocketPilotDestination.SAVINGS_GOALS.icon,
                        accent = colors.incomeGreen,
                        onClick = { onNavigate(PocketPilotDestination.SAVINGS_GOALS) },
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    BentoGridCard(
                        title = "Bills & Subs",
                        subtitle = "Recurring due",
                        icon = PocketPilotDestination.BILLS.icon,
                        accent = colors.warningAmber,
                        onClick = { onNavigate(PocketPilotDestination.BILLS) },
                        modifier = Modifier.weight(1f),
                    )
                    BentoGridCard(
                        title = "Simulator",
                        subtitle = "What-if plans",
                        icon = PocketPilotDestination.SIMULATOR.icon,
                        accent = colors.infoBlue,
                        onClick = { onNavigate(PocketPilotDestination.SIMULATOR) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            }
        }

        // 3. Data & Health (3-column compact tiles)
        item(key = "data_section") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "DATA & HEALTH",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = colors.textMuted,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    CompactBentoTile(
                        title = "CSV Import",
                        icon = PocketPilotDestination.CSV_IMPORT.icon,
                        accent = colors.infoBlue,
                        onClick = { onNavigate(PocketPilotDestination.CSV_IMPORT) },
                        modifier = Modifier.weight(1f),
                    )
                    CompactBentoTile(
                        title = "Wellness",
                        icon = PocketPilotDestination.WELLNESS.icon,
                        accent = colors.incomeGreen,
                        onClick = { onNavigate(PocketPilotDestination.WELLNESS) },
                        modifier = Modifier.weight(1f),
                    )
                    CompactBentoTile(
                        title = "Bank Links",
                        icon = PocketPilotDestination.BANK_CONNECTIONS.icon,
                        accent = colors.emeraldAccent,
                        onClick = { onNavigate(PocketPilotDestination.BANK_CONNECTIONS) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        // 4. Account & App Grouped Card
        item(key = "app_section") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "APP & SECURITY",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = colors.textMuted,
                )
                PocketPilotCard(modifier = Modifier.fillMaxWidth()) {
                    GroupedHubRow(
                        title = "Notifications",
                        subtitle = if (unreadNotificationsCount > 0) "$unreadNotificationsCount unread" else "Alerts & reminders",
                        icon = PocketPilotDestination.NOTIFICATIONS.icon,
                        accent = if (unreadNotificationsCount > 0) colors.expenseCoral else colors.emeraldAccent,
                        badge = if (unreadNotificationsCount > 0) unreadNotificationsCount.toString() else null,
                        onClick = { onNavigate(PocketPilotDestination.NOTIFICATIONS) },
                    )
                    HorizontalDivider(color = colors.cardBorder.copy(alpha = 0.6f))
                    GroupedHubRow(
                        title = "Security & Privacy",
                        subtitle = "PIN lock & encrypted backup",
                        icon = PocketPilotDestination.SECURITY.icon,
                        accent = colors.infoBlue,
                        badge = null,
                        onClick = { onNavigate(PocketPilotDestination.SECURITY) },
                    )
                    HorizontalDivider(color = colors.cardBorder.copy(alpha = 0.6f))
                    GroupedHubRow(
                        title = "Settings",
                        subtitle = "Theme, ambience & currency",
                        icon = PocketPilotDestination.SETTINGS.icon,
                        accent = colors.emeraldAccent,
                        badge = null,
                        onClick = { onNavigate(PocketPilotDestination.SETTINGS) },
                    )
                }
            }
        }
    }
}

@Composable
private fun FeaturedBentoTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    gradient: List<Color>,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .height(114.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(Brush.linearGradient(gradient))
            .clickable(onClick = onClick)
            .padding(16.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Surface(
                shape = CircleShape,
                color = Color.White.copy(alpha = 0.18f),
                modifier = Modifier.size(36.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.78f),
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun BentoGridCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = PocketPilotThemeTokens.colors
    PocketPilotCard(
        modifier = modifier,
        onClick = onClick,
    ) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = accent.copy(alpha = 0.14f),
            modifier = Modifier.size(38.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
            color = colors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.labelSmall,
            color = colors.textMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun CompactBentoTile(
    title: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = PocketPilotThemeTokens.colors
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = colors.deepSurface,
        border = BorderStroke(1.dp, colors.cardBorder),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(vertical = 14.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Surface(
                shape = CircleShape,
                color = accent.copy(alpha = 0.14f),
                modifier = Modifier.size(38.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = title, tint = accent, modifier = Modifier.size(19.dp))
                }
            }
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = colors.textPrimary,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun GroupedHubRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    badge: String?,
    onClick: () -> Unit,
) {
    val colors = PocketPilotThemeTokens.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = accent.copy(alpha = 0.14f),
                modifier = Modifier.size(36.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(19.dp))
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(subtitle, style = MaterialTheme.typography.labelSmall, color = colors.textMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            if (badge != null) {
                MetricBadge(text = badge, containerColor = colors.expenseCoral, contentColor = colors.expenseCoral)
            }
            Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = "Open $title", tint = colors.textMuted)
        }
    }
}
