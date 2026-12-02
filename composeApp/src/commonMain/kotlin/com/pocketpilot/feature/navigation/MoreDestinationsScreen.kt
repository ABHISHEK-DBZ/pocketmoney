package com.pocketpilot.feature.navigation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.pocketpilot.core.ui.components.MetricBadge
import com.pocketpilot.core.ui.components.PocketPilotCard
import com.pocketpilot.core.ui.theme.PocketPilotThemeTokens

@Composable
fun MoreDestinationsScreen(
    unreadNotificationsCount: Int,
    demoModeEnabled: Boolean,
    onNavigate: (PocketPilotDestination) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = PocketPilotThemeTokens.colors
    val secondaryDestinations = listOf(
        PocketPilotDestination.ACCOUNTS to "Asset & liability balances, internal transfers",
        PocketPilotDestination.SAVINGS_GOALS to "Target timelines & contribution history",
        PocketPilotDestination.BILLS to "Upcoming bills, renewals & payment logs",
        PocketPilotDestination.CSV_IMPORT to "Guided column mapping & duplicate check",
        PocketPilotDestination.AI_ASSISTANT to "Offline Layer 1 & consent-gated cloud AI",
        PocketPilotDestination.SIMULATOR to "Affordability & emergency fund scenarios",
        PocketPilotDestination.VOICE_ENTRY to "Voice or text natural-language entry",
        PocketPilotDestination.WELLNESS to "Explainable financial habit wellness score",
        PocketPilotDestination.BANK_CONNECTIONS to "Manual, CSV, demo & AA boundary",
        PocketPilotDestination.NOTIFICATIONS to "Persisted alerts, bills & budget warnings",
        PocketPilotDestination.SECURITY to "App lock, PIN, encrypted backup & sync",
        PocketPilotDestination.SETTINGS to "Profile, currency, theme & demo mode",
    )

    LazyColumn(
        modifier = modifier.fillMaxSize().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text("More Tools & Settings", style = MaterialTheme.typography.headlineMedium, color = colors.textPrimary)
                    Text("All PocketPilot AI financial modules", style = MaterialTheme.typography.bodyMedium, color = colors.textMuted)
                }
                if (demoModeEnabled) {
                    MetricBadge(text = "DEMO DATA", containerColor = colors.warningAmber, contentColor = colors.warningAmber)
                }
            }
        }

        items(secondaryDestinations, key = { it.first.name }) { (dest, subtitle) ->
            PocketPilotCard(onClick = { onNavigate(dest) }) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = colors.emeraldContainer,
                        ) {
                            Icon(
                                imageVector = dest.icon,
                                contentDescription = null,
                                tint = colors.emeraldAccent,
                                modifier = Modifier.padding(8.dp).size(20.dp),
                            )
                        }
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(dest.label, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                                if (dest == PocketPilotDestination.NOTIFICATIONS && unreadNotificationsCount > 0) {
                                    MetricBadge(
                                        text = "$unreadNotificationsCount unread",
                                        containerColor = colors.expenseCoral,
                                        contentColor = colors.expenseCoral,
                                    )
                                }
                            }
                            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = colors.textMuted)
                        }
                    }
                    Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = "Open ${dest.label}", tint = colors.textMuted)
                }
            }
        }

        item { Spacer(modifier = Modifier.height(24.dp)) }
    }
}
