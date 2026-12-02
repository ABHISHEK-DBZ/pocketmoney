package com.pocketpilot.domain.security

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.pocketpilot.core.money.CurrencyCode
import com.pocketpilot.core.money.Money
import com.pocketpilot.data.db.DatabaseFactory
import com.pocketpilot.data.repository.SqlDelightFinanceRepository
import com.pocketpilot.domain.model.AccountType
import com.pocketpilot.domain.model.TransactionKind
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import java.util.Properties
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class SecurityAndBackupTest {

    private suspend fun createRepo(): SqlDelightFinanceRepository {
        val props = Properties().apply { put("foreign_keys", "true") }
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, props)
        val db = DatabaseFactory.createDatabase(driver)
        val repo = SqlDelightFinanceRepository(db)
        repo.seedStarterDataIfEmpty()
        return repo
    }

    @Test
    fun pinHasherUsesSaltedHashAndVerifiesCorrectly() {
        val salt = PinHasher.generateSaltHex()
        val hash = PinHasher.hashPin("4829", salt)
        assertNotEquals("4829", hash)
        assertTrue(PinHasher.verifyPin("4829", salt, hash))
        assertFalse(PinHasher.verifyPin("0000", salt, hash))
    }

    @Test
    fun encryptedBackupRoundTripDetectsWrongPassphraseAndCorruptedEnvelope() = runTest {
        val repo = createRepo()
        val acc = repo.createAccount("Vault", AccountType.SAVINGS, Money.ofMajor(75_000, CurrencyCode.INR))
        repo.addTransaction(acc.id, "cat-food", kind = TransactionKind.EXPENSE, amount = Money.ofMajor(300, CurrencyCode.INR), title = "Dinner")

        val envelope = repo.createEncryptedBackup("StrongPassphrase!2026")
        assertFalse(envelope.contains("Dinner")) // plaintext must not leak in encrypted envelope

        assertFailsWith<IllegalArgumentException> {
            repo.previewEncryptedBackup(envelope, "WrongPassphrase")
        }
        assertFailsWith<IllegalArgumentException> {
            repo.previewEncryptedBackup(envelope.replace("AES-256-GCM", "TAMPERED").take(40), "StrongPassphrase!2026")
        }

        val preview = repo.previewEncryptedBackup(envelope, "StrongPassphrase!2026")
        assertTrue(preview.accountCount >= 1)
        assertTrue(preview.transactionCount >= 1)

        // Wipe and restore
        repo.deleteAllUserData()
        assertEquals(0, repo.observeAccounts().first().size)
        repo.restoreEncryptedBackup(preview)
        assertEquals(preview.accountCount, repo.observeAccounts().first().size)
    }

    @Test
    fun accountDeletionClearsFinancialDataAiHistoryConsentAndSyncQueue() = runTest {
        val repo = createRepo()
        repo.setAppLockPin("1234", 5)
        repo.updateExtendedConsent(cloudAiEnabled = true, redactSensitiveAmounts = true, syncConsentEnabled = true)
        assertTrue(repo.observeSyncOperations().first().isNotEmpty())

        repo.deleteAllUserData()

        assertEquals(0, repo.observeAccounts().first().size)
        assertEquals(0, repo.observeTransactions().first().size)
        assertEquals(0, repo.observeSyncOperations().first().size)
        assertFalse(repo.observeSecuritySettings().first().appLockEnabled)
        assertFalse(repo.observeAIConsent().first().cloudAiEnabled)
        assertFalse(repo.observeAIConsent().first().syncConsentEnabled)
    }

    @Test
    fun pinLockoutTrackerEnforcesProgressiveDelays() {
        val tracker = PinLockoutTracker()
        assertFalse(tracker.isLockedOut(1_000L))

        tracker.recordFailure(1_000L)
        tracker.recordFailure(2_000L)
        assertFalse(tracker.isLockedOut(2_000L))

        // 3rd failure triggers 15s lockout
        tracker.recordFailure(3_000L)
        assertTrue(tracker.isLockedOut(3_500L))
        assertEquals(15L, tracker.remainingLockoutSeconds(3_000L))
        assertFalse(tracker.isLockedOut(20_000L))

        tracker.reset()
        assertEquals(0, tracker.failedAttempts)
    }
}
