# PocketPilot AI — Testing Guide

## Test Suites
- **Client & Shared Domain (`:composeApp:desktopTest`, 48 tests):**
  - `MoneyTest` (7), `DatabaseMigrationTest` (1), `FinanceRepositoryTest` (5), `AnalyticsEngineTest` (3), `BankDataProviderTest` (2), `BillsSubscriptionsEngineTest` (3), `BudgetEngineTest` (3), `CsvImportEngineTest` (4), `SavingsGoalEngineTest` (3), `ReminderPlannerTest` (1), `SecurityAndBackupTest` (4), `WhatIfSimulatorTest` (3), `SyncEngineTest` (2), `VoiceTransactionParserTest` (2), `WellnessEngineTest` (2), `HybridAiEngineTest` (3).
- **Backend Integration (`:server:test`, 3 integration tests):**
  - `ServerIntegrationTest` — Auth rotation/replay/device revocation, 2-client sync/conflicts/tombstones/user isolation, and server-side Cloud AI consent enforcement.

## Commands
```powershell
.\gradlew.bat :composeApp:desktopTest --max-workers=2
.\gradlew.bat :server:test --max-workers=2
```
In CI (`.github/workflows/ci.yml`), `POSTGRES_REQUIRED=true` runs `:server:test` against a live **PostgreSQL 16** container.
