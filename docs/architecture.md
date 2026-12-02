# PocketPilot AI — Technical Architecture

## Overview
PocketPilot AI uses a Clean Architecture package layout inside `:composeApp` (`commonMain`, `androidMain`, `desktopMain`, `wasmJsMain`, `iosMain`) paired with an optional `:server` JVM module (Ktor Server + PostgreSQL).

```mermaid
flowchart LR
    subgraph Client[":composeApp (KMP + Compose Multiplatform)"]
        F["feature/* (UI Screens)"]
        D["domain/* (Engines & Rules)"]
        I["intelligence/ai/* (Local & Cloud AI)"]
        R["data/repository (FinanceRepository)"]
        S["data/db (SQLDelight 2.1.0)"]
        F --> D
        F --> I
        F --> R
        D --> R
        I --> R
        R --> S
    end
    subgraph OptionalBackend[":server (Optional Ktor + PostgreSQL)"]
        Auth["AuthService (JWT + Rotating Refresh)"]
        Sync["ServerSyncService"]
        Proxy["AI Proxy (Consent-Gated)"]
    end
    R -. "KtorSyncTransport" .-> Sync
    I -. "KtorCloudAiProvider" .-> Proxy
```

## Core Packages
- `com.pocketpilot.core.money` — Exact `Long` minor-unit `Money` and `CurrencyCode`.
- `com.pocketpilot.core.ui` — Midnight Navy / Deep Blue / Emerald Green theme, components, Canvas charts.
- `com.pocketpilot.domain.*` — `budget`, `csv`, `goals`, `analytics`, `wellness`, `simulator`, `voice`, `bills`, `notifications`, `sync`, `security`, `bank`.
- `com.pocketpilot.intelligence.ai` — `LocalAiEngine`, `ReadOnlyFinancialTools`, `HybridAiOrchestrator`, `SensitiveDataRedactor`.
- `com.pocketpilot.data.*` — `DatabaseFactory`, `FinanceRepository`, `KtorBackendClient`.
- `com.pocketpilot.feature.*` — `dashboard`, `accounts`, `transactions`, `csvimport`, `budgets`, `goals`, `analytics`, `wellness`, `ai`, `simulator`, `voice`, `bills`, `security`, `bank`, `navigation`.
