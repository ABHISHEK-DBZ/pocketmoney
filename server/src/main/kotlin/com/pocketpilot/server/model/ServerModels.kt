package com.pocketpilot.server.model

import kotlinx.serialization.Serializable

@Serializable
data class RegisterRequest(
    val email: String,
    val password: String,
    val deviceName: String,
    val platform: String,
)

@Serializable
data class LoginRequest(
    val email: String,
    val password: String,
    val deviceName: String,
    val platform: String,
)

@Serializable
data class RefreshRequest(
    val refreshToken: String,
    val deviceId: String,
)

@Serializable
data class ChangePasswordRequest(
    val currentPassword: String,
    val newPassword: String,
)

@Serializable
data class DeleteAccountRequest(
    val password: String,
    val confirmation: String,
)

@Serializable
data class AuthResponse(
    val userId: String,
    val deviceId: String,
    val accessToken: String,
    val refreshToken: String,
    val expiresInSeconds: Long,
)

@Serializable
data class DeviceDto(
    val id: String,
    val deviceName: String,
    val platform: String,
    val isRevoked: Boolean,
    val lastSeenEpochMs: Long,
)

@Serializable
data class ConsentDto(
    val cloudAiEnabled: Boolean,
    val redactSensitiveAmounts: Boolean,
    val syncConsentEnabled: Boolean,
    val policyVersion: String = "1.0",
    val updatedAtEpochMs: Long = 0L,
)

@Serializable
data class SyncPushRequest(
    val deviceId: String,
    val idempotencyKey: String,
    val entityType: String,
    val entityId: String,
    val operationType: String,
    val entityVersion: Long,
    val payloadJson: String,
)

@Serializable
data class SyncPushResponse(
    val status: String, // ACCEPTED, ALREADY_APPLIED, CONFLICT, REJECTED_TOMBSTONE
    val remoteVersion: Long? = null,
    val remoteSummary: String? = null,
)

@Serializable
data class SyncEntityDto(
    val entityType: String,
    val entityId: String,
    val version: Long,
    val payloadJson: String,
    val updatedByDeviceId: String,
    val updatedAtEpochMs: Long,
)

@Serializable
data class SyncTombstoneDto(
    val entityType: String,
    val entityId: String,
    val deletedAtEpochMs: Long,
)

@Serializable
data class SyncPullResponse(
    val serverTimeEpochMs: Long,
    val entities: List<SyncEntityDto>,
    val tombstones: List<SyncTombstoneDto>,
)

@Serializable
data class AiExplainRequest(
    val sanitizedQuestion: String,
    val savingsRatePercent: Int,
    val topCategories: List<String>,
    val localBaselineAnswer: String,
)

@Serializable
data class AiExplainResponse(
    val explanation: String,
    val providerMode: String,
)

@Serializable
data class BackupMetadataRequest(
    val schemaVersion: Long,
    val payloadSha256Hex: String,
)

@Serializable
data class UpdateMetadataDto(
    val latestVersion: String,
    val minimumSupportedVersion: String,
    val versionCode: Int,
    val releaseNotes: String,
    val releaseDate: String,
    val severity: String, // OPTIONAL, RECOMMENDED, REQUIRED
    val storeUrl: String,
)
