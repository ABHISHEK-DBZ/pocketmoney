# PocketPilot AI — Production Audit Baseline

- **Date:** 2026-12-02
- **Baseline Branch:** `ui/premium-fintech-refresh` (`b77a493`) -> working branch `security/production-hardening`
- **Remote:** `https://github.com/ABHISHEK-DBZ/pocketmoney.git`

## 1. Architecture & Platform Support
- **`:composeApp` (KMP + Compose Multiplatform 1.7.3, Kotlin 2.1.0, SQLDelight 2.1.0):**
  - **Android:** Debug & unsigned Release APKs build cleanly (`compileSdk 35`, `minSdk 26`). Local notification channel implemented; Google Play In-App Updates not yet wired.
  - **Desktop JVM:** Runnable JAR (`composeApp-desktop.jar`) and 51 unit/integration tests pass. No MSIX/AppInstaller packaging yet.
  - **WebAssembly (`wasmJs`):** Production webpack bundle builds with `sql-wasm.wasm` (`638 KiB`) and async SQLDelight (`WebWorkerDriver`). No Service Worker update controller yet.
  - **iOS (`iosMain`):** Source-configured; disabled on Windows (requires macOS/Xcode).
- **`:server` (Ktor 3.0.3 + Netty + PostgreSQL/HikariCP):**
  - **Routes:** `/health`, `/ready`, `/api/v1/auth/register`, `/api/v1/auth/login`, `/api/v1/auth/refresh`, `/api/v1/devices`, `DELETE /api/v1/devices/{deviceId}`, `/api/v1/consent`, `/api/v1/sync/push`, `/api/v1/sync/pull`, `/api/v1/backups/metadata`, `/api/v1/ai/explain`.
  - **Missing Routes:** `DELETE /api/v1/account`, public legal/account-deletion web routes (`/privacy`, `/terms`, `/delete-account`, etc.), update metadata / remote config routes.

## 2. Baseline Verification Counts
- `:composeApp:desktopTest`: **51 tests, 0 failures, 0 errors, 0 skipped** (18 suites, schema v1 -> v6 verified).
- `:server:test`: **3 tests, 0 failures, 0 errors, 0 skipped** (H2 PostgreSQL compatibility mode locally; CI Job D targets PostgreSQL 16).
- All 7 Gradle targets (`desktopTest`, `server:test`, `server:build`, `assembleDebug`, `assembleRelease`, `desktopJar`, `wasmJsBrowserProductionWebpack`) pass.

## 3. Known Baseline Limitations
- Local SQLite database is not full-DB encrypted (SQLCipher absent across all targets).
- `ServerConfig.fromEnv()` lacks strict production checks for `DATABASE_PASSWORD`, `DATABASE_URL`, `CORS_ALLOWED_ORIGINS`, and `JWT_SECRET` entropy.
- `AuthService.refresh()` replay revocation runs inside `inTransaction` and rolls back when `AuthException` is thrown.
- No automatic update infrastructure (`UpdateManager`) or legal/operator completeness checker exists yet.
