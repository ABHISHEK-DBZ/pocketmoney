package com.pocketpilot.core.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pocketpilot.core.ui.motion.pocketSpringPress
import com.pocketpilot.core.ui.theme.PocketPilotThemeTokens
import com.pocketpilot.feature.navigation.PocketPilotDestination

private val WEB_SIDEBAR_DESTINATIONS = listOf(
    PocketPilotDestination.HOME,
    PocketPilotDestination.ACCOUNTS,
    PocketPilotDestination.TRANSACTIONS,
    PocketPilotDestination.BUDGETS,
    PocketPilotDestination.SAVINGS_GOALS,
    PocketPilotDestination.ANALYTICS,
    PocketPilotDestination.BILLS,
    PocketPilotDestination.AI_ASSISTANT,
    PocketPilotDestination.SIMULATOR,
    PocketPilotDestination.CSV_IMPORT,
    PocketPilotDestination.SECURITY,
    PocketPilotDestination.SETTINGS,
)

/**
 * Dedicated SaaS Web Workspace Shell inspired by modern fintech web apps:
 * - Full-width top utility bar with workspace pill, Wellness progress chip, Search, Quick Add CTA, and Avatar.
 * - Fixed left sidebar with soft active pill and bottom "What's New" quick-jump card.
 * - Floating bottom-right AI Copilot trigger.
 */
@Composable
fun WebWorkspaceShell(
    selectedDestination: PocketPilotDestination,
    profileName: String,
    wellnessScore: Int,
    unreadNotificationsCount: Int,
    syncState: SyncDisplayState,
    darkTheme: Boolean,
    snackbarHostState: SnackbarHostState,
    onNavigate: (PocketPilotDestination) -> Unit,
    onOpenSearch: () -> Unit,
    onQuickAdd: () -> Unit,
    onToggleTheme: () -> Unit,
    content: @Composable () -> Unit,
) {
    val colors = PocketPilotThemeTokens.colors
    var mobileDrawerOpen by remember { mutableStateOf(false) }

    val workspaceLabel = profileName.trim().ifBlank { "Personal" }
    val initials = workspaceLabel
        .split(" ")
        .filter { it.isNotBlank() }
        .take(2)
        .joinToString("") { it.first().uppercaseChar().toString() }
        .ifBlank { "PP" }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.midnightBackground),
    ) {
        val showPersistentSidebar = maxWidth >= 900.dp
        val showCenterProgress = maxWidth >= 980.dp
        val showSyncChip = maxWidth >= 760.dp

        Scaffold(
            containerColor = colors.midnightBackground,
            snackbarHost = { SnackbarHost(snackbarHostState) { PocketSnackbar(it) } },
            topBar = {
                Surface(
                    modifier = Modifier.fillMaxWidth().height(58.dp),
                    color = colors.deepSurface,
                ) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            // Left: Brand + Workspace selector + Sync pill
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                if (!showPersistentSidebar) {
                                    IconButton(onClick = { mobileDrawerOpen = !mobileDrawerOpen }) {
                                        Icon(Icons.Outlined.Menu, contentDescription = "Menu", tint = colors.textPrimary)
                                    }
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.clickable { onNavigate(PocketPilotDestination.HOME) },
                                ) {
                                    PocketPilotBrandMark(size = 28.dp)
                                    Text(
                                        text = "PocketPilot.",
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 17.sp,
                                        ),
                                        color = colors.textPrimary,
                                    )
                                }

                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = colors.elevatedSurface,
                                    border = BorderStroke(1.dp, colors.cardBorder),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Text(
                                            text = workspaceLabel,
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                            color = colors.textPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Surface(
                                            shape = RoundedCornerShape(999.dp),
                                            color = colors.emeraldContainer,
                                        ) {
                                            Text(
                                                text = "Local",
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = colors.emeraldAccent,
                                            )
                                        }
                                    }
                                }

                                if (showSyncChip) {
                                    SyncStatusIndicator(state = syncState)
                                }
                            }

                            // Center: Wellness Progress Pill
                            if (showCenterProgress) {
                                val pillInteraction = remember { MutableInteractionSource() }
                                Surface(
                                    onClick = { onNavigate(PocketPilotDestination.WELLNESS) },
                                    interactionSource = pillInteraction,
                                    shape = RoundedCornerShape(999.dp),
                                    color = colors.deepSurface,
                                    border = BorderStroke(1.dp, colors.cardBorder),
                                    modifier = Modifier.pocketSpringPress(pillInteraction, pressedScale = 0.97f),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        CircularProgressIndicator(
                                            progress = { (wellnessScore / 100f).coerceIn(0f, 1f) },
                                            modifier = Modifier.size(16.dp),
                                            strokeWidth = 2.5.dp,
                                            color = colors.emeraldAccent,
                                            trackColor = colors.secondarySurface,
                                        )
                                        Text(
                                            text = "$wellnessScore% Wellness Score",
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                            color = colors.textPrimary,
                                        )
                                    }
                                }
                            }

                            // Right: Notifications, Search, Quick Add CTA, Theme, Avatar
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                NotificationBadge(
                                    unreadCount = unreadNotificationsCount,
                                    onClick = { onNavigate(PocketPilotDestination.NOTIFICATIONS) },
                                )
                                PocketIconButton(
                                    icon = Icons.Outlined.Search,
                                    contentDescription = "Search (Ctrl+K)",
                                    onClick = onOpenSearch,
                                )
                                PocketIconButton(
                                    icon = if (darkTheme) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
                                    contentDescription = "Toggle theme",
                                    onClick = onToggleTheme,
                                )

                                val addInteraction = remember { MutableInteractionSource() }
                                Surface(
                                    onClick = onQuickAdd,
                                    interactionSource = addInteraction,
                                    shape = RoundedCornerShape(10.dp),
                                    color = colors.emeraldAccent,
                                    modifier = Modifier.pocketSpringPress(addInteraction, pressedScale = 0.96f),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Add,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(16.dp),
                                        )
                                        Text(
                                            text = "Add Entry",
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                            color = Color.White,
                                            maxLines = 1,
                                            softWrap = false,
                                        )
                                    }
                                }

                                Surface(
                                    onClick = { onNavigate(PocketPilotDestination.SETTINGS) },
                                    shape = CircleShape,
                                    color = colors.emeraldContainer,
                                    border = BorderStroke(1.dp, colors.cardBorder),
                                    modifier = Modifier.size(32.dp),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = initials,
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = colors.emeraldAccent,
                                        )
                                    }
                                }
                            }
                        }
                        HorizontalDivider(color = colors.cardBorder, thickness = 1.dp)
                    }
                }
            },
        ) { innerPadding ->
            Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                Row(modifier = Modifier.fillMaxSize()) {
                    if (showPersistentSidebar) {
                        WebSidebarColumn(
                            selectedDestination = selectedDestination,
                            onNavigate = onNavigate,
                            modifier = Modifier.width(236.dp).fillMaxHeight(),
                        )
                        VerticalDivider(color = colors.cardBorder, thickness = 1.dp)
                    }

                    Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                        content()
                    }
                }

                // Mobile-width web drawer overlay
                if (!showPersistentSidebar && mobileDrawerOpen) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.35f))
                            .clickable { mobileDrawerOpen = false },
                    ) {
                        WebSidebarColumn(
                            selectedDestination = selectedDestination,
                            onNavigate = {
                                mobileDrawerOpen = false
                                onNavigate(it)
                            },
                            modifier = Modifier
                                .width(248.dp)
                                .fillMaxHeight()
                                .clickable(enabled = false) {},
                        )
                    }
                }

                // Bottom-right floating AI Copilot button (matching reference)
                if (selectedDestination != PocketPilotDestination.AI_ASSISTANT) {
                    val fabInteraction = remember { MutableInteractionSource() }
                    Surface(
                        onClick = { onNavigate(PocketPilotDestination.AI_ASSISTANT) },
                        interactionSource = fabInteraction,
                        shape = CircleShape,
                        color = colors.emeraldAccent,
                        shadowElevation = 6.dp,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(20.dp)
                            .size(50.dp)
                            .pocketSpringPress(fabInteraction, pressedScale = 0.93f),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Outlined.ChatBubbleOutline,
                                contentDescription = "Open AI Copilot",
                                tint = Color.White,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WebSidebarColumn(
    selectedDestination: PocketPilotDestination,
    onNavigate: (PocketPilotDestination) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = PocketPilotThemeTokens.colors
    Column(
        modifier = modifier
            .background(colors.deepSurface)
            .padding(horizontal = 12.dp, vertical = 14.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        WEB_SIDEBAR_DESTINATIONS.forEach { dest ->
            val selected = dest == selectedDestination
            val interaction = remember { MutableInteractionSource() }
            val bgColor by animateColorAsState(
                targetValue = if (selected) colors.emeraldContainer else Color.Transparent,
                animationSpec = tween(140),
            )
            val contentColor by animateColorAsState(
                targetValue = if (selected) colors.emeraldAccent else colors.textSecondary,
                animationSpec = tween(140),
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(bgColor)
                    .pocketSpringPress(interaction, pressedScale = 0.98f)
                    .clickable(
                        interactionSource = interaction,
                        indication = null,
                    ) { onNavigate(dest) }
                    .padding(horizontal = 12.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    imageVector = dest.icon,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = dest.label,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                    ),
                    color = if (selected) colors.emeraldAccent else colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Bottom "What's New" quick-jump card (inspired by reference)
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            color = colors.elevatedSurface.copy(alpha = 0.7f),
            border = BorderStroke(1.dp, colors.cardBorder),
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.AutoAwesome,
                        contentDescription = null,
                        tint = colors.emeraldAccent,
                        modifier = Modifier.size(15.dp),
                    )
                    Text(
                        text = "What's New",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.emeraldAccent,
                    )
                }

                WhatsNewRow("PIN & Biometrics") { onNavigate(PocketPilotDestination.SECURITY) }
                WhatsNewRow("What-If Simulator") { onNavigate(PocketPilotDestination.SIMULATOR) }
                WhatsNewRow("AI Copilot") { onNavigate(PocketPilotDestination.AI_ASSISTANT) }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "PocketPilot AI • Local-First",
            style = MaterialTheme.typography.labelSmall,
            color = colors.textMuted,
            modifier = Modifier.padding(horizontal = 8.dp),
        )
    }
}

@Composable
private fun WhatsNewRow(
    label: String,
    onClick: () -> Unit,
) {
    val colors = PocketPilotThemeTokens.colors
    val interaction = remember { MutableInteractionSource() }
    Surface(
        onClick = onClick,
        interactionSource = interaction,
        shape = RoundedCornerShape(10.dp),
        color = colors.deepSurface,
        border = BorderStroke(1.dp, colors.cardBorder),
        modifier = Modifier
            .fillMaxWidth()
            .pocketSpringPress(interaction, pressedScale = 0.97f),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                contentDescription = null,
                tint = colors.emeraldAccent,
                modifier = Modifier.size(14.dp),
            )
        }
    }
}
