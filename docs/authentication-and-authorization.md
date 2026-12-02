# PocketPilot AI — Authentication & Authorization Architecture

## Password Hashing (`AuthService.kt`)
- **Algorithm:** `PBKDF2WithHmacSHA256`, **600,000 iterations** (versioned `$pbkdf2-sha256$600000$<hex>`), 16-byte `SecureRandom` salt, constant-time `MessageDigest.isEqual` verification.
- **Gradual Migration:** Legacy `120_000`-iteration hashes verify during `login` and automatically upgrade to `600_000` iterations without breaking existing users.
- **Argon2id Evaluation:** Native Argon2id JNI libraries were avoided to keep cross-platform JVM/Docker builds self-contained; 600,000-iteration PBKDF2-HMAC-SHA256 meets OWASP's PBKDF2 guidance.

## JWT & Session Security
- **Access Tokens:** HS256 (`Algorithm.HMAC256`), 15-minute TTL, validated against `issuer`, `audience`, `subject`, `notBefore`, `expiresAt`, and active non-revoked `deviceId`.
- **Refresh Tokens:** 32-byte `SecureRandom` token stored as SHA-256 hash, rotated on each `/api/v1/auth/refresh`.
- **Replay Protection:** Reusing a revoked or expired refresh token revokes **all** refresh tokens for that device in an independent committed DB call (surviving transaction rollback).
- **Device Binding:** `POST /api/v1/sync/push` enforces `req.deviceId == jwtDeviceId`.
- **Admin Routes:** No admin API exists; all routes are strictly user-scoped from the verified `JWTPrincipal`.
