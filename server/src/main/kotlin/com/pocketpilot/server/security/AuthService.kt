package com.pocketpilot.server.security

import com.auth0.jwt.JWT
import com.auth0.jwt.algorithms.Algorithm
import com.pocketpilot.server.config.ServerConfig
import com.pocketpilot.server.db.ServerDatabase
import com.pocketpilot.server.model.AuthResponse
import com.pocketpilot.server.model.DeviceDto
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Date
import java.util.UUID
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

class AuthException(message: String) : IllegalArgumentException(message)

class AuthService(
    private val db: ServerDatabase,
    private val config: ServerConfig,
) {
    private val accessTokenTtlMs = 15 * 60 * 1000L // 15 minutes
    private val refreshTokenTtlMs = 30L * 24 * 60 * 60 * 1000L // 30 days
    private val random = SecureRandom()

    companion object {
        const val CURRENT_PBKDF2_ITERATIONS = 600_000
        private const val LEGACY_PBKDF2_ITERATIONS = 120_000
        private const val HASH_PREFIX = "\$pbkdf2-sha256\$"
    }

    fun register(email: String, password: String, deviceName: String, platform: String): AuthResponse {
        val cleanEmail = email.trim().lowercase()
        require(cleanEmail.contains("@") && cleanEmail.length in 5..254) { "Invalid email address" }
        require(password.length in 8..128) { "Password must be 8 to 128 characters" }
        require(deviceName.isNotBlank()) { "Device name is required" }

        val salt = randomHex(16)
        val hash = encodePasswordHash(password, salt, CURRENT_PBKDF2_ITERATIONS)
        val userId = "usr_${UUID.randomUUID()}"
        val deviceId = "dev_${UUID.randomUUID()}"
        val now = System.currentTimeMillis()

        db.inTransaction { conn ->
            conn.prepareStatement("SELECT 1 FROM users WHERE email = ?").use { ps ->
                ps.setString(1, cleanEmail)
                // Generic auth error to avoid user-enumeration
                if (ps.executeQuery().next()) throw AuthException("Unable to complete registration")
            }
            conn.prepareStatement("INSERT INTO users(id, email, password_salt, password_hash, created_at_epoch_ms) VALUES (?, ?, ?, ?, ?)").use { ps ->
                ps.setString(1, userId); ps.setString(2, cleanEmail); ps.setString(3, salt); ps.setString(4, hash); ps.setLong(5, now)
                ps.executeUpdate()
            }
            conn.prepareStatement("INSERT INTO consent_records(user_id, cloud_ai_enabled, redact_sensitive_amounts, sync_consent_enabled, policy_version, updated_at_epoch_ms) VALUES (?, FALSE, TRUE, FALSE, '1.0', ?)").use { ps ->
                ps.setString(1, userId); ps.setLong(2, now)
                ps.executeUpdate()
            }
            conn.prepareStatement("INSERT INTO devices(id, user_id, device_name, platform, is_revoked, last_seen_epoch_ms, created_at_epoch_ms) VALUES (?, ?, ?, ?, FALSE, ?, ?)").use { ps ->
                ps.setString(1, deviceId); ps.setString(2, userId); ps.setString(3, deviceName.take(120)); ps.setString(4, platform.take(30)); ps.setLong(5, now); ps.setLong(6, now)
                ps.executeUpdate()
            }
        }
        return issueTokenPair(userId, deviceId, now)
    }

    fun login(email: String, password: String, deviceName: String, platform: String): AuthResponse {
        val cleanEmail = email.trim().lowercase()
        val now = System.currentTimeMillis()
        var userId = ""
        var salt = ""
        var expectedHash = ""

        db.withConnection { conn ->
            conn.prepareStatement("SELECT id, password_salt, password_hash FROM users WHERE email = ?").use { ps ->
                ps.setString(1, cleanEmail)
                val rs = ps.executeQuery()
                if (!rs.next()) throw AuthException("Invalid credentials")
                userId = rs.getString("id")
                salt = rs.getString("password_salt")
                expectedHash = rs.getString("password_hash")
            }
        }

        val (valid, needsUpgrade) = verifyPasswordRecord(password, salt, expectedHash)
        if (!valid) {
            throw AuthException("Invalid credentials")
        }

        // Gradual migration from legacy 120k PBKDF2 to 600k versioned PBKDF2 on successful login
        if (needsUpgrade) {
            val newSalt = randomHex(16)
            val newHash = encodePasswordHash(password, newSalt, CURRENT_PBKDF2_ITERATIONS)
            db.withConnection { conn ->
                conn.prepareStatement("UPDATE users SET password_salt = ?, password_hash = ? WHERE id = ?").use { ps ->
                    ps.setString(1, newSalt); ps.setString(2, newHash); ps.setString(3, userId)
                    ps.executeUpdate()
                }
            }
        }

        val deviceId = "dev_${UUID.randomUUID()}"
        db.withConnection { conn ->
            conn.prepareStatement("INSERT INTO devices(id, user_id, device_name, platform, is_revoked, last_seen_epoch_ms, created_at_epoch_ms) VALUES (?, ?, ?, ?, FALSE, ?, ?)").use { ps ->
                ps.setString(1, deviceId); ps.setString(2, userId); ps.setString(3, deviceName.take(120)); ps.setString(4, platform.take(30)); ps.setLong(5, now); ps.setLong(6, now)
                ps.executeUpdate()
            }
        }
        return issueTokenPair(userId, deviceId, now)
    }

    fun changePassword(userId: String, currentPassword: String, newPassword: String) {
        require(newPassword.length in 8..128) { "New password must be 8 to 128 characters" }
        var salt = ""
        var expectedHash = ""
        db.withConnection { conn ->
            conn.prepareStatement("SELECT password_salt, password_hash FROM users WHERE id = ?").use { ps ->
                ps.setString(1, userId)
                val rs = ps.executeQuery()
                if (!rs.next()) throw AuthException("Invalid credentials")
                salt = rs.getString("password_salt")
                expectedHash = rs.getString("password_hash")
            }
        }
        val (valid, _) = verifyPasswordRecord(currentPassword, salt, expectedHash)
        if (!valid) throw AuthException("Invalid credentials")

        val newSalt = randomHex(16)
        val newHash = encodePasswordHash(newPassword, newSalt, CURRENT_PBKDF2_ITERATIONS)
        db.withConnection { conn ->
            conn.prepareStatement("UPDATE users SET password_salt = ?, password_hash = ? WHERE id = ?").use { ps ->
                ps.setString(1, newSalt); ps.setString(2, newHash); ps.setString(3, userId)
                ps.executeUpdate()
            }
        }
    }

    fun logout(userId: String, deviceId: String) {
        revokeDevice(userId, deviceId)
    }

    fun deleteAccount(userId: String, password: String): Boolean {
        var salt = ""
        var expectedHash = ""
        db.withConnection { conn ->
            conn.prepareStatement("SELECT password_salt, password_hash FROM users WHERE id = ?").use { ps ->
                ps.setString(1, userId)
                val rs = ps.executeQuery()
                if (!rs.next()) throw AuthException("Invalid credentials")
                salt = rs.getString("password_salt")
                expectedHash = rs.getString("password_hash")
            }
        }
        val (valid, _) = verifyPasswordRecord(password, salt, expectedHash)
        if (!valid) throw AuthException("Invalid credentials")

        return db.inTransaction { conn ->
            listOf(
                "DELETE FROM ai_audit_metadata WHERE user_id = ?",
                "DELETE FROM backup_metadata WHERE user_id = ?",
                "DELETE FROM sync_tombstones WHERE user_id = ?",
                "DELETE FROM sync_entities WHERE user_id = ?",
                "DELETE FROM consent_records WHERE user_id = ?",
                "DELETE FROM refresh_tokens WHERE user_id = ?",
                "DELETE FROM devices WHERE user_id = ?",
            ).forEach { sql ->
                conn.prepareStatement(sql).use { ps ->
                    ps.setString(1, userId)
                    ps.executeUpdate()
                }
            }
            conn.prepareStatement("DELETE FROM users WHERE id = ?").use { ps ->
                ps.setString(1, userId)
                ps.executeUpdate() > 0
            }
        }
    }

    fun refresh(refreshToken: String, deviceId: String): AuthResponse {
        val tokenHash = sha256Hex(refreshToken)
        val now = System.currentTimeMillis()
        var replayTargetDevice: String? = null

        val result = runCatching {
            db.inTransaction { conn ->
                var foundId = ""
                var foundUserId = ""
                var foundDeviceId = ""
                var expiresAt = 0L
                var isRevoked = false

                conn.prepareStatement("SELECT id, user_id, device_id, expires_at_epoch_ms, is_revoked FROM refresh_tokens WHERE token_hash = ?").use { ps ->
                    ps.setString(1, tokenHash)
                    val rs = ps.executeQuery()
                    if (!rs.next()) throw AuthException("Invalid refresh token")
                    foundId = rs.getString("id")
                    foundUserId = rs.getString("user_id")
                    foundDeviceId = rs.getString("device_id")
                    expiresAt = rs.getLong("expires_at_epoch_ms")
                    isRevoked = rs.getBoolean("is_revoked")
                }

                if (foundDeviceId != deviceId) throw AuthException("Device mismatch")

                if (isRevoked || expiresAt < now) {
                    replayTargetDevice = foundDeviceId
                    throw AuthException("Refresh token expired or replayed")
                }

                conn.prepareStatement("UPDATE refresh_tokens SET is_revoked = TRUE WHERE id = ?").use { ps ->
                    ps.setString(1, foundId)
                    ps.executeUpdate()
                }
                conn.prepareStatement("UPDATE devices SET last_seen_epoch_ms = ? WHERE id = ? AND is_revoked = FALSE").use { ps ->
                    ps.setLong(1, now); ps.setString(2, foundDeviceId)
                    if (ps.executeUpdate() == 0) throw AuthException("Device has been revoked")
                }
                foundUserId
            }
        }

        // Persist replay revocation outside the rolled-back transaction so all active tokens on the device stay revoked
        val targetDevice = replayTargetDevice
        if (targetDevice != null) {
            db.withConnection { conn ->
                conn.prepareStatement("UPDATE refresh_tokens SET is_revoked = TRUE WHERE device_id = ?").use { ps ->
                    ps.setString(1, targetDevice)
                    ps.executeUpdate()
                }
            }
        }

        val userId = result.getOrElse { throw it }
        return issueTokenPair(userId, deviceId, now)
    }

    fun isDeviceActive(userId: String, deviceId: String): Boolean = db.withConnection { conn ->
        conn.prepareStatement("SELECT is_revoked FROM devices WHERE id = ? AND user_id = ?").use { ps ->
            ps.setString(1, deviceId); ps.setString(2, userId)
            val rs = ps.executeQuery()
            rs.next() && !rs.getBoolean("is_revoked")
        }
    }

    fun listDevices(userId: String): List<DeviceDto> = db.withConnection { conn ->
        val list = mutableListOf<DeviceDto>()
        conn.prepareStatement("SELECT id, device_name, platform, is_revoked, last_seen_epoch_ms FROM devices WHERE user_id = ? ORDER BY created_at_epoch_ms DESC").use { ps ->
            ps.setString(1, userId)
            val rs = ps.executeQuery()
            while (rs.next()) {
                list.add(
                    DeviceDto(
                        id = rs.getString("id"),
                        deviceName = rs.getString("device_name"),
                        platform = rs.getString("platform"),
                        isRevoked = rs.getBoolean("is_revoked"),
                        lastSeenEpochMs = rs.getLong("last_seen_epoch_ms"),
                    ),
                )
            }
        }
        list
    }

    fun revokeDevice(userId: String, deviceId: String): Boolean = db.inTransaction { conn ->
        val updated = conn.prepareStatement("UPDATE devices SET is_revoked = TRUE WHERE id = ? AND user_id = ?").use { ps ->
            ps.setString(1, deviceId); ps.setString(2, userId)
            ps.executeUpdate() > 0
        }
        if (updated) {
            conn.prepareStatement("UPDATE refresh_tokens SET is_revoked = TRUE WHERE device_id = ? AND user_id = ?").use { ps ->
                ps.setString(1, deviceId); ps.setString(2, userId)
                ps.executeUpdate()
            }
        }
        updated
    }

    private fun issueTokenPair(userId: String, deviceId: String, now: Long): AuthResponse {
        val accessToken = JWT.create()
            .withIssuer(config.jwtIssuer)
            .withAudience(config.jwtAudience)
            .withSubject(userId)
            .withClaim("deviceId", deviceId)
            .withIssuedAt(Date(now))
            .withNotBefore(Date(now - 5_000L))
            .withExpiresAt(Date(now + accessTokenTtlMs))
            .sign(Algorithm.HMAC256(config.jwtSecret))

        val rawRefresh = randomHex(32)
        val refreshHash = sha256Hex(rawRefresh)
        val rtId = "rt_${UUID.randomUUID()}"

        db.withConnection { conn ->
            conn.prepareStatement("INSERT INTO refresh_tokens(id, user_id, device_id, token_hash, expires_at_epoch_ms, is_revoked, created_at_epoch_ms) VALUES (?, ?, ?, ?, ?, FALSE, ?)").use { ps ->
                ps.setString(1, rtId)
                ps.setString(2, userId)
                ps.setString(3, deviceId)
                ps.setString(4, refreshHash)
                ps.setLong(5, now + refreshTokenTtlMs)
                ps.setLong(6, now)
                ps.executeUpdate()
            }
        }

        return AuthResponse(
            userId = userId,
            deviceId = deviceId,
            accessToken = accessToken,
            refreshToken = rawRefresh,
            expiresInSeconds = accessTokenTtlMs / 1000L,
        )
    }

    internal fun verifyPasswordRecord(password: String, salt: String, storedHash: String): Pair<Boolean, Boolean> {
        return if (storedHash.startsWith(HASH_PREFIX)) {
            val remainder = storedHash.removePrefix(HASH_PREFIX)
            val sep = remainder.indexOf('$')
            val iterations = if (sep > 0) remainder.substring(0, sep).toIntOrNull() ?: CURRENT_PBKDF2_ITERATIONS else CURRENT_PBKDF2_ITERATIONS
            val expectedHex = if (sep > 0) remainder.substring(sep + 1) else remainder
            val actualHex = pbkdf2Hex(password, salt, iterations)
            val valid = MessageDigest.isEqual(actualHex.encodeToByteArray(), expectedHex.encodeToByteArray())
            valid to (valid && iterations < CURRENT_PBKDF2_ITERATIONS)
        } else {
            val actualHex = pbkdf2Hex(password, salt, LEGACY_PBKDF2_ITERATIONS)
            val valid = MessageDigest.isEqual(actualHex.encodeToByteArray(), storedHash.encodeToByteArray())
            valid to valid // Upgrade legacy hash on successful verification
        }
    }

    private fun encodePasswordHash(password: String, salt: String, iterations: Int): String =
        "$HASH_PREFIX$iterations$${pbkdf2Hex(password, salt, iterations)}"

    private fun pbkdf2Hex(password: String, salt: String, iterations: Int): String {
        val spec = PBEKeySpec(password.toCharArray(), salt.encodeToByteArray(), iterations, 256)
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        return factory.generateSecret(spec).encoded.joinToString("") { "%02x".format(it) }
    }

    private fun randomHex(bytes: Int): String =
        ByteArray(bytes).also { random.nextBytes(it) }.joinToString("") { "%02x".format(it) }

    private fun sha256Hex(raw: String): String =
        MessageDigest.getInstance("SHA-256").digest(raw.encodeToByteArray())
            .joinToString("") { "%02x".format(it) }
}
