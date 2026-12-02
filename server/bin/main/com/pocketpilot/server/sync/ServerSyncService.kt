package com.pocketpilot.server.sync

import com.pocketpilot.server.db.ServerDatabase
import com.pocketpilot.server.model.ConsentDto
import com.pocketpilot.server.model.SyncEntityDto
import com.pocketpilot.server.model.SyncPullResponse
import com.pocketpilot.server.model.SyncPushRequest
import com.pocketpilot.server.model.SyncPushResponse
import com.pocketpilot.server.model.SyncTombstoneDto
import java.util.UUID

class ServerSyncService(private val db: ServerDatabase) {

    fun getConsent(userId: String): ConsentDto = db.withConnection { conn ->
        conn.prepareStatement("SELECT cloud_ai_enabled, redact_sensitive_amounts, sync_consent_enabled, policy_version, updated_at_epoch_ms FROM consent_records WHERE user_id = ?").use { ps ->
            ps.setString(1, userId)
            val rs = ps.executeQuery()
            if (rs.next()) {
                ConsentDto(
                    cloudAiEnabled = rs.getBoolean("cloud_ai_enabled"),
                    redactSensitiveAmounts = rs.getBoolean("redact_sensitive_amounts"),
                    syncConsentEnabled = rs.getBoolean("sync_consent_enabled"),
                    policyVersion = rs.getString("policy_version"),
                    updatedAtEpochMs = rs.getLong("updated_at_epoch_ms"),
                )
            } else {
                ConsentDto(cloudAiEnabled = false, redactSensitiveAmounts = true, syncConsentEnabled = false)
            }
        }
    }

    fun updateConsent(userId: String, consent: ConsentDto): ConsentDto {
        val now = System.currentTimeMillis()
        db.withConnection { conn ->
            val updated = conn.prepareStatement(
                "UPDATE consent_records SET cloud_ai_enabled = ?, redact_sensitive_amounts = ?, sync_consent_enabled = ?, policy_version = ?, updated_at_epoch_ms = ? WHERE user_id = ?",
            ).use { ps ->
                ps.setBoolean(1, consent.cloudAiEnabled)
                ps.setBoolean(2, consent.redactSensitiveAmounts)
                ps.setBoolean(3, consent.syncConsentEnabled)
                ps.setString(4, consent.policyVersion)
                ps.setLong(5, now)
                ps.setString(6, userId)
                ps.executeUpdate()
            }
            if (updated == 0) {
                conn.prepareStatement(
                    "INSERT INTO consent_records(user_id, cloud_ai_enabled, redact_sensitive_amounts, sync_consent_enabled, policy_version, updated_at_epoch_ms) VALUES (?, ?, ?, ?, ?, ?)",
                ).use { ps ->
                    ps.setString(1, userId)
                    ps.setBoolean(2, consent.cloudAiEnabled)
                    ps.setBoolean(3, consent.redactSensitiveAmounts)
                    ps.setBoolean(4, consent.syncConsentEnabled)
                    ps.setString(5, consent.policyVersion)
                    ps.setLong(6, now)
                    ps.executeUpdate()
                }
            }
        }
        return consent.copy(updatedAtEpochMs = now)
    }

    fun pushOperation(userId: String, req: SyncPushRequest): SyncPushResponse {
        val consent = getConsent(userId)
        if (!consent.syncConsentEnabled) {
            throw IllegalStateException("Sync consent is not enabled for this user")
        }

        val now = System.currentTimeMillis()
        return db.inTransaction { conn ->
            // 1. Idempotency check
            conn.prepareStatement("SELECT status FROM sync_operations WHERE user_id = ? AND idempotency_key = ?").use { ps ->
                ps.setString(1, userId)
                ps.setString(2, req.idempotencyKey)
                val rs = ps.executeQuery()
                if (rs.next()) {
                    return@inTransaction SyncPushResponse(status = "ALREADY_APPLIED")
                }
            }

            // 2. Tombstone check for UPSERT
            if (req.operationType == "UPSERT") {
                conn.prepareStatement("SELECT 1 FROM sync_tombstones WHERE user_id = ? AND entity_type = ? AND entity_id = ?").use { ps ->
                    ps.setString(1, userId)
                    ps.setString(2, req.entityType)
                    ps.setString(3, req.entityId)
                    if (ps.executeQuery().next()) {
                        return@inTransaction SyncPushResponse(status = "REJECTED_TOMBSTONE")
                    }
                }
            }

            // 3. Version / conflict check
            var existingVersion: Long? = null
            var existingDevice: String? = null
            conn.prepareStatement("SELECT version, updated_by_device_id FROM sync_entities WHERE user_id = ? AND entity_type = ? AND entity_id = ?").use { ps ->
                ps.setString(1, userId)
                ps.setString(2, req.entityType)
                ps.setString(3, req.entityId)
                val rs = ps.executeQuery()
                if (rs.next()) {
                    existingVersion = rs.getLong("version")
                    existingDevice = rs.getString("updated_by_device_id")
                }
            }

            if (req.operationType == "UPSERT" && existingVersion != null && req.entityVersion <= existingVersion!! && existingDevice != req.deviceId) {
                val remoteSummary = "Remote v${existingVersion} by device $existingDevice"
                conn.prepareStatement(
                    "INSERT INTO sync_conflicts(id, user_id, entity_type, entity_id, local_version, remote_version, remote_summary, resolution_status, created_at_epoch_ms) VALUES (?, ?, ?, ?, ?, ?, ?, 'OPEN', ?)",
                ).use { ps ->
                    ps.setString(1, "sconf_${UUID.randomUUID()}")
                    ps.setString(2, userId)
                    ps.setString(3, req.entityType)
                    ps.setString(4, req.entityId)
                    ps.setLong(5, req.entityVersion)
                    ps.setLong(6, existingVersion!!)
                    ps.setString(7, remoteSummary)
                    ps.setLong(8, now)
                    ps.executeUpdate()
                }
                return@inTransaction SyncPushResponse(
                    status = "CONFLICT",
                    remoteVersion = existingVersion,
                    remoteSummary = remoteSummary,
                )
            }

            // 4. Apply operation transactionally
            val nextVersion = (existingVersion ?: 0L) + 1L
            if (req.operationType == "DELETE") {
                conn.prepareStatement("DELETE FROM sync_entities WHERE user_id = ? AND entity_type = ? AND entity_id = ?").use { ps ->
                    ps.setString(1, userId); ps.setString(2, req.entityType); ps.setString(3, req.entityId)
                    ps.executeUpdate()
                }
                conn.prepareStatement("DELETE FROM sync_tombstones WHERE user_id = ? AND entity_type = ? AND entity_id = ?").use { ps ->
                    ps.setString(1, userId); ps.setString(2, req.entityType); ps.setString(3, req.entityId)
                    ps.executeUpdate()
                }
                conn.prepareStatement("INSERT INTO sync_tombstones(user_id, entity_type, entity_id, deleted_at_epoch_ms) VALUES (?, ?, ?, ?)").use { ps ->
                    ps.setString(1, userId); ps.setString(2, req.entityType); ps.setString(3, req.entityId); ps.setLong(4, now)
                    ps.executeUpdate()
                }
            } else {
                if (existingVersion == null) {
                    conn.prepareStatement(
                        "INSERT INTO sync_entities(user_id, entity_type, entity_id, version, payload_json, updated_by_device_id, updated_at_epoch_ms) VALUES (?, ?, ?, ?, ?, ?, ?)",
                    ).use { ps ->
                        ps.setString(1, userId); ps.setString(2, req.entityType); ps.setString(3, req.entityId)
                        ps.setLong(4, nextVersion); ps.setString(5, req.payloadJson); ps.setString(6, req.deviceId); ps.setLong(7, now)
                        ps.executeUpdate()
                    }
                } else {
                    conn.prepareStatement(
                        "UPDATE sync_entities SET version = ?, payload_json = ?, updated_by_device_id = ?, updated_at_epoch_ms = ? WHERE user_id = ? AND entity_type = ? AND entity_id = ?",
                    ).use { ps ->
                        ps.setLong(1, nextVersion); ps.setString(2, req.payloadJson); ps.setString(3, req.deviceId); ps.setLong(4, now)
                        ps.setString(5, userId); ps.setString(6, req.entityType); ps.setString(7, req.entityId)
                        ps.executeUpdate()
                    }
                }
            }

            conn.prepareStatement(
                "INSERT INTO sync_operations(user_id, idempotency_key, device_id, entity_type, entity_id, operation_type, entity_version, status, created_at_epoch_ms) VALUES (?, ?, ?, ?, ?, ?, ?, 'ACCEPTED', ?)",
            ).use { ps ->
                ps.setString(1, userId); ps.setString(2, req.idempotencyKey); ps.setString(3, req.deviceId)
                ps.setString(4, req.entityType); ps.setString(5, req.entityId); ps.setString(6, req.operationType)
                ps.setLong(7, nextVersion); ps.setLong(8, now)
                ps.executeUpdate()
            }

            SyncPushResponse(status = "ACCEPTED", remoteVersion = nextVersion)
        }
    }

    fun pullSince(userId: String, sinceEpochMs: Long): SyncPullResponse {
        val now = System.currentTimeMillis()
        val entities = mutableListOf<SyncEntityDto>()
        val tombstones = mutableListOf<SyncTombstoneDto>()

        db.withConnection { conn ->
            conn.prepareStatement(
                "SELECT entity_type, entity_id, version, payload_json, updated_by_device_id, updated_at_epoch_ms FROM sync_entities WHERE user_id = ? AND updated_at_epoch_ms > ? ORDER BY updated_at_epoch_ms ASC",
            ).use { ps ->
                ps.setString(1, userId); ps.setLong(2, sinceEpochMs)
                val rs = ps.executeQuery()
                while (rs.next()) {
                    entities.add(
                        SyncEntityDto(
                            entityType = rs.getString("entity_type"),
                            entityId = rs.getString("entity_id"),
                            version = rs.getLong("version"),
                            payloadJson = rs.getString("payload_json"),
                            updatedByDeviceId = rs.getString("updated_by_device_id"),
                            updatedAtEpochMs = rs.getLong("updated_at_epoch_ms"),
                        ),
                    )
                }
            }
            conn.prepareStatement(
                "SELECT entity_type, entity_id, deleted_at_epoch_ms FROM sync_tombstones WHERE user_id = ? AND deleted_at_epoch_ms > ?",
            ).use { ps ->
                ps.setString(1, userId); ps.setLong(2, sinceEpochMs)
                val rs = ps.executeQuery()
                while (rs.next()) {
                    tombstones.add(
                        SyncTombstoneDto(
                            entityType = rs.getString("entity_type"),
                            entityId = rs.getString("entity_id"),
                            deletedAtEpochMs = rs.getLong("deleted_at_epoch_ms"),
                        ),
                    )
                }
            }
        }
        return SyncPullResponse(now, entities, tombstones)
    }
}
