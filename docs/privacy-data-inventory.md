# PocketPilot AI — Privacy Data Inventory

Matches `LegalDocumentRegistry.dataInventory`:

| Category | Source | Purpose | Storage | Third-Party Access | Retention | Deletion |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| **Accounts & Balances** | User / CSV | Ledger & net worth | On-device SQLDelight | None unless Cloud Sync consented | Until deleted | Immediate wipe |
| **Transactions & Transfers** | User / CSV / Voice | Cash flow & analytics | On-device SQLDelight | None unless Cloud Sync consented | Until deleted | Immediate wipe |
| **Budgets & Savings Goals** | User | Limits & targets | On-device SQLDelight | None unless Cloud Sync consented | Until deleted | Immediate wipe |
| **Bills & Subscriptions** | User | Due reminders | On-device SQLDelight | None | Until deleted | Immediate wipe |
| **Profile & Preferences** | User Settings | Greeting, currency, UI | On-device SQLDelight | None | Until deleted | Reset on wipe |
| **Device & Auth Metadata** | Cloud signup/login | JWT device binding | Optional PostgreSQL | Self-hosted server only | Until deleted | `DELETE /api/v1/account` |
| **AI Conversations** | User queries | Offline Layer 1 / opt-in AI | On-device SQLDelight | None unless Cloud AI consented | Until cleared | Cleared on wipe |
| **Diagnostics / Ads** | Not collected | N/A | None | None | N/A | N/A |
