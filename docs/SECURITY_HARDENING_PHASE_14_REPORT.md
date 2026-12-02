# PocketPilot AI — Phase 14 Security Hardening Report

## Remediations Applied (`security/production-hardening`)
- **SEC-001 (Fixed and verified):** Refresh-token replay revocation in `AuthService.kt` now commits in a dedicated connection outside the rolled-back transaction.
- **SEC-002 (Fixed and verified):** `ServerConfig.fromEnv()` fails closed in production on missing/weak `JWT_SECRET`, blank/placeholder `DATABASE_PASSWORD`, non-PostgreSQL `DATABASE_URL`, invalid `PORT`, blank/wildcard `CORS_ALLOWED_ORIGINS`, or non-HTTPS `APP_BASE_URL`.
- **SEC-003 (Fixed and verified):** Installed strict `CORS` allowlist + security response headers (`nosniff`, `no-referrer`, `DENY`, `Permissions-Policy`, `no-store` on `/api/**`, conditional `HSTS`).
- **SEC-004 (Fixed and verified):** Added `sync` (60/min) and `account` (10/min) rate limits + safe `correlationId` 500 handler in `StatusPages`.
- **SEC-005 (Fixed and verified):** Upgraded server password hashing to versioned `$pbkdf2-sha256$600000$` with gradual migration on login and generic registration errors.
- **SEC-006 (Fixed and verified):** `/api/v1/ai/explain` reports `server-deterministic-proxy` honestly.
- **SEC-007 (Fixed and verified):** `CsvImportEngine` enforces 2 MiB / 10,000-row limits and `sanitizeCsvCell()` neutralizes spreadsheet formula injection.
- **SEC-008 (Fixed and verified):** Added authenticated `DELETE /api/v1/account`, `POST /api/v1/auth/logout`, `POST /api/v1/auth/change-password`, and public `/privacy`, `/terms`, `/delete-account` HTML routes.
- **SEC-009 (Disclosed):** Local SQLDelight SQLite remains unencrypted at rest (no SQLCipher); disclosed in UI and `SECURITY.md`.

## Remaining Risks & Deployment Notes
- Single-instance Ktor `RateLimit` is in-memory; multi-instance production requires a distributed rate-limiter or reverse-proxy tier.
- Live PostgreSQL TLS verification requires deployment environment configuration (`POSTGRES_REQUIRED=true` verified in CI Job D).
