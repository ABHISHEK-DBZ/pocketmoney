package com.pocketpilot.domain.sync

import app.cash.sqldelight.async.coroutines.awaitAsList
import app.cash.sqldelight.async.coroutines.awaitAsOneOrNull
import com.pocketpilot.data.db.PocketPilotDatabase
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.datetime.Clock
import kotlin.math.min

enum class SyncEntityType {
    ACCOUNT,
    TRANSACTION,
    TRANSFER,
    BUDGET,
    SAVINGS_GOAL,
    BILL,
    SUBSCRIPTION;

    companion object {
        fun fromString(raw: String): SyncEntityType =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: TRANSACTION
    }
}

enum class SyncOpType {
    UPSERT,
    DELETE;

    companion object {
        fun fromString(raw: String): SyncOpType =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: UPSERT
    }
}

enum class SyncOpStatus(val label: String) {
    PENDING("Pending"),
    IN_PROGRESS("In Progress"),
    SYNCED("Synced"),
    FAILED("Failed"),
    CONFLICT("Conflict"),
    CANCELLED("Cancelled");

    companion object {
        fun fromString(raw: String): SyncOpStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: PENDING
    }
}

enum class ConflictResolution(val label: String) {
    OPEN("Open"),
    KEEP_LOCAL("Keep Local"),
    ACCEPT_REMOTE("Accept Remote");

    companion object {
        fun fromString(raw: String): ConflictResolution =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: OPEN
    }
}

data class SyncOperationItem(
    val id: String,
    val entityType: SyncEntityType,
    val entityId: String,
    val operationType: SyncOpType,
    val entityVersion: Long,
    val payloadJson: String,
    val idempotencyKey: String,
    val status: SyncOpStatus,
    val retryCount: Int,
    val nextRetryAtEpochMs: Long,
    val lastErrorCategory: String,
    val createdAtEpochMs: Long,
    val updatedAtEpochMs: Long,
)

data class SyncConflictItem(
    val id: String,
    val operationId: String,
    val entityType: SyncEntityType,
    val entityId: String,
    val localVersion: Long,
    val remoteVersion: Long,
    val localSummary: String,
    val remoteSummary: String,
    val resolution: ConflictResolution,
    val resolvedAtEpochMs: Long?,
    val createdAtEpochMs: Long,
)

sealed interface SyncTransportResponse {
    data object Accepted : SyncTransportResponse
    data object AlreadyApplied : SyncTransportResponse
    data class Conflict(val remoteVersion: Long, val remoteSummary: String) : SyncTransportResponse
    data class TransientFailure(val errorCategory: String) : SyncTransportResponse
    data class PermanentFailure(val errorCategory: String) : SyncTransportResponse
}

interface SyncTransport {
    val isRemoteConfigured: Boolean
    suspend fun push(operation: SyncOperationItem): SyncTransportResponse
}

class OfflineStubSyncTransport : SyncTransport {
    override val isRemoteConfigured: Boolean = false
    override suspend fun push(operation: SyncOperationItem): SyncTransportResponse =
        SyncTransportResponse.TransientFailure("CLOUD_BACKEND_NOT_CONFIGURED")
}

data class SyncBatchResult(
    val syncedCount: Int,
    val conflictCount: Int,
    val failedCount: Int,
    val skippedReason: String? = null,
)

class SyncCoordinator(
    private val db: PocketPilotDatabase,
    private val transport: SyncTransport = OfflineStubSyncTransport(),
    private val isNetworkAvailable: () -> Boolean = { true },
    private val maxRetries: Int = 5,
) {
    private val syncMutex = Mutex()
    private var idCounter = 0L

    private fun nextId(prefix: String): String {
        idCounter += 1L
        return "$prefix-${Clock.System.now().toEpochMilliseconds()}-$idCounter"
    }

    suspend fun enqueue(
        entityType: SyncEntityType,
        entityId: String,
        operationType: SyncOpType,
        entityVersion: Long = 1L,
        payloadJson: String,
        idempotencyKey: String = "${entityType.name}:$entityId:${operationType.name}:$entityVersion",
        nowEpochMs: Long = Clock.System.now().toEpochMilliseconds(),
    ) {
        // Prevent recreating an entity that already has a deletion tombstone
        if (operationType == SyncOpType.UPSERT) {
            val tombstone = db.pocketPilotQueries.selectSyncTombstone(entityType.name, entityId).awaitAsOneOrNull()
            if (tombstone != null) return
        } else if (operationType == SyncOpType.DELETE) {
            db.pocketPilotQueries.insertSyncTombstone(entityType.name, entityId, nowEpochMs)
        }

        db.pocketPilotQueries.insertSyncOperation(
            id = nextId("sync"),
            entity_type = entityType.name,
            entity_id = entityId,
            operation_type = operationType.name,
            entity_version = entityVersion,
            payload_json = payloadJson,
            idempotency_key = idempotencyKey,
            status = SyncOpStatus.PENDING.name,
            retry_count = 0L,
            next_retry_at_epoch_ms = 0L,
            last_error_category = "",
            created_at_epoch_ms = nowEpochMs,
            updated_at_epoch_ms = nowEpochMs,
        )
    }

    suspend fun processPending(
        syncConsentEnabled: Boolean,
        nowEpochMs: Long = Clock.System.now().toEpochMilliseconds(),
    ): SyncBatchResult = syncMutex.withLock {
        if (!syncConsentEnabled) {
            return@withLock SyncBatchResult(0, 0, 0, "Sync disabled by user consent.")
        }
        if (!isNetworkAvailable()) {
            return@withLock SyncBatchResult(0, 0, 0, "Offline — changes remain safely queued locally.")
        }

        val pending = db.pocketPilotQueries.selectPendingSyncOperations(nowEpochMs).awaitAsList()
        var synced = 0
        var conflicts = 0
        var failed = 0

        for (row in pending) {
            val op = SyncOperationItem(
                id = row.id,
                entityType = SyncEntityType.fromString(row.entity_type),
                entityId = row.entity_id,
                operationType = SyncOpType.fromString(row.operation_type),
                entityVersion = row.entity_version,
                payloadJson = row.payload_json,
                idempotencyKey = row.idempotency_key,
                status = SyncOpStatus.fromString(row.status),
                retryCount = row.retry_count.toInt(),
                nextRetryAtEpochMs = row.next_retry_at_epoch_ms,
                lastErrorCategory = row.last_error_category,
                createdAtEpochMs = row.created_at_epoch_ms,
                updatedAtEpochMs = row.updated_at_epoch_ms,
            )

            // Guard against recreating deleted entities
            if (op.operationType == SyncOpType.UPSERT) {
                val tombstone = db.pocketPilotQueries.selectSyncTombstone(op.entityType.name, op.entityId).awaitAsOneOrNull()
                if (tombstone != null) {
                    db.pocketPilotQueries.updateSyncOperationState(
                        status = SyncOpStatus.CANCELLED.name,
                        retry_count = op.retryCount.toLong(),
                        next_retry_at_epoch_ms = 0L,
                        last_error_category = "TOMBSTONE_PRESENT",
                        updated_at_epoch_ms = nowEpochMs,
                        id = op.id,
                    )
                    continue
                }
            }

            db.pocketPilotQueries.updateSyncOperationState(
                status = SyncOpStatus.IN_PROGRESS.name,
                retry_count = op.retryCount.toLong(),
                next_retry_at_epoch_ms = 0L,
                last_error_category = "",
                updated_at_epoch_ms = nowEpochMs,
                id = op.id,
            )

            val response = runCatching { transport.push(op) }
                .getOrElse { SyncTransportResponse.TransientFailure("TRANSPORT_EXCEPTION") }

            when (response) {
                SyncTransportResponse.Accepted, SyncTransportResponse.AlreadyApplied -> {
                    db.pocketPilotQueries.updateSyncOperationState(
                        status = SyncOpStatus.SYNCED.name,
                        retry_count = op.retryCount.toLong(),
                        next_retry_at_epoch_ms = 0L,
                        last_error_category = "",
                        updated_at_epoch_ms = nowEpochMs,
                        id = op.id,
                    )
                    synced++
                }

                is SyncTransportResponse.Conflict -> {
                    db.pocketPilotQueries.updateSyncOperationState(
                        status = SyncOpStatus.CONFLICT.name,
                        retry_count = op.retryCount.toLong(),
                        next_retry_at_epoch_ms = 0L,
                        last_error_category = "VERSION_CONFLICT",
                        updated_at_epoch_ms = nowEpochMs,
                        id = op.id,
                    )
                    db.pocketPilotQueries.insertSyncConflict(
                        id = nextId("conf"),
                        operation_id = op.id,
                        entity_type = op.entityType.name,
                        entity_id = op.entityId,
                        local_version = op.entityVersion,
                        remote_version = response.remoteVersion,
                        local_summary = "${op.entityType.name} ${op.entityId} (v${op.entityVersion})",
                        remote_summary = response.remoteSummary,
                        resolution_status = ConflictResolution.OPEN.name,
                        resolved_at_epoch_ms = null,
                        created_at_epoch_ms = nowEpochMs,
                    )
                    conflicts++
                }

                is SyncTransportResponse.TransientFailure -> {
                    val nextRetryCount = op.retryCount + 1
                    val exhausted = nextRetryCount >= maxRetries
                    val nextDelayMs = if (exhausted) 0L else computeBackoffWithJitterMs(nextRetryCount, op.id)
                    db.pocketPilotQueries.updateSyncOperationState(
                        status = SyncOpStatus.FAILED.name,
                        retry_count = nextRetryCount.toLong(),
                        next_retry_at_epoch_ms = if (exhausted) Long.MAX_VALUE else nowEpochMs + nextDelayMs,
                        last_error_category = response.errorCategory,
                        updated_at_epoch_ms = nowEpochMs,
                        id = op.id,
                    )
                    failed++
                }

                is SyncTransportResponse.PermanentFailure -> {
                    db.pocketPilotQueries.updateSyncOperationState(
                        status = SyncOpStatus.FAILED.name,
                        retry_count = maxRetries.toLong(),
                        next_retry_at_epoch_ms = Long.MAX_VALUE,
                        last_error_category = response.errorCategory,
                        updated_at_epoch_ms = nowEpochMs,
                        id = op.id,
                    )
                    failed++
                }
            }
        }

        SyncBatchResult(synced, conflicts, failed)
    }

    suspend fun resolveConflict(
        conflictId: String,
        resolution: ConflictResolution,
        nowEpochMs: Long = Clock.System.now().toEpochMilliseconds(),
    ) {
        require(resolution != ConflictResolution.OPEN) { "Resolution must be KEEP_LOCAL or ACCEPT_REMOTE" }
        val conflict = db.pocketPilotQueries.selectAllSyncConflicts().awaitAsList()
            .firstOrNull { it.id == conflictId } ?: return

        db.pocketPilotQueries.resolveSyncConflict(
            resolution_status = resolution.name,
            resolved_at_epoch_ms = nowEpochMs,
            id = conflictId,
        )

        val opStatus = if (resolution == ConflictResolution.KEEP_LOCAL) {
            SyncOpStatus.PENDING.name
        } else {
            SyncOpStatus.CANCELLED.name
        }
        db.pocketPilotQueries.updateSyncOperationState(
            status = opStatus,
            retry_count = 0L,
            next_retry_at_epoch_ms = 0L,
            last_error_category = "",
            updated_at_epoch_ms = nowEpochMs,
            id = conflict.operation_id,
        )
    }

    fun computeBackoffWithJitterMs(attempt: Int, seedKey: String): Long {
        val exp = min(attempt, 6)
        val baseMs = 2_000L shl exp // 4s, 8s, 16s, ...
        val jitter = (seedKey.hashCode().toLong() and 0x7FFL) // deterministic 0..2047 ms jitter
        return baseMs + jitter
    }
}
