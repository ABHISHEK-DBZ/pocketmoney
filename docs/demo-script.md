# PocketPilot AI — 5-Minute Live Demo Script

## Pre-Demo Setup & Reset
1. Build and launch the Desktop app (or Android Debug APK):
   ```powershell
   .\gradlew.bat :composeApp:run --max-workers=2
   ```
   *(Optional server for sync demo)*: Start PostgreSQL and run `.\gradlew.bat :server:run`.
2. **Clean Demo State:** If resetting prior demo data, delete the local desktop SQLite database file (or launch with a fresh user profile) and optionally load the sample CSV / `MockBankProvider` (`DEMO DATA`) fixture.
3. **Fallback Plan:** If the live server is unavailable during presentation, keep Sync in offline mode—every core feature (ledger, CSV import, budgets, goals, analytics, voice entry, and Layer 1 AI) works 100% offline.

---

## Timed Walkthrough (0:00 – 5:00)

### 0:00 – 0:45 | Problem & Dashboard Overview
- **Show:** Main Dashboard in Midnight Navy / Emerald Green theme.
- **Say:** "Most finance apps require handing over your financial life to a remote cloud before you can even track a budget. PocketPilot AI is local-first in Kotlin Multiplatform: all balances use exact integer minor units (`Money`), internal transfers never inflate income/expense, and credit liabilities are tracked separately from assets."

### 0:45 – 1:30 | Multi-Account & CSV Import Engine
- **Show:** Accounts view -> CSV Import flow. Select a sample bank CSV.
- **Say:** "Users without live bank APIs can import real statements immediately. PocketPilot auto-detects columns, lets you adjust date/currency mappings, flags duplicates and row-level validation errors, and shows an exact summary before committing."

### 1:30 – 2:15 | Voice Transaction Entry & Bills/Subscriptions
- **Show:** Voice Entry screen. Enter/speak `"Bought groceries for 1,200 rupees using HDFC credit card"`.
- **Say:** "Natural-language entry extracts amount, category, account, and intent—then requires explicit user confirmation before writing to SQLDelight. Recurring bills and subscriptions also generate deterministic reminder plans."

### 2:15 – 3:15 | Budgets, Savings Goals, Analytics & Wellness
- **Show:** Budgets progress bars, Savings Goals contribution tracker, Analytics & Wellness score.
- **Say:** "Budgets, multi-goal savings tracking, and financial wellness scoring all compute deterministically from the local SQLite ledger."

### 3:15 – 4:15 | Privacy-First Hybrid AI & What-If Simulator
- **Show:** AI Assistant (offline Layer 1 query: *"How much did I spend on food?"*) and What-If Simulator.
- **Say:** "Layer 1 AI answers financial questions completely offline using `ReadOnlyFinancialTools`—the AI can never mutate your ledger. Cloud AI is opt-in via `AIConsent` and passes through `SensitiveDataRedactor`. The What-If Simulator lets users test income/expense changes before committing."

### 4:15 – 5:00 | Sync Architecture, Bank Boundary & Security
- **Show:** Sync / Security / Bank Provider screen (`MockBankProvider` labeled `DEMO DATA` and `AccountAggregatorBoundaryProvider`).
- **Say:** "Offline writes queue in an outbox (`SyncOperation` / `SyncTombstone` / `SyncConflict`) for optional Ktor + PostgreSQL sync, and encrypted portable backups protect exported archives. Everything is verified across Android, Desktop, Web Wasm, and Server in our automated test suite."
