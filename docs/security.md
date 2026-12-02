# PocketPilot AI — Security Architecture & Threat Model

## 1. Threat Model
- **Local Device Access:** Mitigated optionally via Application PIN Lock (`PinHasher`: salted 10,000-round SHA-256 with constant-time comparison) and inactivity lock masking.
- **Portable Backup Exposure:** Mitigated via `EncryptedBackupEngine` using `PBKDF2WithHmacSHA256` (100,000 iterations) + `AES-256-GCM` (128-bit tag) + SHA-256 integrity verification. Unencrypted backup fallback is explicitly disabled.
- **Unauthorized AI Data Exfiltration:** Cloud AI is disabled by default, requires explicit opt-in consent, and passes only minimized/redacted summaries (`SensitiveDataRedactor`).
- **AI Financial Mutation:** `ReadOnlyFinancialTools` exposes zero mutation methods.

## 2. Encryption Boundaries & Honest Platform Limitations
- **Local SQLite Database:** SQLDelight/SQLite is **not** full-database-at-rest encrypted (SQLCipher is not bundled across all 4 targets including `wasmJs`).
- **Platform Secure Storage (`SecureStorage`):**
  - **Android:** `AndroidKeyStore` AES-256-GCM wrapped `SharedPreferences`.
  - **Desktop JVM / Web Wasm / iOS:** Hardware-backed keystore is reported as `UNSUPPORTED`; passphrase-based encryption is used instead of storing plaintext keys alongside data.
- **Biometrics:** `BiometricAuthenticator` honestly reports `Unavailable` on targets without native biometric binding and falls back to PIN unlock.
