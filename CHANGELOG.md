# Changelog

All notable changes to PocketPilot AI are documented in this file.

## [0.1.0] - 2026-12-02

### Added
- **Core Domain & UI (Phase 1):** Midnight Navy / Emerald Green design system, deterministic `Money` & `CurrencyCode` minor-unit arithmetic, dashboard and navigation shell.
- **Database & Multi-Account Ledger (Phase 2):** SQLDelight 2.1.0 schema, foreign keys, indexes, multi-account management, internal transfer isolation, and separate credit liability tracking.
- **CSV Import & Budget Engines (Phase 3):** Preview, auto/manual column mapping, configurable date/currency parsing, duplicate detection, row-level validation, and monthly category budgets.
- **Savings Goals, Analytics & Wellness (Phase 4):** Multi-goal tracking, contribution history, deterministic analytics engine, and financial wellness score.
- **Hybrid AI & What-If Simulator (Phase 5):** Offline Layer 1 deterministic financial assistant, opt-in `AIConsent` + `SensitiveDataRedactor`, `ReadOnlyFinancialTools`, and `WhatIfSimulator`.
- **Voice Entry, Bills & Subscriptions (Phase 6):** Natural-language `VoiceTransactionParser` with explicit confirmation, recurring bills/subscriptions, and deterministic reminder planner.
- **Offline Sync, Security & Encrypted Backup (Phase 7):** Outbox pattern (`SyncOperation`, `SyncTombstone`, `SyncConflict`), `SecureStorage`, and `EncryptedBackupEngine`.
- **Bank Integration & Optional Backend (Phase 8):** Optional Ktor `:server` + PostgreSQL migration (`V1__initial_schema.sql`), `BankDataProvider`, `MockBankProvider` (`DEMO DATA`), and `AccountAggregatorBoundaryProvider`.
- **Multi-Platform Validation & CI/CD (Phase 9):** 4-platform validation matrix, `.github/workflows/ci.yml`, and server/client integration tests.
- **Documentation & Release Polish (Phase 10):** `README.md`, architecture/database/AI/bank/user/testing/release docs, `ADR-001`–`ADR-010`, competition essay, demo script, and release metadata.
