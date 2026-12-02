package com.pocketpilot

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.pocketpilot.core.money.CurrencyCode
import com.pocketpilot.core.money.Money
import com.pocketpilot.core.ui.components.PocketEmptyState
import com.pocketpilot.core.ui.components.PocketErrorState
import com.pocketpilot.core.ui.components.PocketLoadingState
import com.pocketpilot.core.ui.theme.PocketPilotTheme
import com.pocketpilot.core.ui.theme.PocketPilotThemeTokens
import com.pocketpilot.data.db.DatabaseFactory
import com.pocketpilot.data.db.createPlatformSqlDriver
import com.pocketpilot.data.repository.FinanceRepository
import com.pocketpilot.data.repository.SqlDelightFinanceRepository
import com.pocketpilot.domain.analytics.AnalyticsEngine
import com.pocketpilot.domain.analytics.AnalyticsFilter
import com.pocketpilot.domain.budget.BudgetEngine
import com.pocketpilot.domain.budget.BudgetOverview
import com.pocketpilot.domain.goals.GoalEvaluation
import com.pocketpilot.domain.goals.SavingsGoal
import com.pocketpilot.domain.goals.SavingsGoalEngine
import com.pocketpilot.domain.model.AccountSummary
import com.pocketpilot.domain.model.TransactionFilter
import com.pocketpilot.domain.model.TransactionSort
import com.pocketpilot.domain.security.PinHasher
import com.pocketpilot.domain.security.PinLockoutTracker
import com.pocketpilot.domain.simulator.SimulatorBaseline
import com.pocketpilot.domain.sync.SyncConflictItem
import com.pocketpilot.domain.sync.SyncOperationItem
import com.pocketpilot.domain.wellness.WellnessEngine
import com.pocketpilot.domain.wellness.WellnessReport
import com.pocketpilot.feature.accounts.AccountsScreen
import com.pocketpilot.feature.ai.AiAssistantScreen
import com.pocketpilot.feature.analytics.AnalyticsScreen
import com.pocketpilot.feature.bank.BankConnectionsScreen
import com.pocketpilot.feature.bills.BillsSubscriptionsScreen
import com.pocketpilot.feature.budgets.BudgetsScreen
import com.pocketpilot.feature.csvimport.CsvImportScreen
import com.pocketpilot.feature.dashboard.DashboardScreen
import com.pocketpilot.feature.dashboard.DashboardUiState
import com.pocketpilot.feature.dashboard.DashboardViewModel
import com.pocketpilot.feature.goals.SavingsGoalsScreen
import com.pocketpilot.feature.navigation.PocketPilotDestination
import com.pocketpilot.feature.security.SecurityPrivacyScreen
import com.pocketpilot.feature.simulator.SimulatorScreen
import com.pocketpilot.feature.transactions.TransactionsScreen
import com.pocketpilot.feature.voice.VoiceEntryScreen
import com.pocketpilot.feature.wellness.WellnessScreen
import com.pocketpilot.intelligence.ai.AiConsentSettings
import com.pocketpilot.intelligence.ai.AiMessage
import com.pocketpilot.intelligence.ai.ReadOnlyFinancialTools
import com.pocketpilot.intelligence.ai.SnapshotReadOnlyFinancialTools
import kotlinx.coroutines.launch
import kotlinx.datetime.Clock

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PocketPilotApp() {
    var darkTheme by remember { mutableStateOf(true) }
    var selectedDestination by remember { mutableStateOf(PocketPilotDestination.HOME) }
    var sidebarExpanded by remember { mutableStateOf(true) }

    val appScope = rememberCoroutineScope()
    var repository by remember { mutableStateOf<FinanceRepository?>(null) }
    var dbInitError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        try {
            val driver = createPlatformSqlDriver()
            val db = DatabaseFactory.createDatabase(driver)
            val repo = SqlDelightFinanceRepository(db)
            repo.seedStarterDataIfEmpty()
            repository = repo
        } catch (e: Throwable) {
            dbInitError = e.message ?: "Failed to initialize local database"
        }
    }

    PocketPilotTheme(darkTheme = darkTheme) {
        val colors = PocketPilotThemeTokens.colors

        when {
            dbInitError != null -> Box(
                modifier = Modifier.fillMaxSize().background(colors.midnightBackground).padding(24.dp),
                contentAlignment = Alignment.Center,
            ) {
                PocketErrorState(message = dbInitError!!)
            }

            repository == null -> Box(
                modifier = Modifier.fillMaxSize().background(colors.midnightBackground),
                contentAlignment = Alignment.Center,
            ) {
                PocketLoadingState("Initializing offline-first database…")
            }

            else -> {
                val repo = repository!!
                val dashboardViewModel = remember(repo) { DashboardViewModel(repo, appScope) }
                val dashboardState by dashboardViewModel.uiState.collectAsState()

                var showArchivedAccounts by remember { mutableStateOf(false) }
                val accounts by remember(repo, showArchivedAccounts) {
                    repo.observeAccounts(includeArchived = showArchivedAccounts)
                }.collectAsState(initial = emptyList())
                val accountSummary by remember(repo) {
                    repo.observeAccountSummary(CurrencyCode.INR)
                }.collectAsState(
                    initial = AccountSummary(
                        currency = CurrencyCode.INR,
                        totalAssets = Money.zero(CurrencyCode.INR),
                        totalLiabilities = Money.zero(CurrencyCode.INR),
                        availableBalance = Money.zero(CurrencyCode.INR),
                        netWorth = Money.zero(CurrencyCode.INR),
                    ),
                )
                val transfers by remember(repo) { repo.observeTransfers() }.collectAsState(initial = emptyList())
                val categories by remember(repo) { repo.observeCategories() }.collectAsState(initial = emptyList())

                var txFilter by remember { mutableStateOf(TransactionFilter()) }
                var txSort by remember { mutableStateOf(TransactionSort.NEWEST_FIRST) }
                val transactions by remember(repo, txFilter, txSort) {
                    repo.observeTransactions(txFilter, txSort)
                }.collectAsState(initial = emptyList())
                val allTransactions by remember(repo) {
                    repo.observeTransactions()
                }.collectAsState(initial = emptyList())
                val budgets by remember(repo) {
                    repo.observeBudgets()
                }.collectAsState(initial = emptyList())
                val budgetOverview = remember(budgets, allTransactions) {
                    BudgetEngine.evaluateAll(
                        budgets = budgets,
                        transactions = allTransactions,
                        nowEpochMs = Clock.System.now().toEpochMilliseconds(),
                        currency = CurrencyCode.INR,
                    )
                }

                var showArchivedGoals by remember { mutableStateOf(false) }
                val goals by remember(repo, showArchivedGoals) {
                    repo.observeSavingsGoals(includeArchived = showArchivedGoals)
                }.collectAsState(initial = emptyList())
                val goalContributions by remember(repo) {
                    repo.observeAllGoalContributions()
                }.collectAsState(initial = emptyList())
                val goalEvaluations = remember(goals, goalContributions) {
                    val nowMs = Clock.System.now().toEpochMilliseconds()
                    goals.map { SavingsGoalEngine.evaluate(it, goalContributions, nowMs) }
                }

                var analyticsFilter by remember { mutableStateOf(AnalyticsFilter()) }
                val analyticsReport = remember(allTransactions, budgetOverview, analyticsFilter) {
                    AnalyticsEngine.analyze(
                        transactions = allTransactions,
                        budgetEvaluations = budgetOverview.evaluations,
                        filter = analyticsFilter,
                        nowEpochMs = Clock.System.now().toEpochMilliseconds(),
                    )
                }
                val wellnessReport = remember(analyticsReport, budgetOverview, goalEvaluations) {
                    WellnessEngine.evaluate(
                        analytics = analyticsReport,
                        budgetOverview = budgetOverview,
                        goalEvaluations = goalEvaluations,
                        currency = CurrencyCode.INR,
                    )
                }

                val bills by remember(repo) { repo.observeBills() }.collectAsState(initial = emptyList())
                val billPayments by remember(repo) { repo.observeBillPayments() }.collectAsState(initial = emptyList())
                val subscriptions by remember(repo) { repo.observeSubscriptions() }.collectAsState(initial = emptyList())

                val aiConsent by remember(repo) { repo.observeAIConsent() }.collectAsState(initial = AiConsentSettings())
                val aiMessages by remember(repo) { repo.observeAIConversations() }.collectAsState(initial = emptyList())
                val securitySettings by remember(repo) { repo.observeSecuritySettings() }.collectAsState(
                    initial = com.pocketpilot.data.repository.SecuritySettingsState(),
                )
                val syncOperations by remember(repo) { repo.observeSyncOperations() }.collectAsState(initial = emptyList())
                val syncConflicts by remember(repo) { repo.observeSyncConflicts() }.collectAsState(initial = emptyList())

                var isAppLocked by remember(securitySettings.appLockEnabled) {
                    mutableStateOf(securitySettings.appLockEnabled)
                }
                var pinInput by remember { mutableStateOf("") }
                var pinError by remember { mutableStateOf<String?>(null) }
                val lockoutTracker = remember { PinLockoutTracker() }
                val readOnlyTools = remember(
                    accountSummary,
                    accounts,
                    categories,
                    allTransactions,
                    budgets,
                    goals,
                    goalContributions,
                ) {
                    SnapshotReadOnlyFinancialTools(
                        currency = CurrencyCode.INR,
                        nowEpochMs = Clock.System.now().toEpochMilliseconds(),
                        accountSummary = accountSummary,
                        accounts = accounts,
                        categories = categories,
                        transactions = allTransactions,
                        budgets = budgets,
                        goals = goals,
                        goalContributions = goalContributions,
                    )
                }
                val simulatorBaseline = remember(accountSummary, dashboardState) {
                    SimulatorBaseline(
                        currency = CurrencyCode.INR,
                        availableBalance = accountSummary.availableBalance,
                        monthlyIncome = dashboardState.monthlyIncome,
                        monthlyExpenses = dashboardState.monthlyExpenses,
                        reserveBuffer = Money.ofMajor(25_000, CurrencyCode.INR),
                    )
                }

                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(colors.midnightBackground),
                ) {
                    if (isAppLocked && securitySettings.appLockEnabled) {
                        Box(
                            modifier = Modifier.fillMaxSize().padding(24.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            com.pocketpilot.core.ui.components.PocketCard(modifier = Modifier.width(360.dp)) {
                                Text("PocketPilot AI Locked", style = MaterialTheme.typography.headlineMedium, color = colors.textPrimary)
                                Spacer(modifier = Modifier.height(6.dp))
                                Text("Enter your PIN to unlock financial data.", style = MaterialTheme.typography.bodyMedium, color = colors.textMuted)
                                Spacer(modifier = Modifier.height(12.dp))
                                com.pocketpilot.core.ui.components.PocketTextField(
                                    value = pinInput,
                                    onValueChange = { pinInput = it; pinError = null },
                                    label = "PIN",
                                    isError = pinError != null,
                                    supportingText = pinError,
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                com.pocketpilot.core.ui.components.PocketPrimaryButton(
                                    text = "Unlock",
                                    onClick = {
                                        val now = Clock.System.now().toEpochMilliseconds()
                                        if (lockoutTracker.isLockedOut(now)) {
                                            val secs = lockoutTracker.remainingLockoutSeconds(now)
                                            pinError = "Too many attempts. Try again in ${secs}s."
                                        } else if (PinHasher.verifyPin(pinInput, securitySettings.pinSalt, securitySettings.pinHash)) {
                                            lockoutTracker.reset()
                                            isAppLocked = false
                                            pinInput = ""
                                            pinError = null
                                        } else {
                                            lockoutTracker.recordFailure(now)
                                            val secs = lockoutTracker.remainingLockoutSeconds(now)
                                            pinError = if (secs > 0) "Incorrect PIN. Locked for ${secs}s." else "Incorrect PIN"
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                        }
                        return@BoxWithConstraints
                    }
                    val isWideScreen = maxWidth >= 840.dp

                    val contentSlot: @Composable () -> Unit = {
                        DestinationContent(
                            destination = selectedDestination,
                            isWideLayout = isWideScreen,
                            dashboardState = dashboardState,
                            dashboardViewModel = dashboardViewModel,
                            repository = repo,
                            accounts = accounts,
                            accountSummary = accountSummary,
                            transfers = transfers,
                            showArchivedAccounts = showArchivedAccounts,
                            onToggleShowArchived = { showArchivedAccounts = it },
                            transactions = transactions,
                            categories = categories,
                            txFilter = txFilter,
                            txSort = txSort,
                            onTxFilterChange = { txFilter = it },
                            onTxSortChange = { txSort = it },
                            budgetOverview = budgetOverview,
                            goalEvaluations = goalEvaluations,
                            showArchivedGoals = showArchivedGoals,
                            onToggleShowArchivedGoals = { showArchivedGoals = it },
                            analyticsReport = analyticsReport,
                            analyticsFilter = analyticsFilter,
                            onAnalyticsFilterChange = { analyticsFilter = it },
                            wellnessReport = wellnessReport,
                            aiMessages = aiMessages,
                            aiConsent = aiConsent,
                            readOnlyTools = readOnlyTools,
                            simulatorBaseline = simulatorBaseline,
                            goals = goals,
                            goalContributions = goalContributions,
                            bills = bills,
                            billPayments = billPayments,
                            subscriptions = subscriptions,
                            securitySettings = securitySettings,
                            syncOperations = syncOperations,
                            syncConflicts = syncConflicts,
                            onLockNow = { isAppLocked = true },
                            onNavigate = { selectedDestination = it },
                            onNavigateHome = { selectedDestination = PocketPilotDestination.HOME },
                        )
                    }

                    if (isWideScreen) {
                        Row(modifier = Modifier.fillMaxSize()) {
                            SidebarNavigation(
                                selected = selectedDestination,
                                expanded = sidebarExpanded,
                                darkTheme = darkTheme,
                                onSelect = { selectedDestination = it },
                                onToggleExpand = { sidebarExpanded = !sidebarExpanded },
                                onToggleTheme = { darkTheme = !darkTheme },
                            )
                            Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                                contentSlot()
                            }
                        }
                    } else {
                        val drawerState = rememberDrawerState(DrawerValue.Closed)

                        ModalNavigationDrawer(
                            drawerState = drawerState,
                            drawerContent = {
                                ModalDrawerSheet(drawerContainerColor = colors.deepSurface) {
                                    Spacer(modifier = Modifier.height(16.dp))
                                    Text(
                                        text = "PocketPilot AI",
                                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                        color = colors.emeraldAccent,
                                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                                    )
                                    HorizontalDivider(color = colors.cardBorder)
                                    LazyColumn(modifier = Modifier.padding(vertical = 8.dp)) {
                                        items(PocketPilotDestination.entries) { dest ->
                                            NavigationDrawerItem(
                                                selected = selectedDestination == dest,
                                                onClick = {
                                                    selectedDestination = dest
                                                    appScope.launch { drawerState.close() }
                                                },
                                                icon = { Icon(dest.icon, contentDescription = null) },
                                                label = { Text(dest.label) },
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 2.dp),
                                            )
                                        }
                                    }
                                }
                            },
                        ) {
                            Scaffold(
                                containerColor = colors.midnightBackground,
                                topBar = {
                                    TopAppBar(
                                        colors = TopAppBarDefaults.topAppBarColors(
                                            containerColor = colors.deepSurface,
                                            titleContentColor = colors.textPrimary,
                                        ),
                                        navigationIcon = {
                                            IconButton(onClick = { appScope.launch { drawerState.open() } }) {
                                                Icon(Icons.Outlined.Menu, contentDescription = "Open menu", tint = colors.textPrimary)
                                            }
                                        },
                                        title = { Text(selectedDestination.label, style = MaterialTheme.typography.titleLarge) },
                                        actions = {
                                            IconButton(onClick = { darkTheme = !darkTheme }) {
                                                Icon(
                                                    imageVector = if (darkTheme) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
                                                    contentDescription = "Toggle theme",
                                                    tint = colors.textSecondary,
                                                )
                                            }
                                        },
                                    )
                                },
                                bottomBar = {
                                    NavigationBar(containerColor = colors.deepSurface) {
                                        PocketPilotDestination.entries
                                            .filter { it.isPrimaryBottomNav }
                                            .forEach { dest ->
                                                NavigationBarItem(
                                                    selected = selectedDestination == dest,
                                                    onClick = { selectedDestination = dest },
                                                    icon = { Icon(dest.icon, contentDescription = dest.label) },
                                                    label = { Text(dest.label, maxLines = 1) },
                                                    colors = NavigationBarItemDefaults.colors(
                                                        selectedIconColor = colors.emeraldAccent,
                                                        selectedTextColor = colors.emeraldAccent,
                                                        indicatorColor = colors.emeraldContainer,
                                                        unselectedIconColor = colors.textMuted,
                                                        unselectedTextColor = colors.textMuted,
                                                    ),
                                                )
                                            }
                                    }
                                },
                            ) { innerPadding ->
                                Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                                    contentSlot()
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SidebarNavigation(
    selected: PocketPilotDestination,
    expanded: Boolean,
    darkTheme: Boolean,
    onSelect: (PocketPilotDestination) -> Unit,
    onToggleExpand: () -> Unit,
    onToggleTheme: () -> Unit,
) {
    val colors = PocketPilotThemeTokens.colors
    Surface(
        modifier = Modifier
            .fillMaxHeight()
            .width(if (expanded) 240.dp else 76.dp)
            .animateContentSize(),
        color = colors.deepSurface,
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(12.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (expanded) {
                        Column {
                            Text(
                                text = "PocketPilot AI",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = colors.emeraldAccent,
                            )
                            Text(
                                text = "Personal Finance OS",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textMuted,
                            )
                        }
                    }
                    IconButton(onClick = onToggleExpand, modifier = Modifier.size(32.dp)) {
                        Icon(
                            imageVector = if (expanded) Icons.Outlined.ChevronLeft else Icons.Outlined.ChevronRight,
                            contentDescription = "Toggle sidebar",
                            tint = colors.textSecondary,
                        )
                    }
                }

                HorizontalDivider(color = colors.cardBorder)
                Spacer(modifier = Modifier.height(6.dp))

                LazyColumn(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    items(PocketPilotDestination.entries) { dest ->
                        val isSelected = dest == selected
                        Surface(
                            onClick = { onSelect(dest) },
                            shape = RoundedCornerShape(12.dp),
                            color = if (isSelected) colors.emeraldContainer else colors.deepSurface,
                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Icon(
                                    imageVector = dest.icon,
                                    contentDescription = dest.label,
                                    tint = if (isSelected) colors.emeraldAccent else colors.textMuted,
                                    modifier = Modifier.size(20.dp),
                                )
                                if (expanded) {
                                    Text(
                                        text = dest.label,
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                        ),
                                        color = if (isSelected) colors.emeraldAccent else colors.textSecondary,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Surface(
                onClick = onToggleTheme,
                shape = RoundedCornerShape(12.dp),
                color = colors.elevatedSurface,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = if (darkTheme) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
                        contentDescription = "Toggle theme",
                        tint = colors.textSecondary,
                        modifier = Modifier.size(18.dp),
                    )
                    if (expanded) {
                        Text(
                            text = if (darkTheme) "Light Mode" else "Dark Mode",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.textSecondary,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DestinationContent(
    destination: PocketPilotDestination,
    isWideLayout: Boolean,
    dashboardState: DashboardUiState,
    dashboardViewModel: DashboardViewModel,
    repository: FinanceRepository,
    accounts: List<com.pocketpilot.domain.model.FinancialAccount>,
    accountSummary: AccountSummary,
    transfers: List<com.pocketpilot.domain.model.TransferRecord>,
    showArchivedAccounts: Boolean,
    onToggleShowArchived: (Boolean) -> Unit,
    transactions: List<com.pocketpilot.domain.model.TransactionItem>,
    categories: List<com.pocketpilot.domain.model.Category>,
    txFilter: TransactionFilter,
    txSort: TransactionSort,
    onTxFilterChange: (TransactionFilter) -> Unit,
    onTxSortChange: (TransactionSort) -> Unit,
    budgetOverview: BudgetOverview,
    goalEvaluations: List<GoalEvaluation>,
    showArchivedGoals: Boolean,
    onToggleShowArchivedGoals: (Boolean) -> Unit,
    analyticsReport: com.pocketpilot.domain.analytics.AnalyticsReport,
    analyticsFilter: AnalyticsFilter,
    onAnalyticsFilterChange: (AnalyticsFilter) -> Unit,
    wellnessReport: WellnessReport,
    aiMessages: List<AiMessage>,
    aiConsent: AiConsentSettings,
    readOnlyTools: ReadOnlyFinancialTools,
    simulatorBaseline: SimulatorBaseline,
    goals: List<SavingsGoal>,
    goalContributions: List<com.pocketpilot.domain.goals.GoalContribution>,
    bills: List<com.pocketpilot.domain.bills.BillItem>,
    billPayments: List<com.pocketpilot.domain.bills.BillPaymentRecord>,
    subscriptions: List<com.pocketpilot.domain.bills.SubscriptionItem>,
    securitySettings: com.pocketpilot.data.repository.SecuritySettingsState,
    syncOperations: List<SyncOperationItem>,
    syncConflicts: List<SyncConflictItem>,
    onLockNow: () -> Unit,
    onNavigate: (PocketPilotDestination) -> Unit,
    onNavigateHome: () -> Unit,
) {
    when (destination) {
        PocketPilotDestination.HOME -> DashboardScreen(
            state = dashboardState,
            isWideLayout = isWideLayout,
            onToggleSensitive = dashboardViewModel::toggleSensitiveVisibility,
            onToggleCustomize = dashboardViewModel::toggleWidgetCustomization,
            onToggleWidget = dashboardViewModel::setWidgetVisible,
            onQuickImportCsv = { onNavigate(PocketPilotDestination.CSV_IMPORT) },
            onQuickCreateBudget = { onNavigate(PocketPilotDestination.BUDGETS) },
            onQuickOpenWellness = { onNavigate(PocketPilotDestination.WELLNESS) },
            onQuickOpenAi = { onNavigate(PocketPilotDestination.AI_ASSISTANT) },
            onQuickOpenSimulator = { onNavigate(PocketPilotDestination.SIMULATOR) },
            onQuickOpenVoice = { onNavigate(PocketPilotDestination.VOICE_ENTRY) },
            onQuickOpenBills = { onNavigate(PocketPilotDestination.BILLS) },
        )

        PocketPilotDestination.ACCOUNTS -> AccountsScreen(
            accounts = accounts,
            summary = accountSummary,
            transfers = transfers,
            showArchived = showArchivedAccounts,
            onToggleShowArchived = onToggleShowArchived,
            repository = repository,
            isSensitiveHidden = dashboardState.isSensitiveHidden,
        )

        PocketPilotDestination.TRANSACTIONS -> TransactionsScreen(
            transactions = transactions,
            accounts = accounts,
            categories = categories,
            filter = txFilter,
            sort = txSort,
            onFilterChange = onTxFilterChange,
            onSortChange = onTxSortChange,
            repository = repository,
            isSensitiveHidden = dashboardState.isSensitiveHidden,
        )

        PocketPilotDestination.CSV_IMPORT -> CsvImportScreen(
            accounts = accounts,
            categories = categories,
            repository = repository,
            isSensitiveHidden = dashboardState.isSensitiveHidden,
            onImportCompleted = { result ->
                dashboardViewModel.recordImportActivity(result)
            },
        )

        PocketPilotDestination.BUDGETS -> BudgetsScreen(
            overview = budgetOverview,
            categories = categories,
            repository = repository,
            isSensitiveHidden = dashboardState.isSensitiveHidden,
        )

        PocketPilotDestination.SAVINGS_GOALS -> SavingsGoalsScreen(
            evaluations = goalEvaluations,
            accounts = accounts,
            showArchived = showArchivedGoals,
            onToggleShowArchived = onToggleShowArchivedGoals,
            repository = repository,
            isSensitiveHidden = dashboardState.isSensitiveHidden,
        )

        PocketPilotDestination.ANALYTICS -> AnalyticsScreen(
            report = analyticsReport,
            filter = analyticsFilter,
            accounts = accounts,
            onFilterChange = onAnalyticsFilterChange,
            isSensitiveHidden = dashboardState.isSensitiveHidden,
        )

        PocketPilotDestination.WELLNESS -> WellnessScreen(
            report = wellnessReport,
        )

        PocketPilotDestination.AI_ASSISTANT -> AiAssistantScreen(
            messages = aiMessages,
            consent = aiConsent,
            tools = readOnlyTools,
            repository = repository,
        )

        PocketPilotDestination.SIMULATOR -> SimulatorScreen(
            baseline = simulatorBaseline,
            goals = goals,
            goalContributions = goalContributions,
            isSensitiveHidden = dashboardState.isSensitiveHidden,
        )

        PocketPilotDestination.VOICE_ENTRY -> VoiceEntryScreen(
            accounts = accounts,
            categories = categories,
            repository = repository,
        )

        PocketPilotDestination.BILLS -> BillsSubscriptionsScreen(
            bills = bills,
            billPayments = billPayments,
            subscriptions = subscriptions,
            accounts = accounts,
            repository = repository,
            isSensitiveHidden = dashboardState.isSensitiveHidden,
        )

        PocketPilotDestination.SECURITY -> SecurityPrivacyScreen(
            security = securitySettings,
            consent = aiConsent,
            syncOperations = syncOperations,
            syncConflicts = syncConflicts,
            repository = repository,
            onLockNow = onLockNow,
        )

        PocketPilotDestination.BANK_CONNECTIONS -> BankConnectionsScreen(
            repository = repository,
            onOpenManualAccounts = { onNavigate(PocketPilotDestination.ACCOUNTS) },
            onOpenCsvImport = { onNavigate(PocketPilotDestination.CSV_IMPORT) },
            isSensitiveHidden = dashboardState.isSensitiveHidden,
        )

        else -> Box(
            modifier = Modifier.fillMaxSize().padding(24.dp),
            contentAlignment = Alignment.Center,
        ) {
            PocketEmptyState(
                title = destination.label,
                description = "Module scheduled for Phase ${destination.plannedPhase} in the PocketPilot AI roadmap.",
                icon = destination.icon,
                actionLabel = "Back to Dashboard",
                onAction = onNavigateHome,
            )
        }
    }
}
