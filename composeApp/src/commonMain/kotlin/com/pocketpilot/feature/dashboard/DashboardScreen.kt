package com.pocketpilot.feature.dashboard

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.PieChart
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.pocketpilot.core.ui.charts.CashFlowBarChart
import com.pocketpilot.core.ui.charts.CategorySlice
import com.pocketpilot.core.ui.charts.ExpenseDonutChart
import com.pocketpilot.core.ui.components.BalanceCard
import com.pocketpilot.core.ui.components.BudgetProgress
import com.pocketpilot.core.ui.components.CategoryBreakdown
import com.pocketpilot.core.ui.components.CurrencyAmount
import com.pocketpilot.core.ui.components.EmptyState
import com.pocketpilot.core.ui.components.GoalProgressCard
import com.pocketpilot.core.ui.components.InsightCard
import com.pocketpilot.core.ui.components.PocketIconButton
import com.pocketpilot.core.ui.components.PocketPilotCard
import com.pocketpilot.core.ui.components.QuickActionTile
import com.pocketpilot.core.ui.components.SecondaryButton
import com.pocketpilot.core.ui.components.TransactionRow
import com.pocketpilot.core.ui.motion.PocketPhysicsReveal
import com.pocketpilot.core.ui.theme.PocketPilotThemeTokens
import com.pocketpilot.domain.budget.BudgetAlertLevel
import com.pocketpilot.domain.model.AccountType
import com.pocketpilot.domain.model.FinancialAccount

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DashboardScreen(
    state: DashboardUiState,
    accounts: List<FinancialAccount> = emptyList(),
    isWideLayout: Boolean,
    onToggleSensitive: () -> Unit,
    onToggleCustomize: () -> Unit,
    onToggleWidget: (DashboardWidget, Boolean) -> Unit,
    onQuickAddExpense: () -> Unit = {},
    onQuickAddIncome: () -> Unit = {},
    onQuickTransfer: () -> Unit = {},
    onQuickViewAccounts: () -> Unit = {},
    onQuickImportCsv: () -> Unit = {},
    onQuickCreateBudget: () -> Unit = {},
    onQuickOpenWellness: () -> Unit = {},
    onQuickOpenAi: () -> Unit = {},
    onQuickOpenSimulator: () -> Unit = {},
    onQuickOpenVoice: () -> Unit = {},
    onQuickOpenBills: () -> Unit = {},
    onQuickOpenTransactions: () -> Unit = {},
    onQuickOpenGoals: () -> Unit = {},
    onEnableDemoMode: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val colors = PocketPilotThemeTokens.colors
    val masked = state.isSensitiveHidden
    val greeting = if (state.profileName.isNotBlank()) {
        "Hello, ${state.profileName}"
    } else {
        "Overview"
    }
    val hasLedgerData = state.hasAnyAccounts || state.hasAnyTransactions

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 1440.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(
                start = if (isWideLayout) 24.dp else 16.dp,
                end = if (isWideLayout) 24.dp else 16.dp,
                top = 8.dp,
                bottom = 96.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item(key = "header", contentType = "header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = greeting,
                            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                            color = colors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "Plan. Track. Grow.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textMuted,
                        )
                    }
                    PocketIconButton(
                        icon = Icons.Outlined.Tune,
                        contentDescription = "Customize dashboard widgets",
                        onClick = onToggleCustomize,
                        tint = if (state.isCustomizingWidgets) colors.emeraldAccent else colors.textSecondary,
                    )
                }
            }

            if (state.recentImportSummary != null) {
                item(key = "import", contentType = "banner") {
                    PocketPilotCard(
                        containerColor = colors.elevatedSurface,
                        borderColor = colors.infoBlue.copy(alpha = 0.45f),
                    ) {
                        Text("Recent Import", style = MaterialTheme.typography.labelMedium, color = colors.infoBlue)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(state.recentImportSummary, style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
                    }
                }
            }

            item(key = "customize", contentType = "customize") {
                AnimatedVisibility(
                    visible = state.isCustomizingWidgets,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically(),
                ) {
                    PocketPilotCard(containerColor = colors.elevatedSurface) {
                        Text("Customize Widgets", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                        Spacer(modifier = Modifier.height(8.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            DashboardWidget.entries.forEach { widget ->
                                val selected = widget in state.visibleWidgets
                                FilterChip(
                                    selected = selected,
                                    onClick = { onToggleWidget(widget, !selected) },
                                    label = { Text(widget.title) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = colors.emeraldContainer,
                                        selectedLabelColor = colors.emeraldAccent,
                                    ),
                                )
                            }
                        }
                    }
                }
            }

            if (!hasLedgerData) {
                item(key = "empty", contentType = "empty") {
                    EmptyState(
                        title = "Ready to start",
                        description = "Add your first account or record a transaction.",
                        icon = Icons.Outlined.AccountBalance,
                        actionLabel = "Add Account",
                        onAction = onQuickViewAccounts,
                    )
                }
                item(key = "empty_actions", contentType = "actions") {
                    CircularQuickActionsBar(
                        actions = listOf(
                            CircularAction("Expense", Icons.Outlined.ArrowUpward, colors.expenseCoral, onQuickAddExpense),
                            CircularAction("Income", Icons.Outlined.ArrowDownward, colors.incomeGreen, onQuickAddIncome),
                            CircularAction("CSV", Icons.Outlined.UploadFile, colors.infoBlue, onQuickImportCsv),
                            CircularAction("Ask AI", Icons.Outlined.AutoAwesome, colors.emeraldAccent, onQuickOpenAi),
                        ),
                    )
                }
                return@LazyColumn
            }

            val desktopQuickActions = listOf(
                QuickAction("Add Expense", "Record outflow", Icons.Outlined.ArrowUpward, colors.expenseCoral, onQuickAddExpense),
                QuickAction("Add Income", "Record inflow", Icons.Outlined.ArrowDownward, colors.incomeGreen, onQuickAddIncome),
                QuickAction("Voice Entry", "Quick capture", Icons.Outlined.Mic, colors.emeraldAccent, onQuickOpenVoice),
                QuickAction("Import CSV", "Statement upload", Icons.Outlined.UploadFile, colors.infoBlue, onQuickImportCsv),
            )

            if (isWideLayout) {
                item(key = "wide_grid", contentType = "wide_grid") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(18.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Column(
                            modifier = Modifier.weight(1.75f),
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                        ) {
                            BalanceCard(
                                totalBalance = state.netWorth,
                                monthlyIncome = state.monthlyIncome,
                                monthlyExpenses = state.monthlyExpenses,
                                monthlySavings = state.monthlySavings,
                                savingsRatePercent = state.savingsRatePercent,
                                netWorthDeltaPercent = state.netWorthDeltaPercent,
                                masked = masked,
                                hasData = hasLedgerData,
                                onToggleSensitive = onToggleSensitive,
                            )

                            if (accounts.isNotEmpty()) {
                                HomeAccountCardsCarousel(
                                    accounts = accounts,
                                    masked = masked,
                                    onOpenAccounts = onQuickViewAccounts,
                                )
                            }

                            if (DashboardWidget.CASH_FLOW in state.visibleWidgets || DashboardWidget.EXPENSE_BREAKDOWN in state.visibleWidgets) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                                ) {
                                    if (DashboardWidget.CASH_FLOW in state.visibleWidgets) {
                                        CashFlowCard(state = state, modifier = Modifier.weight(1.15f))
                                    }
                                    if (DashboardWidget.EXPENSE_BREAKDOWN in state.visibleWidgets) {
                                        ExpenseBreakdownCard(state = state, masked = masked, modifier = Modifier.weight(1f))
                                    }
                                }
                            }

                            if (DashboardWidget.BUDGET_PROGRESS in state.visibleWidgets) {
                                BudgetOverviewCard(state = state, masked = masked, onCreateBudget = onQuickCreateBudget)
                            }

                            if (DashboardWidget.RECENT_TRANSACTIONS in state.visibleWidgets) {
                                RecentTransactionsCard(state = state, masked = masked, onViewAll = onQuickOpenTransactions)
                            }
                        }

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                        ) {
                            QuickActionGrid(columns = 1, compactVertical = false, actions = desktopQuickActions)

                            if (DashboardWidget.AI_SUMMARY in state.visibleWidgets) {
                                InsightCard(
                                    title = "PocketPilot AI",
                                    body = if (masked) "Balances hidden." else state.aiSummary,
                                    actionLabel = "Ask AI",
                                    badgeText = "Score ${state.wellnessScore}",
                                    onAction = onQuickOpenAi,
                                )
                            }

                            if (DashboardWidget.UPCOMING_BILLS in state.visibleWidgets) {
                                UpcomingBillsCard(state = state, masked = masked, onOpenBills = onQuickOpenBills)
                            }

                            if (DashboardWidget.SAVINGS_GOALS in state.visibleWidgets) {
                                SavingsGoalsOverviewCard(state = state, masked = masked, onOpenGoals = onQuickOpenGoals)
                            }
                        }
                    }
                }
            } else {
                // Clean, fast Mobile layout (Vaulta + Bankify + Finance App inspired)
                item(key = "balance", contentType = "balance") {
                    PocketPhysicsReveal(index = 0) {
                        BalanceCard(
                            totalBalance = state.netWorth,
                            monthlyIncome = state.monthlyIncome,
                            monthlyExpenses = state.monthlyExpenses,
                            monthlySavings = state.monthlySavings,
                            savingsRatePercent = state.savingsRatePercent,
                            netWorthDeltaPercent = state.netWorthDeltaPercent,
                            masked = masked,
                            hasData = hasLedgerData,
                            onToggleSensitive = onToggleSensitive,
                        )
                    }
                }

                // Bankify/Vaulta-style circular quick action bar
                item(key = "quick_bar", contentType = "quick_bar") {
                    CircularQuickActionsBar(
                        actions = listOf(
                            CircularAction("Expense", Icons.Outlined.ArrowUpward, colors.expenseCoral, onQuickAddExpense),
                            CircularAction("Income", Icons.Outlined.ArrowDownward, colors.incomeGreen, onQuickAddIncome),
                            CircularAction("Transfer", Icons.Outlined.SwapHoriz, colors.infoBlue, onQuickTransfer),
                            CircularAction("Ask AI", Icons.Outlined.AutoAwesome, colors.emeraldAccent, onQuickOpenAi),
                        ),
                    )
                }

                // Vaulta-style horizontal swipeable Account Cards carousel
                if (accounts.isNotEmpty()) {
                    item(key = "cards_carousel", contentType = "carousel") {
                        HomeAccountCardsCarousel(
                            accounts = accounts,
                            masked = masked,
                            onOpenAccounts = onQuickViewAccounts,
                        )
                    }
                }

                if (DashboardWidget.AI_SUMMARY in state.visibleWidgets) {
                    item(key = "ai_insight", contentType = "ai") {
                        InsightCard(
                            title = "PocketPilot AI",
                            body = if (masked) "Balances hidden." else state.aiSummary,
                            actionLabel = "Ask AI",
                            badgeText = "Score ${state.wellnessScore}",
                            onAction = onQuickOpenAi,
                        )
                    }
                }

                if (DashboardWidget.CASH_FLOW in state.visibleWidgets) {
                    item(key = "cashflow", contentType = "chart") {
                        CashFlowCard(state = state, modifier = Modifier.fillMaxWidth())
                    }
                }

                if (DashboardWidget.EXPENSE_BREAKDOWN in state.visibleWidgets) {
                    item(key = "breakdown", contentType = "chart") {
                        ExpenseBreakdownCard(state = state, masked = masked, modifier = Modifier.fillMaxWidth())
                    }
                }

                if (DashboardWidget.BUDGET_PROGRESS in state.visibleWidgets) {
                    item(key = "budgets", contentType = "budgets") {
                        BudgetOverviewCard(state = state, masked = masked, onCreateBudget = onQuickCreateBudget)
                    }
                }

                if (DashboardWidget.RECENT_TRANSACTIONS in state.visibleWidgets) {
                    item(key = "recent_tx", contentType = "list") {
                        RecentTransactionsCard(state = state, masked = masked, onViewAll = onQuickOpenTransactions)
                    }
                }

                if (DashboardWidget.SAVINGS_GOALS in state.visibleWidgets) {
                    item(key = "goals", contentType = "list") {
                        SavingsGoalsOverviewCard(state = state, masked = masked, onOpenGoals = onQuickOpenGoals)
                    }
                }

                if (DashboardWidget.UPCOMING_BILLS in state.visibleWidgets) {
                    item(key = "bills", contentType = "list") {
                        UpcomingBillsCard(state = state, masked = masked, onOpenBills = onQuickOpenBills)
                    }
                }
            }
        }
    }
}

private data class CircularAction(
    val label: String,
    val icon: ImageVector,
    val tint: Color,
    val onClick: () -> Unit,
)

@Composable
private fun CircularQuickActionsBar(
    actions: List<CircularAction>,
) {
    val colors = PocketPilotThemeTokens.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        actions.forEach { action ->
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .clickable(onClick = action.onClick)
                    .padding(horizontal = 8.dp, vertical = 4.dp),
            ) {
                Surface(
                    shape = CircleShape,
                    color = action.tint.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, action.tint.copy(alpha = 0.28f)),
                    modifier = Modifier.size(50.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = action.icon,
                            contentDescription = action.label,
                            tint = action.tint,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
                Text(
                    text = action.label,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                    color = colors.textSecondary,
                    maxLines = 1,
                    softWrap = false,
                )
            }
        }
    }
}

@Composable
private fun HomeAccountCardsCarousel(
    accounts: List<FinancialAccount>,
    masked: Boolean,
    onOpenAccounts: () -> Unit,
) {
    val colors = PocketPilotThemeTokens.colors
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Accounts", style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
            Text(
                text = "See all",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = colors.emeraldAccent,
                modifier = Modifier.clickable(onClick = onOpenAccounts).padding(4.dp),
            )
        }
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(accounts, key = { it.id }) { account ->
                val gradient = when (account.type) {
                    AccountType.SAVINGS -> listOf(Color(0xFF0E3D29), Color(0xFF1A6B47))
                    AccountType.CURRENT -> listOf(Color(0xFF122B4A), Color(0xFF1E4F85))
                    AccountType.CREDIT -> listOf(Color(0xFF4A1D24), Color(0xFF8C3540))
                    AccountType.WALLET -> listOf(Color(0xFF2B224B), Color(0xFF4F3E8A))
                    else -> listOf(Color(0xFF153636), Color(0xFF235C5C))
                }
                Box(
                    modifier = Modifier
                        .width(196.dp)
                        .height(118.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(Brush.linearGradient(gradient))
                        .clickable(onClick = onOpenAccounts)
                        .padding(14.dp),
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = account.type.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.78f),
                                maxLines = 1,
                            )
                            Icon(
                                imageVector = Icons.Outlined.AccountBalance,
                                contentDescription = null,
                                tint = Color.White.copy(alpha = 0.75f),
                                modifier = Modifier.size(16.dp),
                            )
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = account.name,
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White.copy(alpha = 0.88f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            CurrencyAmount(
                                amount = account.currentBalance,
                                masked = masked,
                                color = Color.White,
                            )
                        }
                    }
                }
            }
            item(key = "add_card") {
                Surface(
                    onClick = onOpenAccounts,
                    shape = RoundedCornerShape(18.dp),
                    color = colors.elevatedSurface,
                    border = BorderStroke(1.dp, colors.cardBorder),
                    modifier = Modifier.width(104.dp).height(118.dp),
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = "Add account", tint = colors.emeraldAccent, modifier = Modifier.size(24.dp))
                        Spacer(modifier = Modifier.height(6.dp))
                        Text("Add", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                    }
                }
            }
        }
    }
}

private data class QuickAction(
    val label: String,
    val subtitle: String,
    val icon: ImageVector,
    val accentColor: Color,
    val onClick: () -> Unit,
)

@Composable
private fun QuickActionGrid(
    columns: Int,
    compactVertical: Boolean = false,
    actions: List<QuickAction>,
) {
    val rows = actions.chunked(columns)
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        rows.forEach { rowItems ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                rowItems.forEach { action ->
                    QuickActionTile(
                        icon = action.icon,
                        label = action.label,
                        subtitle = action.subtitle,
                        accentColor = action.accentColor,
                        compactVertical = compactVertical,
                        onClick = action.onClick,
                        modifier = Modifier.weight(1f),
                    )
                }
                repeat(columns - rowItems.size) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun CashFlowCard(state: DashboardUiState, modifier: Modifier = Modifier) {
    val colors = PocketPilotThemeTokens.colors
    PocketPilotCard(
        modifier = modifier.semantics {
            contentDescription = "Cash flow chart showing income versus expenses for ${state.cashFlowHistory.size} periods"
        },
    ) {
        Text("Cash Flow", style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
        Spacer(modifier = Modifier.height(2.dp))
        Text("Income vs. expenses", style = MaterialTheme.typography.bodyMedium, color = colors.textMuted)
        Spacer(modifier = Modifier.height(12.dp))
        if (state.cashFlowHistory.isEmpty()) {
            Text("No monthly cash-flow history yet.", style = MaterialTheme.typography.bodyMedium, color = colors.textMuted)
        } else {
            CashFlowBarChart(points = state.cashFlowHistory)
        }
    }
}

@Composable
private fun ExpenseBreakdownCard(
    state: DashboardUiState,
    masked: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = PocketPilotThemeTokens.colors
    PocketPilotCard(modifier = modifier) {
        Text("Spending by Category", style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
        Spacer(modifier = Modifier.height(12.dp))
        if (state.expenseBreakdown.isEmpty()) {
            Text("No categorized expenses recorded yet.", style = MaterialTheme.typography.bodyMedium, color = colors.textMuted)
        } else {
            ExpenseDonutChart(
                slices = state.expenseBreakdown.map {
                    CategorySlice(it.name, it.amount.minorUnits, if (masked) "••••" else it.amount.format(), Color(it.colorHex))
                },
                centerTitle = if (masked) "••••" else state.monthlyExpenses.format(),
                centerSubtitle = "Expenses",
            )
            Spacer(modifier = Modifier.height(12.dp))
            CategoryBreakdown(
                items = state.expenseBreakdown.map { Triple(it.name, it.amount, Color(it.colorHex)) },
                masked = masked,
            )
        }
    }
}

@Composable
private fun BudgetOverviewCard(
    state: DashboardUiState,
    masked: Boolean,
    onCreateBudget: () -> Unit,
) {
    val colors = PocketPilotThemeTokens.colors
    PocketPilotCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Budgets", style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
                Text(
                    text = if (state.budgets.isEmpty()) {
                        "No budgets yet"
                    } else {
                        "${state.overallBudgetUtilizationPercent}% used • Left: ${state.remainingBudget.format(masked = masked)}"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (state.overspendingAlertCount > 0) colors.warningAmber else colors.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            SecondaryButton(text = "Manage", onClick = onCreateBudget)
        }
        if (state.budgets.isNotEmpty()) {
            Spacer(modifier = Modifier.height(12.dp))
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                state.budgets.forEach { budget ->
                    val pct = (budget.utilizationFraction * 100f).toInt()
                    val alertText = when (budget.alertLevel) {
                        BudgetAlertLevel.EXCEEDED_100 -> "Budget limit exceeded"
                        BudgetAlertLevel.WARNING_80 -> "80%+ threshold reached"
                        BudgetAlertLevel.OK -> null
                    }
                    BudgetProgress(
                        title = budget.category,
                        spent = budget.spent,
                        limit = budget.limit,
                        utilizationPercent = pct,
                        alertLabel = alertText,
                        masked = masked,
                    )
                }
            }
        }
    }
}

@Composable
private fun RecentTransactionsCard(
    state: DashboardUiState,
    masked: Boolean,
    onViewAll: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = PocketPilotThemeTokens.colors
    PocketPilotCard(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Recent Activity", style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
            SecondaryButton(text = "View All", onClick = onViewAll)
        }
        Spacer(modifier = Modifier.height(8.dp))
        if (state.recentTransactions.isEmpty()) {
            Text("No transactions recorded yet.", style = MaterialTheme.typography.bodyMedium, color = colors.textMuted)
        } else {
            state.recentTransactions.forEachIndexed { idx, tx ->
                TransactionRow(
                    title = tx.title,
                    subtitle = "${tx.category} • ${tx.dateLabel}",
                    amount = tx.amount,
                    isIncome = tx.isIncome,
                    masked = masked,
                )
                if (idx < state.recentTransactions.lastIndex) {
                    HorizontalDivider(color = colors.cardBorder.copy(alpha = 0.5f))
                }
            }
        }
    }
}

@Composable
private fun SavingsGoalsOverviewCard(
    state: DashboardUiState,
    masked: Boolean,
    onOpenGoals: () -> Unit,
) {
    val colors = PocketPilotThemeTokens.colors
    PocketPilotCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Savings Goals", style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
            SecondaryButton(text = "Goals", onClick = onOpenGoals)
        }
        Spacer(modifier = Modifier.height(10.dp))
        if (state.savingsGoals.isEmpty()) {
            Text("No active savings goals yet.", style = MaterialTheme.typography.bodyMedium, color = colors.textMuted)
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                state.savingsGoals.take(3).forEach { goal ->
                    GoalProgressCard(
                        name = goal.title,
                        saved = goal.saved,
                        target = goal.target,
                        progressPercent = (goal.progressFraction * 100f).toInt().coerceIn(0, 100),
                        timelineLabel = goal.targetDateLabel,
                        masked = masked,
                        onClick = onOpenGoals,
                    )
                }
            }
        }
    }
}

@Composable
private fun UpcomingBillsCard(
    state: DashboardUiState,
    masked: Boolean,
    onOpenBills: () -> Unit,
) {
    val colors = PocketPilotThemeTokens.colors
    PocketPilotCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Upcoming Bills", style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
                if (state.overdueBillsCount > 0) {
                    Text("${state.overdueBillsCount} overdue", style = MaterialTheme.typography.labelMedium, color = colors.expenseCoral)
                }
            }
            SecondaryButton(text = "Bills", onClick = onOpenBills)
        }
        Spacer(modifier = Modifier.height(10.dp))
        if (state.upcomingBills.isEmpty()) {
            Text("No upcoming bills.", style = MaterialTheme.typography.bodyMedium, color = colors.textMuted)
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                state.upcomingBills.forEach { bill ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(bill.title, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(bill.dueLabel, style = MaterialTheme.typography.bodyMedium, color = colors.textMuted, maxLines = 1)
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        CurrencyAmount(amount = bill.amount, masked = masked, color = colors.textPrimary)
                    }
                }
            }
        }
        if (state.nextSubscriptionLabel != null) {
            Spacer(modifier = Modifier.height(8.dp))
            Text("Next renewal: ${state.nextSubscriptionLabel}", style = MaterialTheme.typography.labelMedium, color = colors.infoBlue, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}
