# PocketPilot AI — Privacy & Consent Lifecycle

## Consent Principles
- **Cloud AI (`cloud_ai_enabled`):** Disabled by default (`0`). Enabling requires explicit user toggle in AI Privacy or Security & Privacy settings, recording `policy_version` and `updated_at_epoch_ms`.
- **Sensitive Amount Redaction (`redact_sensitive_amounts`):** Enabled by default (`1`). Masks exact monetary figures before constructing `RedactedAiContext`.
- **Cross-Device Sync (`sync_consent_enabled`):** Disabled by default (`0`). Sync queue processing is blocked unless explicitly enabled.
- **Revocation:** Disabling consent immediately blocks subsequent cloud AI requests and sync batches.

## Data Export & Account Deletion
- Users can export CSV transactions and JSON data summaries locally.
- **Delete All Local Data** executes an atomic SQLDelight transaction wiping `BillPayment`, `Bill`, `Subscription`, `GoalContribution`, `SavingsGoal`, `Budget`, `Transfer`, `TransactionRecord`, `FinancialAccount`, custom `Category` rows, `AIConversation`, `AIConsent`, `SecuritySettings`, `SyncConflict`, `SyncOperation`, and `SyncTombstone`.
- External encrypted backup files or previously synchronized remote devices cannot be remotely wiped by local deletion.
