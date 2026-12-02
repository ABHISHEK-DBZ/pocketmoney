# Contributing to PocketPilot AI

Thank you for your interest in contributing to PocketPilot AI!

## Development Prerequisites
- **JDK 17+**
- **Android SDK** (for Android builds)
- **Gradle Wrapper** (`.\gradlew.bat` on Windows, `./gradlew` on macOS/Linux)
- **PostgreSQL 16** (optional; `:server:test` defaults to H2 PostgreSQL compatibility mode locally unless `POSTGRES_REQUIRED=true` is set)

## Core Engineering Rules
1. **Deterministic Money Math:** Always use `Money` (integer `Long` minor units) and `CurrencyCode`. Never use `Float` or `Double` for monetary calculations.
2. **Database Migrations:** Never edit published `.sqm` files or break the SQLDelight migration chain (`1.sqm`–`4.sqm` to schema v5). Add a new numbered `.sqm` migration and cover it in `DatabaseMigrationTest`.
3. **AI Safety:** AI tools must remain read-only (`ReadOnlyFinancialTools`). Cloud AI calls must respect `AIConsent` and pass through `SensitiveDataRedactor`.
4. **Honest Claims:** Label mock/sandbox bank data as `DEMO DATA`. Never claim live Account Aggregator/FIU integration without licensed credentials.
5. **Windows Build Tip:** Pass `--max-workers=2` on Windows when running multi-target Gradle builds to avoid Dex file-lock races.

## Verification Before Opening a PR
Run the local verification suite:
```powershell
.\gradlew.bat :composeApp:desktopTest :server:test :composeApp:assembleDebug :composeApp:desktopJar :composeApp:wasmJsBrowserProductionWebpack --max-workers=2
```
