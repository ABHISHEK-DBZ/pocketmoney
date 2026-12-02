# PocketPilot AI — Database Schema & Migrations

## Client Database (SQLDelight 2.1.0, Schema v5)

Defined in [PocketPilot.sq](file:///c:/Users/Abhishek/Downloads/pocket/composeApp/src/commonMain/sqldelight/com/pocketpilot/data/db/PocketPilot.sq) with `generateAsync = true` for unified Android (`AndroidSqliteDriver`), Desktop (`JdbcSqliteDriver`), iOS (`NativeSqliteDriver`), and Web Wasm (`WebWorkerDriver` + `sql.js`) support.

### Tables (18 Total)
1. `UserProfile` — Local display profile and privacy mask preference.
2. `FinancialAccount` — Asset (`CASH`, `SAVINGS`, `CURRENT`, `WALLET`, `CUSTOM`) and liability (`CREDIT`) accounts in minor units.
3. `Category` — Built-in and custom income/expense categories.
4. `RecurringRule` — Recurrence metadata.
5. `ReceiptMetadata` — Local receipt attachment metadata.
6. `TransactionRecord` — Income/expense entries with `duplicate_fingerprint` and foreign keys to `FinancialAccount` and `Category`.
7. `Transfer` — Internal account transfers (excluded from income/expense totals).
8. `Budget` — Monthly/weekly spending limits with rollover flag.
9. `SavingsGoal` & `GoalContribution` — Goal templates, priority, status, and account-linked contribution history.
10. `Bill` & `BillPayment` — Recurring/one-time bills and payment history.
11. `Subscription` — Recurring subscriptions with cycle, trial expiry, and status.
12. `AIConversation` & `AIConsent` — Local AI chat history and granular consent settings (`policy_version`, `sync_consent_enabled`).
13. `SecuritySettings` — Salted PBKDF2 PIN hash, inactivity timeout, and last sync timestamp.
14. `BankConnection` — Read-only provider connection & consent metadata.
15. `SyncOperation`, `SyncConflict`, `SyncTombstone` — Persistent outbox, conflict audit trail, and deletion tombstones.

### Migration Chain
- `1.sqm` (v1 → v2): Composite index `idx_tx_kind_occurred`.
- `2.sqm` (v2 → v3): Extended `SavingsGoal` + added `GoalContribution`.
- `3.sqm` (v3 → v4): Extended `Bill` & `Subscription` + added `BillPayment`.
- `4.sqm` (v4 → v5): Extended `AIConsent` & `SyncOperation` + added `SecuritySettings`, `SyncConflict`, `SyncTombstone`.

## Optional Server Database (PostgreSQL 16)
Defined in [V1__initial_schema.sql](file:///c:/Users/Abhishek/Downloads/pocket/server/src/main/resources/db/migration/V1__initial_schema.sql): `users`, `devices`, `refresh_tokens`, `consent_records`, `sync_entities`, `sync_operations`, `sync_tombstones`, `sync_conflicts`, `backup_metadata`, `ai_audit_metadata`—all user-scoped by `user_id`.
