# PocketPilot AI — Bank Integration & Regulatory Boundary

## Architecture (`BankDataProvider`)
All bank integrations implement the read-only `BankDataProvider` interface in [BankDataProvider.kt](file:///c:/Users/Abhishek/Downloads/pocket/composeApp/src/commonMain/kotlin/com/pocketpilot/domain/bank/BankDataProvider.kt):
- `ManualBankProvider` — Offline user-managed accounts.
- `CsvBankProvider` — Bank statement CSV import via `CsvImportEngine`.
- `MockBankProvider` — Deterministic demo accounts and transactions explicitly tagged `isDemoData = true` (`DEMO DATA`).
- `AccountAggregatorBoundaryProvider` — Protocol boundary for future Account Aggregator integration.

## Regulatory Boundary
- PocketPilot AI **is not** a licensed Account Aggregator or Financial Information User (FIU).
- Live Account Aggregator calls are intentionally disabled (`UnsupportedOperationException`) until RBI Account Aggregator Directions 2025 / ReBIT / Sahamati onboarding and legal review are completed.
- PocketPilot AI never scrapes bank websites and never requests or stores net-banking passwords, OTPs, or banking PINs.
