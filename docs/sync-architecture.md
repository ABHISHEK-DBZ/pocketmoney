# PocketPilot AI — Offline Sync Architecture

## Local-First Outbox Pattern
- All reads and writes execute locally in SQLDelight first; the app operates fully offline.
- Account creation, transfers, and transaction add/delete enqueue `SyncOperation` rows with unique `idempotency_key`s and `entity_version`s.
- Deletions record a `SyncTombstone` entry to prevent stale `UPSERT` operations from recreating deleted records.

## Sync Coordinator & Conflict Resolution
- `SyncCoordinator` guards queue processing with a coroutine `Mutex` so simultaneous workers cannot process the same operation.
- Transient failures schedule exponential backoff with deterministic jitter (`computeBackoffWithJitterMs`).
- Version conflicts create `SyncConflict` records (`OPEN`) rather than silently overwriting financial data; users resolve them via `KEEP_LOCAL` or `ACCEPT_REMOTE`.
- **Phase 7 Scope:** Uses `OfflineStubSyncTransport`; real Ktor Server sync endpoints are scheduled for Phase 8.
