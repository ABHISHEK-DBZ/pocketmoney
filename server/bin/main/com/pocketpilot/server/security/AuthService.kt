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

    fun register(email: String, password: String, deviceName: String, platform: String): AuthResponse {
        val cleanEmail = email.trim().lowercase()
        require(cleanEmail.contains("@") && cleanEmail.length >= 5) { "Invalid email address" }
        require(password.length >= 8) { "Password must be at least 8 characters" }
        require(deviceName.isNotBlank()) { "Device name is required" }

        val salt = randomHex(16)
        val hash = pbkdf2Hex(password, salt)
        val userId = "usr_${UUID.randomUUID()}"
        val deviceId = "dev_${UUID.randomUUID()}"
        val now = System.currentTimeMillis()

        db.inTransaction { conn ->
            conn.prepareStatement("SELECT 1 FROM users WHERE email = ?").use { ps ->
                ps.setString(1, cleanEmail)
                if (ps.executeQuery().next()) throw AuthException("Email already registered")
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

        val actualHash = pbkdf2Hex(password, salt)
        if (!MessageDigest.isEqual(actualHash.encodeToByteArray(), expectedHash.encodeToByteArray())) {
            throw AuthException("Invalid credentials")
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

    fun refresh(refreshToken: String, deviceId: String): AuthResponse {
        val tokenHash = sha256Hex(refreshToken)
        val now = System.currentTimeMillis()

        val userId = db.inTransaction { conn ->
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

            // Replay detection: if a rotated/revoked refresh token is reused, revoke all tokens for this device
            if (isRevoked || expiresAt < now) {
                conn.prepareStatement("UPDATE refresh_tokens SET is_revoked = TRUE WHERE device_id = ?").use { ps ->
                    ps.setString(1, foundDeviceId)
                    ps.executeUpdate()
                }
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

    private fun pbkdf2Hex(password: String, salt: String): String {
        val spec = PBEKeySpec(password.toCharArray(), salt.encodeToByteArray(), 120_000, 256)
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        return factory.generateSecret(spec).encoded.joinToString("") { "%02x".format(it) }
    }

    private fun randomHex(bytes: Int): String =
        ByteArray(bytes).also { random.nextBytes(it) }.joinToString("") { "%02x".format(it) }

    private fun sha256Hex(raw: String): String =
        MessageDigest.getInstance("SHA-256").digest(raw.encodeToByteArray())
            .joinToString("") { "%02x".format(it) }
}
