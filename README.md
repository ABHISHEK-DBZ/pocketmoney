# PocketPilot AI

**Your Money. Your Intelligence. Your Control.**

PocketPilot AI is a privacy-first, offline-first personal finance operating system built with **Kotlin Multiplatform** and **Compose Multiplatform**. Designed for college students, young professionals, freelancers, and individuals with irregular income, it combines deterministic integer financial accounting with an offline-capable AI assistant, scenario simulator, multi-account ledger, smart budgeting, and optional Ktor + PostgreSQL synchronization.

---

## Feature Overview & Honest Status

| Module | Capability | Status |
| :--- | :--- | :--- |
| **Dashboard (A)** | Net worth, cash-flow, expense breakdown, budgets, goals, bills, wellness, privacy mask, widget customization | Implemented & tested |
| **Transactions & Accounts (B, C)** | Multi-account (Cash/Savings/Current/Credit/Wallet/Custom), internal transfers, credit liabilities, search/filter/CSV export | Implemented & tested |
| **CSV Import Engine (D)** | File picker/paste/sample, auto column detection + manual mapping, date/amount validation, duplicate detection, confirmation | Implemented & tested |
| **Smart Budget Engine (E)** | Monthly/weekly budgets, rollover, 80% warning & 100% limit alerts, transfer/card-settlement exclusion | Implemented & tested |
| **Savings Goals (F)** | Templates, priority, pause/resume/archive, account-linked contributions, completion estimates, milestones | Implemented & tested |
| **Financial Analytics (I)** | Cash-flow trends, category/account breakdowns, anomaly & recurring detection, date/account filters | Implemented & tested |
| **Financial Wellness (O)** | Explainable 4-factor habit score (0–100), milestones, saving challenges, non-credit-score disclaimer | Implemented & tested |
| **Offline AI Assistant (G)** | Deterministic local intent & entity parser, exact `Money` math, read-only tools, calculation breakdowns | Implemented & tested |
| **Optional Cloud AI Adapter (G)** | Opt-in consent, `SensitiveDataRedactor`, Ktor proxy client, deterministic local fallback | Implemented & tested (proxy client) |
| **What-If Simulator (H)** | Monthly savings, expense increase, income drop, large purchase, emergency fund, goal projections | Implemented & tested |
| **Voice Entry (J)** | `VoiceTransactionParser`, editable draft, confirmation; Android `RecognizerIntent` + manual fallback everywhere | Parser tested; Android mic runtime pending device |
| **Bills & Subscriptions (K)** | Bill CRUD, recurring schedules, credit card settlement vs. expense, subscription cost summaries, `ReminderPlanner` | Implemented & tested |
| **Offline Sync Engine (M)** | Persistent SQLDelight outbox, `Mutex` coordinator, exponential backoff + jitter, conflicts, tombstones | Implemented & tested |
| **Security & Privacy (N)** | PBKDF2 PIN lock + progressive lockout, Android Keystore, AES-256-GCM encrypted backup v2, cascading wipe | Implemented & tested |
| **Bank Integration (L)** | `BankDataProvider`, Manual, CSV, `MockBankProvider` (`DEMO DATA`), `AccountAggregatorBoundaryProvider` | Mock tested; AA is boundary only |
| **Ktor Server & PostgreSQL** | Optional `:server` module: JWT + rotating refresh tokens, device revocation, sync, AI proxy, Docker | Tested via H2 PG mode; CI configured for PG 16 |

---

## Architecture

```mermaid
flowchart TB
    UI["Compose Multiplatform UI<br/>(Android · Desktop · Web Wasm · iOS)"]
    Domain["Shared Kotlin Domain<br/>Money · Budgets · Goals · Analytics · Wellness · Simulator · Local AI"]
    Repo["FinanceRepository & SyncCoordinator"]
    DB["SQLDelight 2.1.0 (Local-First SQLite / sql.js)"]
    Bank["BankDataProvider<br/>(Manual · CSV · Mock Demo · AA Boundary)"]
    Server["Optional Ktor Server + PostgreSQL 16<br/>(JWT Auth · Sync · Consent · AI Proxy)"]

    UI --> Domain
    UI --> Repo
    Domain --> Repo
    Repo --> DB
    Bank --> Repo
    Repo -. "Opt-in Consent + Ktor Client" .-> Server
```

- **Exact Financial Arithmetic:** All money uses `Money(minorUnits: Long, currency: CurrencyCode)`—never `Float` or `Double`.
- **Read-Only AI:** `ReadOnlyFinancialTools` exposes zero mutation methods.

---

## Build & Test Commands

```powershell
# Desktop & shared domain/database unit tests (48 tests)
.\gradlew.bat :composeApp:desktopTest --max-workers=2

# Backend integration tests & server build (3 tests)
.\gradlew.bat :server:test :server:build --max-workers=2

# Android Debug & Release APKs
.\gradlew.bat :composeApp:assembleDebug --max-workers=2
.\gradlew.bat :composeApp:assembleRelease --max-workers=2

# Desktop JVM JAR & launch
.\gradlew.bat :composeApp:desktopJar --max-workers=2
.\gradlew.bat :composeApp:run

# WebAssembly (Wasm) production bundle
.\gradlew.bat :composeApp:wasmJsBrowserProductionWebpack --max-workers=2
```

---

## Privacy, Security & Regulatory Boundaries

- **Offline-First:** Core finance features run completely without internet or `:server`.
- **SQLite Encryption Limitation:** Local SQLite is not full-DB encrypted (SQLCipher is not bundled across all 4 targets). Portable backups use **AES-256-GCM + PBKDF2-HMAC-SHA256 (310,000 iterations)** with no unencrypted fallback.
- **Account Aggregator Notice:** PocketPilot AI is **not** a licensed Financial Information User (FIU) and does not claim live Account Aggregator connectivity.

---

## Documentation Index

- [Architecture](docs/architecture.md) | [Database Schema](docs/database-schema.md) | [AI Architecture](docs/ai-architecture.md)
- [Security](docs/security.md) | [Privacy](docs/privacy.md) | [Sync Architecture](docs/sync-architecture.md)
- [Bank Integration](docs/bank-integration.md) | [Deployment](docs/deployment.md) | [Installation](docs/installation.md)
- [User Guide](docs/user-guide.md) | [Testing](docs/testing.md) | [Validation Matrix](docs/validation-matrix.md)
- [ADRs](docs/adr/ADR-001.md) | [Competition Essay](docs/competition-essay.md) | [Demo Script](docs/demo-script.md) | [Final Project Report](docs/FINAL_PROJECT_REPORT.md)

## License

Licensed under the [MIT License](LICENSE).
