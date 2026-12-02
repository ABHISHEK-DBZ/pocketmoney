package com.pocketpilot.feature.dashboard

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.pocketpilot.core.money.CurrencyCode
import com.pocketpilot.core.money.Money
import com.pocketpilot.data.db.DatabaseFactory
import com.pocketpilot.data.repository.SqlDelightFinanceRepository
import com.pocketpilot.domain.model.AccountType
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import java.util.Properties
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class DashboardViewModelTest {

    @Test
    fun freshInstallStartsEmptyAndDemoModeIsIsolatedFromRealAccountsAndSync() = runTest {
        val props = Properties().apply { put("foreign_keys", "true") }
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, props)
        val db = DatabaseFactory.createDatabase(driver)
        val repo = SqlDelightFinanceRepository(db)

        // Fresh install: categories only, zero synthetic accounts or transactions
        repo.seedDefaultCategoriesIfEmpty()
        assertTrue(repo.observeCategories().first().isNotEmpty())
        assertTrue(repo.observeAccounts().first().isEmpty())
        assertTrue(repo.observeTransactions().first().isEmpty())

        // Empty ViewModel defaults have zero fake balances and null MoM comparison
        val vm = DashboardViewModel()
        val initial = vm.uiState.value
        assertFalse(initial.hasAnyAccounts)
        assertFalse(initial.hasAnyTransactions)
        assertEquals(Money.zero(CurrencyCode.INR), initial.netWorth)
        assertNull(initial.netWorthDeltaPercent)

        // Create a real user account
        val realAcc = repo.createAccount("My Real Savings", AccountType.SAVINGS, Money.ofMajor(10_000, CurrencyCode.INR))

        // Enable demo workspace -> creates [Demo] accounts and blocks cloud sync
        repo.seedDemoWorkspace()
        assertTrue(repo.observeUserSettings().first().demoModeEnabled)
        val syncResult = repo.runSyncNow()
        assertTrue(syncResult.skippedReason?.contains("Demo mode active") == true)

        // Reset demo workspace -> removes demo accounts, keeps real account intact
        repo.resetDemoWorkspace()
        assertFalse(repo.observeUserSettings().first().demoModeEnabled)
        val remainingAccounts = repo.observeAccounts().first()
        assertEquals(1, remainingAccounts.size)
        assertEquals(realAcc.id, remainingAccounts.first().id)
    }
}
