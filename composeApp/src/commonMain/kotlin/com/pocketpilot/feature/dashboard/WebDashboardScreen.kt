package com.pocketpilot.feature.dashboard

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.TrendingUp
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.outlined.PieChart
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pocketpilot.core.ui.charts.CategorySlice
import com.pocketpilot.core.ui.components.PocketIconButton
import com.pocketpilot.core.ui.components.PocketToggle
import com.pocketpilot.core.ui.motion.PocketAnimatedProgressBar
import com.pocketpilot.core.ui.motion.PocketPhysicsReveal
import com.pocketpilot.core.ui.motion.pocketSpringPress
import com.pocketpilot.core.ui.theme.PocketPilotThemeTokens
import com.pocketpilot.domain.model.FinancialAccount

/**
 * Dedicated SaaS Web Bento Dashboard inspired by modern fintech web workspaces.
 */
@Composable
fun WebDashboardScreen(
    state: DashboardUiState,
    accounts: List<FinancialAccount>,
    onToggleSensitive: () -> Unit,
    onQuickAddExpense: () -> Unit,
    onQuickAddIncome: () -> Unit,
    onOpenAnalytics: () -> Unit,
    onOpenBills: () -> Unit,
    onOpenGoals: () -> Unit,
    onOpenBudgets: () -> Unit,
    onOpenAi: () -> Unit,
    onOpenAccounts: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = PocketPilotThemeTokens.colors
    val masked = state.isSensitiveHidden
    var bannerVisible by remember { mutableStateOf(true) }
    var breakdownByAccount by remember { mutableStateOf(false) }

    val titleText = state.profileName.trim().ifBlank { "Overview" }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isWideWeb = maxWidth >= 960.dp

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 24.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // 1. Page Title + Quick Controls
            item(key = "web_header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = titleText,
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 26.sp,
                        ),
                        color = colors.textPrimary,
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (!state.hasAnyAccounts) {
                            WebSoftActionButton(
                                label = "+ Add Account",
                                onClick = onOpenAccounts,
                            )
                        }
                        WebSoftActionButton(
                            label = "+ Expense",
                            onClick = onQuickAddExpense,
                        )
                        WebSoftActionButton(
                            label = "+ Income",
                            onClick = onQuickAddIncome,
                        )
                        PocketIconButton(
                            icon = if (masked) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                            contentDescription = if (masked) "Show amounts" else "Hide amounts",
                            onClick = onToggleSensitive,
                        )
                    }
                }
            }

            // 2. Dismissible Announcement Banner
            item(key = "web_banner") {
                AnimatedVisibility(
                    visible = bannerVisible,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically(),
                ) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = colors.emeraldContainer,
                        border = BorderStroke(1.dp, colors.emeraldAccent.copy(alpha = 0.16f)),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.weight(1f),
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = colors.emeraldAccent.copy(alpha = 0.14f),
                                    modifier = Modifier.size(30.dp),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Outlined.Visibility,
                                            contentDescription = null,
                                            tint = colors.emeraldAccent,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    }
                                }
                                Text(
                                    text = "Your PocketPilot AI ledger is 100% offline-first & encrypted-backup ready",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                    color = colors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Surface(
                                    onClick = onOpenAi,
                                    shape = RoundedCornerShape(8.dp),
                                    color = Color(0xFFD5F0F7),
                                ) {
                                    Text(
                                        text = "Ask AI Copilot",
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = Color(0xFF0E4A5C),
                                    )
                                }
                                IconButton(
                                    onClick = { bannerVisible = false },
                                    modifier = Modifier.size(28.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Close,
                                        contentDescription = "Dismiss banner",
                                        tint = colors.textSecondary,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 3. Main 3-Column Bento Grid
            item(key = "web_bento_top") {
                PocketPhysicsReveal(index = 0) {
                    val kpiStack: @Composable (Modifier) -> Unit = { mod ->
                        WebKpiStackCard(state = state, masked = masked, modifier = mod)
                    }
                    val breakdownCard: @Composable (Modifier) -> Unit = { mod ->
                        WebAllocationCard(
                            state = state,
                            accounts = accounts,
                            masked = masked,
                            byAccount = breakdownByAccount,
                            onToggleMode = { breakdownByAccount = it },
                            onViewAnalytics = onOpenAnalytics,
                            modifier = mod,
                        )
                    }
                    val activityCard: @Composable (Modifier) -> Unit = { mod ->
                        WebActivityCard(
                            state = state,
                            onOpenActionItems = onOpenBills,
                            modifier = mod,
                        )
                    }

                    if (isWideWeb) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            verticalAlignment = Alignment.Top,
                        ) {
                            kpiStack(Modifier.weight(0.24f))
                            breakdownCard(Modifier.weight(0.45f))
                            activityCard(Modifier.weight(0.31f))
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                            kpiStack(Modifier.fillMaxWidth())
                            breakdownCard(Modifier.fillMaxWidth())
                            activityCard(Modifier.fillMaxWidth())
                        }
                    }
                }
            }

            // 4. Bottom 2-Column Row: Goals/Budgets Progress + Bills & Recurring
            item(key = "web_bento_bottom") {
                PocketPhysicsReveal(index = 1) {
                    val goalsRunwayCard: @Composable (Modifier) -> Unit = { mod ->
                        WebGoalsBudgetsCard(
                            state = state,
                            masked = masked,
                            onUpdate = if (state.savingsGoals.isNotEmpty()) onOpenGoals else onOpenBudgets,
                            modifier = mod,
                        )
                    }
                    val billsCard: @Composable (Modifier) -> Unit = { mod ->
                        WebBillsSummaryCard(
                            state = state,
                            masked = masked,
                            onOpenBills = onOpenBills,
                            modifier = mod,
                        )
                    }

                    if (isWideWeb) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            verticalAlignment = Alignment.Top,
                        ) {
                            goalsRunwayCard(Modifier.weight(0.64f))
                            billsCard(Modifier.weight(0.36f))
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                            goalsRunwayCard(Modifier.fillMaxWidth())
                            billsCard(Modifier.fillMaxWidth())
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WebSoftActionButton(
    label: String,
    onClick: () -> Unit,
) {
    val colors = PocketPilotThemeTokens.colors
    val interaction = remember { MutableInteractionSource() }
    Surface(
        onClick = onClick,
        interactionSource = interaction,
        shape = RoundedCornerShape(8.dp),
        color = colors.deepSurface,
        border = BorderStroke(1.dp, colors.cardBorder),
        modifier = Modifier.pocketSpringPress(interaction, pressedScale = 0.96f),
    ) {
        Text(
            text = label,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
            color = colors.textPrimary,
            maxLines = 1,
            softWrap = false,
        )
    }
}

@Composable
private fun WebKpiStackCard(
    state: DashboardUiState,
    masked: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = PocketPilotThemeTokens.colors
    val rows = listOf(
        Triple(Icons.Outlined.AccountBalanceWallet, "Net Worth", state.netWorth.format(masked = masked)),
        Triple(Icons.Outlined.ArrowDownward, "Monthly Income", state.monthlyIncome.format(masked = masked)),
        Triple(Icons.Outlined.ArrowUpward, "Monthly Expenses", state.monthlyExpenses.format(masked = masked)),
        Triple(Icons.Outlined.Savings, "Monthly Savings", state.monthlySavings.format(masked = masked)),
        Triple(Icons.AutoMirrored.Outlined.TrendingUp, "Savings Rate", "${state.savingsRatePercent}%"),
    )

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = colors.deepSurface,
        border = BorderStroke(1.dp, colors.cardBorder),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            rows.forEachIndexed { idx, (icon, label, value) ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = colors.elevatedSurface,
                        modifier = Modifier.size(32.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = colors.textSecondary,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = value,
                            style = PocketPilotThemeTokens.numeric.title.copy(
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                            ),
                            color = colors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                if (idx < rows.lastIndex) {
                    HorizontalDivider(color = colors.cardBorder, thickness = 1.dp)
                }
            }
        }
    }
}

@Composable
private fun WebAllocationCard(
    state: DashboardUiState,
    accounts: List<FinancialAccount>,
    masked: Boolean,
    byAccount: Boolean,
    onToggleMode: (Boolean) -> Unit,
    onViewAnalytics: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = PocketPilotThemeTokens.colors
    val palette = listOf(
        Color(0xFFC7E84B),
        Color(0xFF8B7EF8),
        Color(0xFF4CE88A),
        Color(0xFF3B82F6),
        Color(0xFFF5B649),
    )

    val slices: List<CategorySlice> = if (!byAccount) {
        state.expenseBreakdown.mapIndexed { idx, cat ->
            CategorySlice(
                name = cat.name,
                amountMinor = cat.amount.minorUnits.coerceAtLeast(0L),
                formattedAmount = cat.amount.format(masked = masked),
                color = palette[idx % palette.size],
            )
        }
    } else {
        accounts.filter { !it.isArchived && it.currentBalance.minorUnits > 0L }
            .take(5)
            .mapIndexed { idx, acc ->
                CategorySlice(
                    name = acc.name,
                    amountMinor = acc.currentBalance.minorUnits,
                    formattedAmount = acc.currentBalance.format(masked = masked),
                    color = palette[idx % palette.size],
                )
            }
    }
    val totalMinor = slices.sumOf { it.amountMinor }.coerceAtLeast(1L)

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = colors.deepSurface,
        border = BorderStroke(1.dp, colors.cardBorder),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Column {
                    Text(
                        text = if (byAccount) "Account Balances" else "Spending Breakdown",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = colors.textPrimary,
                    )
                    Text(
                        text = if (byAccount) "Asset distribution across accounts" else "Expense distribution this month",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.textMuted,
                    )
                }
                Text(
                    text = "View analytics",
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.Medium,
                        textDecoration = TextDecoration.Underline,
                    ),
                    color = colors.textSecondary,
                    modifier = Modifier.clickable { onViewAnalytics() },
                )
            }

            if (slices.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxWidth().height(160.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Outlined.PieChart, contentDescription = null, tint = colors.textMuted, modifier = Modifier.size(28.dp))
                        Text("No data to chart yet", style = MaterialTheme.typography.bodyMedium, color = colors.textMuted)
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(modifier = Modifier.weight(0.42f), contentAlignment = Alignment.Center) {
                        Box(
                            modifier = Modifier.size(164.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val strokePx = 22.dp.toPx()
                                drawArc(
                                    color = colors.elevatedSurface,
                                    startAngle = 0f,
                                    sweepAngle = 360f,
                                    useCenter = false,
                                    style = Stroke(width = strokePx, cap = StrokeCap.Butt),
                                )
                                var startAngle = -90f
                                slices.forEach { slice ->
                                    val sweep = (slice.amountMinor.toFloat() / totalMinor.toFloat()) * 360f
                                    if (sweep > 0f) {
                                        drawArc(
                                            color = slice.color,
                                            startAngle = startAngle,
                                            sweepAngle = (sweep - 2f).coerceAtLeast(1f),
                                            useCenter = false,
                                            style = Stroke(width = strokePx, cap = StrokeCap.Butt),
                                        )
                                        startAngle += sweep
                                    }
                                }
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = if (byAccount) "${slices.size}" else state.monthlyExpenses.format(masked = masked),
                                    style = PocketPilotThemeTokens.numeric.label.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                    ),
                                    color = colors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = if (byAccount) "Accounts" else "This month",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.textMuted,
                                )
                            }
                        }
                    }
                    Column(
                        modifier = Modifier.weight(0.58f),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = if (byAccount) "Top Accounts" else "Top Categories",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.textPrimary,
                        )
                        slices.take(4).forEach { slice ->
                            val frac = (slice.amountMinor.toFloat() / totalMinor.toFloat()).coerceIn(0f, 1f)
                            val pctText = "${((frac * 1000).toInt() / 10.0)}%"
                            val initials = slice.name.split(" ").filter { it.isNotBlank() }.take(2)
                                .joinToString("") { it.first().uppercaseChar().toString() }.ifBlank { "PP" }
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = slice.color.copy(alpha = 0.22f),
                                        modifier = Modifier.size(22.dp),
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = initials,
                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                                                color = colors.textPrimary,
                                            )
                                        }
                                    }
                                    Text(
                                        text = slice.name,
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                                        color = colors.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Text(
                                        text = pctText,
                                        style = PocketPilotThemeTokens.numeric.label,
                                        color = colors.textMuted,
                                    )
                                }
                                PocketAnimatedProgressBar(
                                    progress = frac,
                                    color = slice.color,
                                    trackColor = colors.elevatedSurface,
                                    height = 5.dp,
                                )
                            }
                        }
                    }
                }
            }

            // Bottom mode toggle pill (matching reference)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "By Category",
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = if (!byAccount) FontWeight.SemiBold else FontWeight.Normal,
                    ),
                    color = if (!byAccount) colors.textPrimary else colors.textMuted,
                    modifier = Modifier.clickable { onToggleMode(false) },
                )
                Spacer(modifier = Modifier.width(10.dp))
                PocketToggle(
                    checked = byAccount,
                    onCheckedChange = onToggleMode,
                    contentDescriptionText = "Toggle Category or Account breakdown",
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "By Account",
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = if (byAccount) FontWeight.SemiBold else FontWeight.Normal,
                    ),
                    color = if (byAccount) colors.textPrimary else colors.textMuted,
                    modifier = Modifier.clickable { onToggleMode(true) },
                )
            }
        }
    }
}

@Composable
private fun WebActivityCard(
    state: DashboardUiState,
    onOpenActionItems: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = PocketPilotThemeTokens.colors
    val actionCount = state.overspendingAlertCount + state.upcomingBills.size + state.overdueBillsCount

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = colors.deepSurface,
        border = BorderStroke(1.dp, colors.cardBorder),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Column {
                Text(
                    text = "Activity",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = colors.textPrimary,
                )
                Text(
                    text = "Last 30 days vs Previous",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.textMuted,
                )
            }

            val actionInteraction = remember { MutableInteractionSource() }
            Surface(
                onClick = onOpenActionItems,
                interactionSource = actionInteraction,
                shape = RoundedCornerShape(10.dp),
                color = colors.deepSurface,
                border = BorderStroke(1.dp, colors.cardBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .pocketSpringPress(actionInteraction, pressedScale = 0.98f),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.NotificationsNone,
                            contentDescription = null,
                            tint = colors.emeraldAccent,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = "$actionCount  ACTION ITEMS",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = colors.textPrimary,
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                        contentDescription = null,
                        tint = colors.textSecondary,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }

            // 2x2 Activity metrics grid
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    WebActivityMetric(
                        value = "${state.recentTransactions.size}",
                        label = "Recent entries",
                        showTrend = state.recentTransactions.isNotEmpty(),
                        modifier = Modifier.weight(1f),
                    )
                    WebActivityMetric(
                        value = "${state.budgets.size}",
                        label = "Active budgets",
                        showTrend = state.budgets.isNotEmpty(),
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    WebActivityMetric(
                        value = "${state.savingsGoals.size}",
                        label = "Savings goals",
                        showTrend = state.savingsGoals.isNotEmpty(),
                        modifier = Modifier.weight(1f),
                    )
                    WebActivityMetric(
                        value = "${state.upcomingBills.size}",
                        label = "Upcoming bills",
                        showTrend = false,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun WebActivityMetric(
    value: String,
    label: String,
    showTrend: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = PocketPilotThemeTokens.colors
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = value,
                style = PocketPilotThemeTokens.numeric.title.copy(fontSize = 18.sp, fontWeight = FontWeight.Bold),
                color = colors.textPrimary,
            )
            if (showTrend) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.TrendingUp,
                    contentDescription = null,
                    tint = Color(0xFFA3D929),
                    modifier = Modifier.size(15.dp),
                )
            }
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = colors.textMuted,
        )
    }
}

@Composable
private fun WebGoalsBudgetsCard(
    state: DashboardUiState,
    masked: Boolean,
    onUpdate: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = PocketPilotThemeTokens.colors
    val primaryGoal = state.savingsGoals.firstOrNull()
    val title = primaryGoal?.title ?: "Monthly Budget Utilization"
    val progress = primaryGoal?.progressFraction?.coerceIn(0f, 1f)
        ?: (state.overallBudgetUtilizationPercent / 100f).coerceIn(0f, 1f)
    val leftLabel = if (primaryGoal != null) {
        "${primaryGoal.saved.format(masked = masked)} saved"
    } else {
        "${state.monthlyExpenses.format(masked = masked)} spent"
    }
    val rightLabel = if (primaryGoal != null) {
        "${primaryGoal.target.format(masked = masked)} target"
    } else {
        "${state.remainingBudget.format(masked = masked)} remaining"
    }

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = colors.deepSurface,
        border = BorderStroke(1.dp, colors.cardBorder),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = if (primaryGoal != null) "Savings Goals" else "Budgets",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = colors.textPrimary,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = title,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary,
                    )
                }
                val btnInteraction = remember { MutableInteractionSource() }
                Surface(
                    onClick = onUpdate,
                    interactionSource = btnInteraction,
                    shape = RoundedCornerShape(8.dp),
                    color = colors.emeraldAccent,
                    modifier = Modifier.pocketSpringPress(btnInteraction, pressedScale = 0.96f),
                ) {
                    Text(
                        text = "Update",
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = Color.White,
                    )
                }
            }

            PocketAnimatedProgressBar(
                progress = progress,
                color = colors.emeraldAccent,
                trackColor = colors.elevatedSurface,
                height = 8.dp,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = leftLabel,
                    style = PocketPilotThemeTokens.numeric.label.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.textPrimary,
                )
                Text(
                    text = rightLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textMuted,
                )
            }
        }
    }
}

@Composable
private fun WebBillsSummaryCard(
    state: DashboardUiState,
    masked: Boolean,
    onOpenBills: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = PocketPilotThemeTokens.colors
    val interaction = remember { MutableInteractionSource() }

    Surface(
        onClick = onOpenBills,
        interactionSource = interaction,
        modifier = modifier.pocketSpringPress(interaction, pressedScale = 0.985f),
        shape = RoundedCornerShape(14.dp),
        color = colors.deepSurface,
        border = BorderStroke(1.dp, colors.cardBorder),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = "Recurring & Bills",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = colors.textPrimary,
                )
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = colors.emeraldContainer,
                ) {
                    Text(
                        text = "${state.upcomingBills.size} due",
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.emeraldAccent,
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = state.monthlyRecurringTotal.format(masked = masked),
                    style = PocketPilotThemeTokens.numeric.title.copy(fontSize = 20.sp, fontWeight = FontWeight.Bold),
                    color = colors.textPrimary,
                )
                Text(
                    text = "Monthly recurring commitments",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textMuted,
                )
            }

            val dueRatio = if (state.upcomingBills.isEmpty()) 0.12f else (state.upcomingBills.size.coerceAtMost(8) / 8f)
            PocketAnimatedProgressBar(
                progress = dueRatio,
                color = Color(0xFF8B7EF8),
                trackColor = colors.elevatedSurface,
                height = 7.dp,
            )
        }
    }
}
