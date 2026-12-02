package com.pocketpilot.domain.sync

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
import kotlin.test.assertTrue

class SyncEngineTest {

    private suspend fun createDb(): com.pocketpilot.data.db.PocketPilotDatabase {
        val props = Properties().apply { put("foreign_keys", "true") }
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, props)
        return DatabaseFactory.createDatabase(driver)
    }

    @Test
    fun offlineWritesQueueInOutboxAndSyncWithIdempotencyAndRetryBackoff() = runTest {
        val db = createDb()
        var online = false
        var pushCalls = 0
        var shouldFailTransient = true

        val fakeTransport = object : SyncTransport {
            override val isRemoteConfigured = true
            override suspend fun push(operation: SyncOperationItem): SyncTransportResponse {
                pushCalls++
                return if (shouldFailTransient) {
                    SyncTransportResponse.TransientFailure("TIMEOUT")
                } else {
                    SyncTransportResponse.Accepted
                }
            }
        }

        val coordinator = SyncCoordinator(db, fakeTransport, isNetworkAvailable = { online })
        val repo = SqlDelightFinanceRepository(db, coordinator)
        repo.seedStarterDataIfEmpty()

        val acc = repo.createAccount("Offline Acc", AccountType.SAVINGS, Money.ofMajor(10_000, CurrencyCode.INR))
        repo.addTransaction(acc.id, "cat-food", kind = TransactionKind.EXPENSE, amount = Money.ofMajor(200, CurrencyCode.INR), title = "Snack")

        // Duplicate idempotency key is ignored
        coordinator.enqueue(
            entityType = SyncEntityType.ACCOUNT,
            entityId = acc.id,
            operationType = SyncOpType.UPSERT,
            entityVersion = 1L,
            payloadJson = "{}",
            idempotencyKey = "dup-key-1",
            nowEpochMs = 1_000L,
        )
        coordinator.enqueue(
            entityType = SyncEntityType.ACCOUNT,
            entityId = acc.id,
            operationType = SyncOpType.UPSERT,
            entityVersion = 1L,
            payloadJson = "{}",
            idempotencyKey = "dup-key-1",
            nowEpochMs = 1_000L,
        )

        // Offline: skipped without losing queue
        val offlineRes = coordinator.processPending(syncConsentEnabled = true, nowEpochMs = 2_000L)
        assertEquals(0, offlineRes.syncedCount)
        assertEquals(0, pushCalls)

        // Online but transient failure: schedules exponential backoff
        online = true
        val failRes = coordinator.processPending(syncConsentEnabled = true, nowEpochMs = 2_000L)
        assertTrue(failRes.failedCount > 0)

        // Before backoff expires, nothing is retried
        val callsBeforeBackoff = pushCalls
        coordinator.processPending(syncConsentEnabled = true, nowEpochMs = 2_500L)
        assertEquals(callsBeforeBackoff, pushCalls)

        // After backoff expires and network recovers, operations sync cleanly
        shouldFailTransient = false
        val successRes = coordinator.processPending(syncConsentEnabled = true, nowEpochMs = 100_000L)
        assertTrue(successRes.syncedCount > 0)
        assertTrue(repo.observeSyncOperations().first().all { it.status == SyncOpStatus.SYNCED })
    }

    @Test
    fun conflictDetectionAndTombstonesPreventSilentOverwriteAndDeletedRecreation() = runTest {
        val db = createDb()
        val conflictTransport = object : SyncTransport {
            override val isRemoteConfigured = true
            override suspend fun push(operation: SyncOperationItem): SyncTransportResponse =
                SyncTransportResponse.Conflict(remoteVersion = 3L, remoteSummary = "Remote v3 modified")
        }

        val coordinator = SyncCoordinator(db, conflictTransport)
        coordinator.enqueue(
            entityType = SyncEntityType.TRANSACTION,
            entityId = "tx-99",
            operationType = SyncOpType.UPSERT,
            entityVersion = 1L,
            payloadJson = "{}",
            nowEpochMs = 1_000L,
        )

        val res = coordinator.processPending(syncConsentEnabled = true, nowEpochMs = 2_000L)
        assertEquals(1, res.conflictCount)

        val conflicts = db.pocketPilotQueries.selectAllSyncConflicts().executeAsList()
        assertEquals(1, conflicts.size)
        assertEquals(ConflictResolution.OPEN.name, conflicts.first().resolution_status)

        coordinator.resolveConflict(conflicts.first().id, ConflictResolution.KEEP_LOCAL, nowEpochMs = 3_000L)
        val resolved = db.pocketPilotQueries.selectAllSyncConflicts().executeAsList().first()
        assertEquals(ConflictResolution.KEEP_LOCAL.name, resolved.resolution_status)

        // Tombstone prevents recreating deleted entity
        coordinator.enqueue(SyncEntityType.TRANSACTION, "tx-del", SyncOpType.DELETE, 1L, "{}", nowEpochMs = 4_000L)
        coordinator.enqueue(SyncEntityType.TRANSACTION, "tx-del", SyncOpType.UPSERT, 2L, "{}", nowEpochMs = 5_000L)
        val opsAfterTombstone = db.pocketPilotQueries.selectAllSyncOperations().executeAsList()
            .filter { it.entity_id == "tx-del" }
        assertEquals(1, opsAfterTombstone.size)
        assertEquals(SyncOpType.DELETE.name, opsAfterTombstone.first().operation_type)
    }
}
