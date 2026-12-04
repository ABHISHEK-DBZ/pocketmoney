package com.pocketpilot

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pocketpilot.core.money.CurrencyCode
import com.pocketpilot.core.money.Money
import com.pocketpilot.core.ui.components.AmbientBackgroundLayer
import com.pocketpilot.core.ui.components.AmbientMode
import com.pocketpilot.core.ui.components.NotificationBadge
import com.pocketpilot.core.ui.components.PocketCard
import com.pocketpilot.core.ui.components.PocketErrorState
import com.pocketpilot.core.ui.components.PocketFab
import com.pocketpilot.core.ui.components.PocketIconButton
import com.pocketpilot.core.ui.components.PocketLoadingState
import com.pocketpilot.core.ui.components.PocketPilotAppBar
import com.pocketpilot.core.ui.components.PocketPilotBrandHeader
import com.pocketpilot.core.ui.components.PocketPilotBrandMark
import com.pocketpilot.core.ui.components.PocketCommandSearchDialog
import com.pocketpilot.core.ui.components.PocketFloatingNavBar
import com.pocketpilot.core.ui.components.PocketPrimaryButton
import com.pocketpilot.core.ui.components.PocketQuickCalculatorSheet
import com.pocketpilot.core.ui.components.PocketSnackbar
import com.pocketpilot.core.ui.components.PocketSnowGlobeWidget
import com.pocketpilot.core.ui.components.PocketSuccessRevealOverlay
import com.pocketpilot.core.ui.components.PocketTextField
import com.pocketpilot.core.ui.components.PrimaryButton
import com.pocketpilot.core.ui.components.SyncDisplayState
import com.pocketpilot.core.ui.components.SyncStatusIndicator
import com.pocketpilot.core.ui.components.WebWorkspaceShell
import com.pocketpilot.core.ui.motion.ThemeTransitionOverlay
import com.pocketpilot.core.ui.motion.pocketSpringPress
import com.pocketpilot.core.ui.navigation.PlatformBackHandler
import com.pocketpilot.core.ui.theme.AppThemeMode
import com.pocketpilot.core.ui.theme.PocketPilotTheme
import com.pocketpilot.core.ui.theme.PocketPilotThemeTokens
import com.pocketpilot.data.db.DatabaseFactory
import com.pocketpilot.data.db.createPlatformSqlDriver
import com.pocketpilot.data.repository.FinanceRepository
import com.pocketpilot.data.repository.SqlDelightFinanceRepository
import com.pocketpilot.data.repository.UserProfileSettingsState
import com.pocketpilot.domain.analytics.AnalyticsEngine
import com.pocketpilot.domain.analytics.AnalyticsFilter
import com.pocketpilot.domain.budget.BudgetEngine
import com.pocketpilot.domain.budget.BudgetOverview
import com.pocketpilot.domain.goals.ContributionFrequency
import com.pocketpilot.domain.goals.GoalEvaluation
import com.pocketpilot.domain.goals.GoalPriority
import com.pocketpilot.domain.goals.GoalTemplate
import com.pocketpilot.domain.goals.SavingsGoal
import com.pocketpilot.domain.goals.SavingsGoalEngine
import com.pocketpilot.domain.model.AccountSummary
import com.pocketpilot.domain.model.TransactionFilter
import com.pocketpilot.domain.model.TransactionKind
import com.pocketpilot.domain.model.TransactionSort
import com.pocketpilot.domain.notifications.AppNotificationItem
import com.pocketpilot.domain.notifications.ReminderPlanner
import com.pocketpilot.domain.notifications.ReminderScheduleResult
import com.pocketpilot.domain.notifications.ReminderScheduler
import com.pocketpilot.domain.security.PinHasher
import com.pocketpilot.domain.security.PinLockoutTracker
import com.pocketpilot.domain.simulator.SimulatorBaseline
import com.pocketpilot.domain.sync.ConflictResolution
import com.pocketpilot.domain.sync.SyncConflictItem
import com.pocketpilot.domain.sync.SyncOpStatus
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
import com.pocketpilot.feature.dashboard.WebDashboardScreen
import com.pocketpilot.feature.goals.SavingsGoalsScreen
import com.pocketpilot.feature.navigation.MoreDestinationsScreen
import com.pocketpilot.feature.navigation.PocketPilotDestination
import com.pocketpilot.feature.notifications.NotificationCentreScreen
import com.pocketpilot.feature.onboarding.OnboardingScreen
import com.pocketpilot.feature.security.PinLockScreen
import com.pocketpilot.feature.security.SecurityPrivacyScreen
import com.pocketpilot.feature.settings.SettingsScreen
import com.pocketpilot.feature.simulator.SimulatorScreen
import com.pocketpilot.feature.transactions.TransactionsScreen
import com.pocketpilot.feature.voice.VoiceEntryScreen
import com.pocketpilot.feature.wellness.WellnessScreen
import com.pocketpilot.intelligence.ai.AiConsentSettings
import com.pocketpilot.intelligence.ai.AiMessage
import com.pocketpilot.intelligence.ai.ReadOnlyFinancialTools
import com.pocketpilot.intelligence.ai.SnapshotReadOnlyFinancialTools
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.datetime.Clock

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PocketPilotApp(isWebExperience: Boolean = false) {
    var themeMode by remember(isWebExperience) {
        mutableStateOf(if (isWebExperience) AppThemeMode.LIGHT else AppThemeMode.DARK)
    }
    var themeTransitionKey by remember { mutableIntStateOf(0) }
    val systemDark = isSystemInDarkTheme()
    val darkTheme = when (themeMode) {
        AppThemeMode.LIGHT -> false
        AppThemeMode.DARK -> true
        AppThemeMode.SYSTEM -> systemDark
    }
    val onSetThemeMode: (AppThemeMode) -> Unit = { nextMode ->
        if (nextMode != themeMode) {
            themeMode = nextMode
            themeTransitionKey++
        }
    }
    val onSetDarkTheme: (Boolean) -> Unit = { dark ->
        onSetThemeMode(if (dark) AppThemeMode.DARK else AppThemeMode.LIGHT)
    }

    val navBackStack = remember { mutableStateListOf(PocketPilotDestination.HOME) }
    val selectedDestination = navBackStack.lastOrNull() ?: PocketPilotDestination.HOME
    val navigateTo: (PocketPilotDestination) -> Unit = { dest ->
        if (dest != selectedDestination) {
            if (dest == PocketPilotDestination.HOME) {
                navBackStack.clear()
                navBackStack.add(PocketPilotDestination.HOME)
            } else {
                navBackStack.remove(dest)
                navBackStack.add(dest)
            }
        }
    }
    val navigateBack: () -> Boolean = {
        when {
            navBackStack.size > 1 -> {
                navBackStack.removeAt(navBackStack.lastIndex)
                true
            }
            selectedDestination != PocketPilotDestination.HOME -> {
                navBackStack.clear()
                navBackStack.add(PocketPilotDestination.HOME)
                true
            }
            else -> false
        }
    }
    var sidebarExpanded by remember { mutableStateOf(true) }

    val appScope = rememberCoroutineScope()
    var repository by remember { mutableStateOf<FinanceRepository?>(null) }
    var dbInitError by remember { mutableStateOf<String?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        try {
            val driver = createPlatformSqlDriver()
            val db = DatabaseFactory.createDatabase(driver)
            val repo = SqlDelightFinanceRepository(db)
            repo.seedDefaultCategoriesIfEmpty()
            repository = repo
        } catch (e: Throwable) {
            dbInitError = e.message ?: "Failed to initialize local database"
        }
    }

    val userSettingsState = if (repository != null) {
        remember(repository) { repository!!.observeUserSettings() }.collectAsState(initial = UserProfileSettingsState())
    } else {
        remember { mutableStateOf(UserProfileSettingsState()) }
    }
    val userSettings = userSettingsState.value

    PocketPilotTheme(
        darkTheme = darkTheme,
        reducedMotion = userSettings.reducedMotion,
        useWebSaaSPalette = isWebExperience,
    ) {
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
                PocketLoadingState("Initializing local-first SQLDelight ledger…")
            }

            else -> {
                val repo = repository!!
                val activeCurrency = userSettings.preferredCurrency
                val dashboardViewModel = remember(repo) { DashboardViewModel(repo, appScope) }
                val dashboardState by dashboardViewModel.uiState.collectAsState()

                var showArchivedAccounts by remember { mutableStateOf(false) }
                val accounts by remember(repo, showArchivedAccounts) {
                    repo.observeAccounts(includeArchived = showArchivedAccounts)
                }.collectAsState(initial = emptyList())
                val accountSummary by remember(repo, activeCurrency) {
                    repo.observeAccountSummary(activeCurrency)
                }.collectAsState(
                    initial = AccountSummary(
                        currency = activeCurrency,
                        totalAssets = Money.zero(activeCurrency),
                        totalLiabilities = Money.zero(activeCurrency),
                        availableBalance = Money.zero(activeCurrency),
                        netWorth = Money.zero(activeCurrency),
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
                val budgetOverview by produceState(
                    initialValue = BudgetEngine.evaluateAll(
                        budgets = emptyList(),
                        transactions = emptyList(),
                        nowEpochMs = 0L,
                        currency = activeCurrency,
                    ),
                    budgets,
                    allTransactions,
                    activeCurrency,
                ) {
                    value = withContext(Dispatchers.Default) {
                        BudgetEngine.evaluateAll(
                            budgets = budgets,
                            transactions = allTransactions,
                            nowEpochMs = Clock.System.now().toEpochMilliseconds(),
                            currency = activeCurrency,
                        )
                    }
                }

                var showArchivedGoals by remember { mutableStateOf(false) }
                val goals by remember(repo, showArchivedGoals) {
                    repo.observeSavingsGoals(includeArchived = showArchivedGoals)
                }.collectAsState(initial = emptyList())
                val goalContributions by remember(repo) {
                    repo.observeAllGoalContributions()
                }.collectAsState(initial = emptyList())
                val goalEvaluations by produceState(
                    initialValue = emptyList<GoalEvaluation>(),
                    goals,
                    goalContributions,
                ) {
                    value = withContext(Dispatchers.Default) {
                        val nowMs = Clock.System.now().toEpochMilliseconds()
                        goals.map { SavingsGoalEngine.evaluate(it, goalContributions, nowMs) }
                    }
                }

                var analyticsFilter by remember { mutableStateOf(AnalyticsFilter(currency = activeCurrency)) }
                val analyticsReport by produceState(
                    initialValue = AnalyticsEngine.analyze(
                        transactions = emptyList(),
                        budgetEvaluations = emptyList(),
                        filter = analyticsFilter,
                        nowEpochMs = Clock.System.now().toEpochMilliseconds(),
                    ),
                    allTransactions,
                    budgetOverview,
                    analyticsFilter,
                ) {
                    value = withContext(Dispatchers.Default) {
                        AnalyticsEngine.analyze(
                            transactions = allTransactions,
                            budgetEvaluations = budgetOverview.evaluations,
                            filter = analyticsFilter,
                            nowEpochMs = Clock.System.now().toEpochMilliseconds(),
                        )
                    }
                }
                val wellnessReport by produceState(
                    initialValue = WellnessEngine.evaluate(
                        analytics = analyticsReport,
                        budgetOverview = budgetOverview,
                        goalEvaluations = goalEvaluations,
                        currency = activeCurrency,
                    ),
                    analyticsReport,
                    budgetOverview,
                    goalEvaluations,
                    activeCurrency,
                ) {
                    value = withContext(Dispatchers.Default) {
                        WellnessEngine.evaluate(
                            analytics = analyticsReport,
                            budgetOverview = budgetOverview,
                            goalEvaluations = goalEvaluations,
                            currency = activeCurrency,
                        )
                    }
                }

                val bills by remember(repo) { repo.observeBills() }.collectAsState(initial = emptyList())
                val billPayments by remember(repo) { repo.observeBillPayments() }.collectAsState(initial = emptyList())
                val subscriptions by remember(repo) { repo.observeSubscriptions() }.collectAsState(initial = emptyList())
                val notifications by remember(repo) { repo.observeNotifications() }.collectAsState(initial = emptyList())
                val unreadNotificationsCount = notifications.count { !it.isRead }

                val aiConsent by remember(repo) { repo.observeAIConsent() }.collectAsState(initial = AiConsentSettings())
                val aiMessages by remember(repo) { repo.observeAIConversations() }.collectAsState(initial = emptyList())
                val securitySettings by remember(repo) { repo.observeSecuritySettings() }.collectAsState(
                    initial = com.pocketpilot.data.repository.SecuritySettingsState(),
                )
                val syncOperations by remember(repo) { repo.observeSyncOperations() }.collectAsState(initial = emptyList())
                val syncConflicts by remember(repo) { repo.observeSyncConflicts() }.collectAsState(initial = emptyList())

                var platformReminderMessage by remember { mutableStateOf("In-app notification centre active.") }
                LaunchedEffect(bills, subscriptions, userSettings.notificationsEnabled) {
                    val planned = ReminderPlanner.planReminders(
                        bills = bills,
                        subscriptions = subscriptions,
                        nowEpochMs = Clock.System.now().toEpochMilliseconds(),
                    )
                    platformReminderMessage = if (!userSettings.notificationsEnabled) {
                        "System notifications disabled in Settings; alerts remain in Notification Centre."
                    } else {
                        when (val res = ReminderScheduler.scheduleReminders(planned)) {
                            is ReminderScheduleResult.Scheduled -> "${res.count} local reminder(s) scheduled on this device."
                            is ReminderScheduleResult.PermissionDenied -> res.reason
                            is ReminderScheduleResult.Unsupported -> res.reason
                        }
                    }
                }

                val syncDisplayState = remember(aiConsent.syncConsentEnabled, syncOperations, syncConflicts, userSettings.demoModeEnabled) {
                    when {
                        userSettings.demoModeEnabled -> SyncDisplayState.LOCAL_ONLY
                        !aiConsent.syncConsentEnabled -> SyncDisplayState.LOCAL_ONLY
                        syncConflicts.any { it.resolution == ConflictResolution.OPEN } -> SyncDisplayState.CONFLICT
                        syncOperations.any { it.status == SyncOpStatus.PENDING || it.status == SyncOpStatus.FAILED } -> SyncDisplayState.SYNC_PENDING
                        else -> SyncDisplayState.SERVER_NOT_CONFIGURED
                    }
                }

                var isAppLocked by remember(securitySettings.appLockEnabled) {
                    mutableStateOf(securitySettings.appLockEnabled)
                }
                val lockoutTracker = remember { PinLockoutTracker() }
                val readOnlyTools = remember(
                    activeCurrency,
                    accountSummary,
                    accounts,
                    categories,
                    allTransactions,
                    budgets,
                    goals,
                    goalContributions,
                ) {
                    SnapshotReadOnlyFinancialTools(
                        currency = activeCurrency,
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
                val simulatorBaseline = remember(accountSummary, dashboardState, activeCurrency, userSettings.emergencyReserveMonths) {
                    val reserveMinor = dashboardState.monthlyExpenses.minorUnits * userSettings.emergencyReserveMonths
                    SimulatorBaseline(
                        currency = activeCurrency,
                        availableBalance = accountSummary.availableBalance,
                        monthlyIncome = dashboardState.monthlyIncome,
                        monthlyExpenses = dashboardState.monthlyExpenses,
                        reserveBuffer = Money(reserveMinor, activeCurrency),
                    )
                }

                // Show first-launch onboarding when not completed and ledger is empty
                if (!userSettings.onboardingCompleted && accounts.isEmpty() && allTransactions.isEmpty()) {
                    OnboardingScreen(
                        initialCurrency = activeCurrency,
                        onCreateFirstAccount = { name, type, openingBalance ->
                            repo.createAccount(name = name, type = type, openingBalance = openingBalance)
                        },
                        onCreateOptionalGoal = { title, target ->
                            repo.createSavingsGoal(
                                title = title,
                                description = "Created during onboarding",
                                template = GoalTemplate.EMERGENCY_FUND,
                                targetAmount = target,
                                initialSavedAmount = Money.zero(target.currency),
                                targetDateEpochMs = Clock.System.now().toEpochMilliseconds() + 180L * 86_400_000L,
                                contributionFrequency = ContributionFrequency.MONTHLY,
                                plannedContribution = Money(target.minorUnits / 6L, target.currency),
                                priority = GoalPriority.HIGH,
                            )
                        },
                        onCompleteOnboarding = { name, currency, notifEnabled, leadDays, startDemo ->
                            repo.saveUserSettings(
                                userSettings.copy(
                                    profileName = name.trim(),
                                    preferredCurrency = currency,
                                    onboardingCompleted = true,
                                    notificationsEnabled = notifEnabled,
                                    notificationLeadDays = leadDays,
                                    demoModeEnabled = startDemo,
                                ),
                            )
                            if (startDemo) {
                                repo.seedDemoWorkspace()
                            }
                        },
                    )
                    return@PocketPilotTheme
                }

                var showCommandSearch by remember { mutableStateOf(false) }
                var quickEntryKind by remember { mutableStateOf<TransactionKind?>(null) }
                var successRevealData by remember { mutableStateOf<Pair<String, String>?>(null) }

                val canHandleBack = successRevealData != null ||
                    quickEntryKind != null ||
                    showCommandSearch ||
                    navBackStack.size > 1 ||
                    selectedDestination != PocketPilotDestination.HOME

                PlatformBackHandler(enabled = canHandleBack) {
                    when {
                        successRevealData != null -> successRevealData = null
                        quickEntryKind != null -> quickEntryKind = null
                        showCommandSearch -> showCommandSearch = false
                        else -> navigateBack()
                    }
                }

                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(colors.midnightBackground)
                        .onPreviewKeyEvent { event ->
                            if (event.type == KeyEventType.KeyDown &&
                                (event.isCtrlPressed || event.isMetaPressed) &&
                                event.key == Key.K
                            ) {
                                showCommandSearch = !showCommandSearch
                                true
                            } else {
                                false
                            }
                        },
                ) {
                    val ambient = AmbientMode.entries.firstOrNull { it.name == userSettings.ambientMode } ?: AmbientMode.OFF
                    AmbientBackgroundLayer(
                        mode = ambient,
                        isVisible = !isAppLocked,
                    )
                    if (isAppLocked && securitySettings.appLockEnabled) {
                        PinLockScreen(
                            pinSalt = securitySettings.pinSalt,
                            pinHash = securitySettings.pinHash,
                            biometricEnabled = securitySettings.biometricEnabled,
                            lockoutTracker = lockoutTracker,
                            onUnlocked = { isAppLocked = false },
                        )
                        return@BoxWithConstraints
                    }

                    val isExpanded = maxWidth >= 1024.dp
                    val isMedium = maxWidth >= 600.dp && maxWidth < 1024.dp
                    val isWideLayout = maxWidth >= 840.dp

                    val reducedMotion = PocketPilotThemeTokens.motion.reducedMotion
                    val contentSlot: @Composable () -> Unit = {
                        AnimatedContent(
                            targetState = selectedDestination,
                            contentKey = { it.name },
                            transitionSpec = {
                                if (reducedMotion) {
                                    fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                                } else {
                                    (fadeIn(tween(135)) + slideInVertically(tween(135)) { it / 40 }) togetherWith
                                        fadeOut(tween(90))
                                }
                            },
                        ) { activeDest ->
                            DestinationContent(
                                destination = activeDest,
                                isWebExperience = isWebExperience,
                                isWideLayout = isWideLayout,
                                darkTheme = darkTheme,
                                themeMode = themeMode,
                                onThemeModeChange = onSetThemeMode,
                                onToggleTheme = onSetDarkTheme,
                                userSettings = userSettings,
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
                                notifications = notifications,
                                unreadNotificationsCount = unreadNotificationsCount,
                                platformReminderMessage = platformReminderMessage,
                                onShowMessage = { msg -> appScope.launch { snackbarHostState.showSnackbar(msg) } },
                                securitySettings = securitySettings,
                                syncOperations = syncOperations,
                                syncConflicts = syncConflicts,
                                onLockNow = { isAppLocked = true },
                                onQuickEntry = { kind ->
                                    if (accounts.any { !it.isArchived } && categories.isNotEmpty()) {
                                        quickEntryKind = kind
                                    } else {
                                        navigateTo(PocketPilotDestination.ACCOUNTS)
                                        appScope.launch { snackbarHostState.showSnackbar("Create an account first to record transactions.") }
                                    }
                                },
                                onNavigate = navigateTo,
                            )
                        }
                    }

                    when {
                        isWebExperience -> {
                            WebWorkspaceShell(
                                selectedDestination = selectedDestination,
                                profileName = userSettings.profileName,
                                wellnessScore = wellnessReport.totalScore,
                                unreadNotificationsCount = unreadNotificationsCount,
                                syncState = syncDisplayState,
                                darkTheme = darkTheme,
                                snackbarHostState = snackbarHostState,
                                onNavigate = navigateTo,
                                onOpenSearch = { showCommandSearch = true },
                                onQuickAdd = {
                                    if (accounts.any { !it.isArchived } && categories.isNotEmpty()) {
                                        quickEntryKind = TransactionKind.EXPENSE
                                    } else {
                                        navigateTo(PocketPilotDestination.ACCOUNTS)
                                        appScope.launch { snackbarHostState.showSnackbar("Create an account first to record transactions.") }
                                    }
                                },
                                onToggleTheme = { onSetDarkTheme(!darkTheme) },
                            ) {
                                contentSlot()
                            }
                        }

                        isExpanded -> {
                            Row(modifier = Modifier.fillMaxSize()) {
                                SidebarNavigation(
                                    selected = selectedDestination,
                                    expanded = sidebarExpanded,
                                    darkTheme = darkTheme,
                                    ambientMode = ambient,
                                    unreadNotificationsCount = unreadNotificationsCount,
                                    onSelect = navigateTo,
                                    onToggleExpand = { sidebarExpanded = !sidebarExpanded },
                                    onToggleTheme = { onSetDarkTheme(!darkTheme) },
                                    onToggleSnowGlobe = { enabled ->
                                        val nextMode = if (enabled) AmbientMode.SNOW_GLOBE else AmbientMode.OFF
                                        appScope.launch {
                                            repo.saveUserSettings(userSettings.copy(ambientMode = nextMode.name))
                                        }
                                    },
                                )
                                VerticalDivider(color = colors.cardBorder)
                                Scaffold(
                                    containerColor = colors.midnightBackground,
                                    snackbarHost = { SnackbarHost(snackbarHostState) { PocketSnackbar(it) } },
                                    topBar = {
                                        PocketPilotAppBar(
                                            title = selectedDestination.label,
                                            subtitle = "${activeCurrency.code} • Plan. Track. Grow.",
                                            actions = {
                                                Surface(
                                                    onClick = { showCommandSearch = true },
                                                    shape = RoundedCornerShape(PocketPilotThemeTokens.radii.input),
                                                    color = colors.elevatedSurface,
                                                    border = BorderStroke(1.dp, colors.cardBorder),
                                                ) {
                                                    Row(
                                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Outlined.Search,
                                                            contentDescription = "Search transactions, accounts, bills",
                                                            tint = colors.textMuted,
                                                            modifier = Modifier.size(16.dp),
                                                        )
                                                        Text(
                                                            text = "Search transactions, accounts, bills…",
                                                            style = MaterialTheme.typography.bodyMedium,
                                                            color = colors.textMuted,
                                                        )
                                                        Surface(
                                                            shape = RoundedCornerShape(6.dp),
                                                            color = colors.deepSurface,
                                                            border = BorderStroke(1.dp, colors.cardBorder),
                                                        ) {
                                                            Text(
                                                                text = "Ctrl + K",
                                                                style = PocketPilotThemeTokens.numeric.label,
                                                                color = colors.textMuted,
                                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                                            )
                                                        }
                                                    }
                                                }
                                                Spacer(modifier = Modifier.width(6.dp))
                                                SyncStatusIndicator(
                                                    state = syncDisplayState,
                                                    pendingCount = syncOperations.count { it.status == SyncOpStatus.PENDING },
                                                    onClick = { navigateTo(PocketPilotDestination.SECURITY) },
                                                )
                                                NotificationBadge(
                                                    unreadCount = unreadNotificationsCount,
                                                    onClick = { navigateTo(PocketPilotDestination.NOTIFICATIONS) },
                                                )
                                                ProfileInitialsPill(
                                                    profileName = userSettings.profileName,
                                                    onClick = { navigateTo(PocketPilotDestination.SETTINGS) },
                                                )
                                                Spacer(modifier = Modifier.width(4.dp))
                                                PrimaryButton(
                                                    text = "+ Transaction",
                                                    onClick = {
                                                        if (accounts.any { !it.isArchived } && categories.isNotEmpty()) {
                                                            quickEntryKind = TransactionKind.EXPENSE
                                                        } else {
                                                            navigateTo(PocketPilotDestination.TRANSACTIONS)
                                                        }
                                                    },
                                                )
                                            },
                                        )
                                    },
                                ) { innerPadding ->
                                    Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                                        contentSlot()
                                    }
                                }
                            }
                        }

                        isMedium -> {
                            Row(modifier = Modifier.fillMaxSize()) {
                                NavigationRail(containerColor = colors.deepSurface) {
                                    Spacer(modifier = Modifier.height(12.dp))
                                    PocketPilotDestination.entries.filter { it.isPrimaryBottomNav }.forEach { dest ->
                                        NavigationRailItem(
                                            selected = selectedDestination == dest,
                                            onClick = { navigateTo(dest) },
                                            icon = { Icon(dest.icon, contentDescription = dest.compactLabel) },
                                            label = { Text(dest.compactLabel) },
                                            colors = NavigationRailItemDefaults.colors(
                                                selectedIconColor = colors.emeraldAccent,
                                                selectedTextColor = colors.emeraldAccent,
                                                indicatorColor = colors.emeraldContainer,
                                                unselectedIconColor = colors.textMuted,
                                            ),
                                        )
                                    }
                                }
                                Scaffold(
                                    containerColor = colors.midnightBackground,
                                    snackbarHost = { SnackbarHost(snackbarHostState) { PocketSnackbar(it) } },
                                    topBar = {
                                        PocketPilotAppBar(
                                            title = selectedDestination.label,
                                            actions = {
                                                SyncStatusIndicator(state = syncDisplayState)
                                                NotificationBadge(
                                                    unreadCount = unreadNotificationsCount,
                                                    onClick = { navigateTo(PocketPilotDestination.NOTIFICATIONS) },
                                                )
                                                PocketIconButton(
                                                    icon = if (darkTheme) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
                                                    contentDescription = "Toggle theme",
                                                    onClick = { onSetDarkTheme(!darkTheme) },
                                                )
                                            },
                                        )
                                    },
                                    floatingActionButton = {
                                        PocketFab(
                                            text = "Add",
                                            onClick = {
                                                if (accounts.any { !it.isArchived } && categories.isNotEmpty()) {
                                                    quickEntryKind = TransactionKind.EXPENSE
                                                } else {
                                                    navigateTo(PocketPilotDestination.TRANSACTIONS)
                                                }
                                            },
                                        )
                                    },
                                ) { innerPadding ->
                                    Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                                        contentSlot()
                                    }
                                }
                            }
                        }

                        else -> {
                            Scaffold(
                                containerColor = colors.midnightBackground,
                                contentWindowInsets = WindowInsets.safeDrawing,
                                snackbarHost = { SnackbarHost(snackbarHostState) { PocketSnackbar(it) } },
                                topBar = {
                                    TopAppBar(
                                        colors = TopAppBarDefaults.topAppBarColors(
                                            containerColor = colors.deepSurface,
                                            titleContentColor = colors.textPrimary,
                                        ),
                                        navigationIcon = {
                                            if (!selectedDestination.isPrimaryBottomNav && navBackStack.size > 1) {
                                                IconButton(onClick = { navigateBack() }) {
                                                    Icon(
                                                        imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                                                        contentDescription = "Back",
                                                        tint = colors.textPrimary,
                                                    )
                                                }
                                            } else {
                                                Box(modifier = Modifier.padding(start = 12.dp, end = 4.dp)) {
                                                    PocketPilotBrandMark(size = 32.dp)
                                                }
                                            }
                                        },
                                        title = {
                                            Text(
                                                text = selectedDestination.label,
                                                style = MaterialTheme.typography.titleLarge,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        },
                                        actions = {
                                            NotificationBadge(
                                                unreadCount = unreadNotificationsCount,
                                                onClick = { navigateTo(PocketPilotDestination.NOTIFICATIONS) },
                                            )
                                            PocketIconButton(
                                                icon = if (darkTheme) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
                                                contentDescription = "Toggle theme",
                                                onClick = { onSetDarkTheme(!darkTheme) },
                                            )
                                        },
                                    )
                                },
                                bottomBar = {
                                    PocketFloatingNavBar(
                                        destinations = PocketPilotDestination.entries.filter { it.isPrimaryBottomNav },
                                        selected = selectedDestination,
                                        onSelect = navigateTo,
                                    )
                                },
                            ) { innerPadding ->
                                Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                                    contentSlot()
                                }
                            }
                        }
                    }

                    if (showCommandSearch) {
                        PocketCommandSearchDialog(
                            accounts = accounts,
                            transactions = allTransactions,
                            bills = bills,
                            onNavigate = navigateTo,
                            onDismiss = { showCommandSearch = false },
                        )
                    }

                    val activeQuickKind = quickEntryKind
                    if (activeQuickKind != null) {
                        PocketQuickCalculatorSheet(
                            initialKind = activeQuickKind,
                            currency = activeCurrency,
                            accounts = accounts.filter { !it.isArchived },
                            categories = categories,
                            onSave = { accountId, categoryId, kind, amount, title ->
                                quickEntryKind = null
                                appScope.launch {
                                    try {
                                        repo.addTransaction(
                                            accountId = accountId,
                                            categoryId = categoryId,
                                            subcategory = null,
                                            kind = kind,
                                            amount = amount,
                                            title = title,
                                            notes = "",
                                            tags = emptyList(),
                                            occurredAtEpochMs = Clock.System.now().toEpochMilliseconds(),
                                        )
                                        val prefix = if (kind == TransactionKind.INCOME) "+" else "-"
                                        successRevealData = "$prefix${amount.format()}" to "Saved • $title"
                                    } catch (e: Throwable) {
                                        snackbarHostState.showSnackbar(e.message ?: "Failed to save transaction")
                                    }
                                }
                            },
                            onDismiss = { quickEntryKind = null },
                        )
                    }

                    val reveal = successRevealData
                    if (reveal != null) {
                        PocketSuccessRevealOverlay(
                            amountText = reveal.first,
                            subtitle = reveal.second,
                            onDismiss = { successRevealData = null },
                        )
                    }

                    ThemeTransitionOverlay(
                        triggerKey = themeTransitionKey,
                        targetDark = darkTheme,
                    )
                }
            }
        }
    }
}

@Composable
private fun ProfileInitialsPill(
    profileName: String,
    onClick: () -> Unit,
) {
    val colors = PocketPilotThemeTokens.colors
    val initials = profileName
        .trim()
        .split(" ")
        .filter { it.isNotBlank() }
        .take(2)
        .joinToString("") { it.first().uppercase() }
        .ifBlank { "PP" }
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = colors.emeraldContainer,
        modifier = Modifier.size(40.dp),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(initials, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold), color = colors.emeraldAccent)
        }
    }
}

@Composable
private fun SidebarNavigation(
    selected: PocketPilotDestination,
    expanded: Boolean,
    darkTheme: Boolean,
    ambientMode: AmbientMode,
    unreadNotificationsCount: Int,
    onSelect: (PocketPilotDestination) -> Unit,
    onToggleExpand: () -> Unit,
    onToggleTheme: () -> Unit,
    onToggleSnowGlobe: (Boolean) -> Unit,
) {
    val colors = PocketPilotThemeTokens.colors
    val motion = PocketPilotThemeTokens.motion
    val sidebarDestinations = PocketPilotDestination.entries.filter { it != PocketPilotDestination.MORE }
    Surface(
        modifier = Modifier
            .fillMaxHeight()
            .width(if (expanded) 244.dp else 76.dp)
            .animateContentSize(
                animationSpec = if (motion.reducedMotion) tween(0) else spring(stiffness = Spring.StiffnessMediumLow),
            ),
        color = colors.deepSurface,
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(12.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (expanded) {
                        PocketPilotBrandHeader(showTagline = true, markSize = 34.dp)
                    } else {
                        PocketPilotBrandMark(size = 32.dp)
                    }
                    IconButton(onClick = onToggleExpand, modifier = Modifier.size(36.dp)) {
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
                    items(sidebarDestinations, key = { it.name }) { dest ->
                        val isSelected = dest == selected
                        val itemInteraction = remember { MutableInteractionSource() }
                        val bgColor by animateColorAsState(
                            targetValue = if (isSelected) colors.emeraldContainer else colors.deepSurface,
                            animationSpec = tween(durationMillis = motion.stateTransitionMs),
                        )
                        Surface(
                            onClick = { onSelect(dest) },
                            interactionSource = itemInteraction,
                            shape = RoundedCornerShape(PocketPilotThemeTokens.radii.input),
                            color = bgColor,
                            modifier = Modifier
                                .fillMaxWidth()
                                .pocketSpringPress(itemInteraction, pressedScale = 0.97f)
                                .clip(RoundedCornerShape(PocketPilotThemeTokens.radii.input)),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Row(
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
                                if (expanded && dest == PocketPilotDestination.NOTIFICATIONS && unreadNotificationsCount > 0) {
                                    Text(
                                        text = unreadNotificationsCount.toString(),
                                        style = PocketPilotThemeTokens.numeric.label,
                                        color = colors.expenseCoral,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (expanded) {
                    PocketSnowGlobeWidget(
                        ambientMode = ambientMode,
                        onToggleSnowGlobe = onToggleSnowGlobe,
                    )
                }
                Surface(
                    onClick = onToggleTheme,
                    shape = RoundedCornerShape(PocketPilotThemeTokens.radii.input),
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
}

@Composable
private fun DestinationContent(
    destination: PocketPilotDestination,
    isWebExperience: Boolean,
    isWideLayout: Boolean,
    darkTheme: Boolean,
    themeMode: AppThemeMode,
    onThemeModeChange: (AppThemeMode) -> Unit,
    onToggleTheme: (Boolean) -> Unit,
    userSettings: UserProfileSettingsState,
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
    notifications: List<AppNotificationItem>,
    unreadNotificationsCount: Int,
    platformReminderMessage: String,
    onShowMessage: (String) -> Unit,
    securitySettings: com.pocketpilot.data.repository.SecuritySettingsState,
    syncOperations: List<SyncOperationItem>,
    syncConflicts: List<SyncConflictItem>,
    onLockNow: () -> Unit,
    onQuickEntry: (TransactionKind) -> Unit,
    onNavigate: (PocketPilotDestination) -> Unit,
) {
    val scope = rememberCoroutineScope()
    when (destination) {
        PocketPilotDestination.HOME -> if (isWebExperience) {
            WebDashboardScreen(
                state = dashboardState,
                accounts = accounts.filter { !it.isArchived },
                onToggleSensitive = dashboardViewModel::toggleSensitiveVisibility,
                onQuickAddExpense = { onQuickEntry(TransactionKind.EXPENSE) },
                onQuickAddIncome = { onQuickEntry(TransactionKind.INCOME) },
                onOpenAnalytics = { onNavigate(PocketPilotDestination.ANALYTICS) },
                onOpenBills = { onNavigate(PocketPilotDestination.BILLS) },
                onOpenGoals = { onNavigate(PocketPilotDestination.SAVINGS_GOALS) },
                onOpenBudgets = { onNavigate(PocketPilotDestination.BUDGETS) },
                onOpenAi = { onNavigate(PocketPilotDestination.AI_ASSISTANT) },
                onOpenAccounts = { onNavigate(PocketPilotDestination.ACCOUNTS) },
            )
        } else {
            DashboardScreen(
            state = dashboardState,
            accounts = accounts.filter { !it.isArchived },
            isWideLayout = isWideLayout,
            onToggleSensitive = dashboardViewModel::toggleSensitiveVisibility,
            onToggleCustomize = dashboardViewModel::toggleWidgetCustomization,
            onToggleWidget = dashboardViewModel::setWidgetVisible,
            onQuickAddExpense = { onQuickEntry(TransactionKind.EXPENSE) },
            onQuickAddIncome = { onQuickEntry(TransactionKind.INCOME) },
            onQuickTransfer = { onNavigate(PocketPilotDestination.ACCOUNTS) },
            onQuickViewAccounts = { onNavigate(PocketPilotDestination.ACCOUNTS) },
            onQuickImportCsv = { onNavigate(PocketPilotDestination.CSV_IMPORT) },
            onQuickCreateBudget = { onNavigate(PocketPilotDestination.BUDGETS) },
            onQuickOpenWellness = { onNavigate(PocketPilotDestination.WELLNESS) },
            onQuickOpenAi = { onNavigate(PocketPilotDestination.AI_ASSISTANT) },
            onQuickOpenSimulator = { onNavigate(PocketPilotDestination.SIMULATOR) },
            onQuickOpenVoice = { onNavigate(PocketPilotDestination.VOICE_ENTRY) },
            onQuickOpenBills = { onNavigate(PocketPilotDestination.BILLS) },
            onQuickOpenTransactions = { onNavigate(PocketPilotDestination.TRANSACTIONS) },
            onQuickOpenGoals = { onNavigate(PocketPilotDestination.SAVINGS_GOALS) },
            onEnableDemoMode = {
                scope.launch {
                    repository.seedDemoWorkspace()
                    onShowMessage("Demo workspace enabled (DEMO DATA).")
                }
            },
        )
        }

        PocketPilotDestination.MORE -> MoreDestinationsScreen(
            unreadNotificationsCount = unreadNotificationsCount,
            demoModeEnabled = userSettings.demoModeEnabled,
            onNavigate = onNavigate,
        )

        PocketPilotDestination.NOTIFICATIONS -> NotificationCentreScreen(
            notifications = notifications,
            platformCapabilityMessage = platformReminderMessage,
            notificationsEnabled = userSettings.notificationsEnabled,
            onMarkRead = { id -> scope.launch { repository.markNotificationRead(id) } },
            onMarkAllRead = { scope.launch { repository.markAllNotificationsRead() } },
            onOpenDeepLink = { link ->
                val dest = PocketPilotDestination.entries.firstOrNull { it.name == link } ?: PocketPilotDestination.HOME
                onNavigate(dest)
            },
            onTestLocalReminders = {
                scope.launch {
                    val planned = ReminderPlanner.planReminders(bills, subscriptions, Clock.System.now().toEpochMilliseconds())
                    when (val res = ReminderScheduler.scheduleReminders(planned)) {
                        is ReminderScheduleResult.Scheduled -> onShowMessage("Scheduled ${res.count} local reminder(s).")
                        is ReminderScheduleResult.PermissionDenied -> onShowMessage(res.reason)
                        is ReminderScheduleResult.Unsupported -> onShowMessage(res.reason)
                    }
                }
            },
            onOpenSettings = { onNavigate(PocketPilotDestination.SETTINGS) },
        )

        PocketPilotDestination.SETTINGS -> SettingsScreen(
            settings = userSettings,
            darkTheme = darkTheme,
            themeMode = themeMode,
            onThemeModeChange = onThemeModeChange,
            onToggleTheme = onToggleTheme,
            onSaveSettings = { updated -> repository.saveUserSettings(updated) },
            onEnableDemoWorkspace = { repository.seedDemoWorkspace() },
            onResetDemoWorkspace = { repository.resetDemoWorkspace() },
            onExportTransactionsCsv = { repository.exportTransactionsCsv() },
            onDeleteLocalData = { repository.deleteAllUserData() },
            onOpenSecurity = { onNavigate(PocketPilotDestination.SECURITY) },
            onOpenNotifications = { onNavigate(PocketPilotDestination.NOTIFICATIONS) },
            onOpenBankConnections = { onNavigate(PocketPilotDestination.BANK_CONNECTIONS) },
            onOpenAiAssistant = { onNavigate(PocketPilotDestination.AI_ASSISTANT) },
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
            transactions = transactions,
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
    }
}
