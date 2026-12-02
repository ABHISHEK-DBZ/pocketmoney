package com.pocketpilot.domain.security

import app.cash.sqldelight.async.coroutines.awaitAsList
import com.pocketpilot.data.db.PocketPilotDatabase
import kotlinx.datetime.Clock
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

data class EncryptedPayload(
    val saltBase64: String,
    val ivBase64: String,
    val ciphertextBase64: String,
)

expect object BackupCrypto {
    fun isSupported(): Boolean
    fun encrypt(plaintextUtf8: String, passphrase: String, iterations: Int = 310_000): EncryptedPayload
    fun decrypt(payload: EncryptedPayload, passphrase: String, iterations: Int = 310_000): String
}

@Serializable
data class BackupAccountDto(
    val id: String,
    val name: String,
    val accountType: String,
    val currencyCode: String,
    val openingBalanceMinor: Long,
    val currentBalanceMinor: Long,
    val creditLimitMinor: Long?,
    val isArchived: Long,
    val createdAtEpochMs: Long,
    val updatedAtEpochMs: Long,
)

@Serializable
data class BackupTransactionDto(
    val id: String,
    val accountId: String,
    val categoryId: String,
    val subcategory: String?,
    val kind: String,
    val amountMinor: Long,
    val currencyCode: String,
    val title: String,
    val notes: String,
    val tagsCsv: String,
    val occurredAtEpochMs: Long,
    val duplicateFingerprint: String,
    val createdAtEpochMs: Long,
    val updatedAtEpochMs: Long,
)

@Serializable
data class BackupSnapshotPayload(
    val schemaVersion: Long,
    val exportedAtEpochMs: Long,
    val accounts: List<BackupAccountDto>,
    val transactions: List<BackupTransactionDto>,
)

@Serializable
data class EncryptedBackupEnvelope(
    val formatVersion: Int = 2,
    val schemaVersion: Long,
    val kdf: String = "PBKDF2WithHmacSHA256",
    val kdfIterations: Int = 310_000,
    val cipher: String = "AES-256-GCM",
    val saltBase64: String,
    val ivBase64: String,
    val ciphertextBase64: String,
    val payloadSha256Hex: String,
)

data class BackupRestorePreview(
    val schemaVersion: Long,
    val exportedAtEpochMs: Long,
    val accountCount: Int,
    val transactionCount: Int,
    val snapshot: BackupSnapshotPayload,
)

object EncryptedBackupEngine {

    private val json = Json { ignoreUnknownKeys = true; prettyPrint = false }

    suspend fun createEncryptedBackup(
        db: PocketPilotDatabase,
        passphrase: String,
    ): String {
        require(BackupCrypto.isSupported()) {
            "Encrypted backup is not supported on this platform; unencrypted backup fallback is disabled for security."
        }
        require(passphrase.length >= 8) { "Backup passphrase must be at least 8 characters." }

        val accounts = db.pocketPilotQueries.selectAllAccounts().awaitAsList().map {
            BackupAccountDto(
                id = it.id,
                name = it.name,
                accountType = it.account_type,
                currencyCode = it.currency_code,
                openingBalanceMinor = it.opening_balance_minor,
                currentBalanceMinor = it.current_balance_minor,
                creditLimitMinor = it.credit_limit_minor,
                isArchived = it.is_archived,
                createdAtEpochMs = it.created_at_epoch_ms,
                updatedAtEpochMs = it.updated_at_epoch_ms,
            )
        }
        val transactions = db.pocketPilotQueries.selectAllTransactions().awaitAsList().map {
            BackupTransactionDto(
                id = it.id,
                accountId = it.account_id,
                categoryId = it.category_id,
                subcategory = it.subcategory,
                kind = it.kind,
                amountMinor = it.amount_minor,
                currencyCode = it.currency_code,
                title = it.title,
                notes = it.notes,
                tagsCsv = it.tags_csv,
                occurredAtEpochMs = it.occurred_at_epoch_ms,
                duplicateFingerprint = it.duplicate_fingerprint,
                createdAtEpochMs = it.created_at_epoch_ms,
                updatedAtEpochMs = it.updated_at_epoch_ms,
            )
        }

        val snapshot = BackupSnapshotPayload(
            schemaVersion = PocketPilotDatabase.Schema.version,
            exportedAtEpochMs = Clock.System.now().toEpochMilliseconds(),
            accounts = accounts,
            transactions = transactions,
        )
        val plaintext = json.encodeToString(snapshot)
        val sha256 = PinHasher.sha256Hex(plaintext)
        val iterations = 310_000
        val encrypted = BackupCrypto.encrypt(plaintext, passphrase, iterations)

        val envelope = EncryptedBackupEnvelope(
            formatVersion = 2,
            schemaVersion = snapshot.schemaVersion,
            kdfIterations = iterations,
            saltBase64 = encrypted.saltBase64,
            ivBase64 = encrypted.ivBase64,
            ciphertextBase64 = encrypted.ciphertextBase64,
            payloadSha256Hex = sha256,
        )
        return json.encodeToString(envelope)
    }

    fun previewEncryptedBackup(
        envelopeJson: String,
        passphrase: String,
    ): BackupRestorePreview {
        require(BackupCrypto.isSupported()) {
            "Encrypted backup decryption is not supported on this platform."
        }
        require(passphrase.isNotBlank()) { "Passphrase cannot be empty." }

        val envelope = runCatching { json.decodeFromString<EncryptedBackupEnvelope>(envelopeJson) }
            .getOrElse { throw IllegalArgumentException("Corrupted or invalid backup format.") }

        require(envelope.schemaVersion <= PocketPilotDatabase.Schema.version) {
            "Backup schema v${envelope.schemaVersion} is newer than app schema v${PocketPilotDatabase.Schema.version}."
        }

        val iterations = if (envelope.formatVersion <= 1) 100_000 else envelope.kdfIterations.coerceAtLeast(100_000)
        val plaintext = runCatching {
            BackupCrypto.decrypt(
                EncryptedPayload(
                    saltBase64 = envelope.saltBase64,
                    ivBase64 = envelope.ivBase64,
                    ciphertextBase64 = envelope.ciphertextBase64,
                ),
                passphrase,
                iterations,
            )
        }.getOrElse {
            throw IllegalArgumentException("Wrong passphrase or corrupted encrypted backup.")
        }

        val actualSha = PinHasher.sha256Hex(plaintext)
        require(actualSha == envelope.payloadSha256Hex) {
            "Backup integrity verification failed (checksum mismatch)."
        }

        val snapshot = runCatching { json.decodeFromString<BackupSnapshotPayload>(plaintext) }
            .getOrElse { throw IllegalArgumentException("Backup payload could not be parsed.") }

        return BackupRestorePreview(
            schemaVersion = snapshot.schemaVersion,
            exportedAtEpochMs = snapshot.exportedAtEpochMs,
            accountCount = snapshot.accounts.size,
            transactionCount = snapshot.transactions.size,
            snapshot = snapshot,
        )
    }

    suspend fun restoreFromPreview(
        db: PocketPilotDatabase,
        preview: BackupRestorePreview,
    ) {
        val snapshot = preview.snapshot
        db.transaction {
            db.pocketPilotQueries.deleteAllTransactions()
            db.pocketPilotQueries.deleteAllAccounts()

            snapshot.accounts.forEach { acc ->
                db.pocketPilotQueries.insertAccount(
                    id = acc.id,
                    name = acc.name,
                    account_type = acc.accountType,
                    currency_code = acc.currencyCode,
                    opening_balance_minor = acc.openingBalanceMinor,
                    current_balance_minor = acc.currentBalanceMinor,
                    credit_limit_minor = acc.creditLimitMinor,
                    is_archived = acc.isArchived,
                    created_at_epoch_ms = acc.createdAtEpochMs,
                    updated_at_epoch_ms = acc.updatedAtEpochMs,
                )
            }

            snapshot.transactions.forEach { tx ->
                db.pocketPilotQueries.insertTransaction(
                    id = tx.id,
                    account_id = tx.accountId,
                    category_id = tx.categoryId,
                    subcategory = tx.subcategory,
                    kind = tx.kind,
                    amount_minor = tx.amountMinor,
                    currency_code = tx.currencyCode,
                    title = tx.title,
                    notes = tx.notes,
                    tags_csv = tx.tagsCsv,
                    occurred_at_epoch_ms = tx.occurredAtEpochMs,
                    recurring_rule_id = null,
                    receipt_id = null,
                    duplicate_fingerprint = tx.duplicateFingerprint,
                    created_at_epoch_ms = tx.createdAtEpochMs,
                    updated_at_epoch_ms = tx.updatedAtEpochMs,
                )
            }
        }
    }
}
