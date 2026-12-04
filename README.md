<div align="center">

# PocketPilot AI

**Your Money. Your Intelligence. Your Control.**

A privacy-first, offline-first personal finance operating system built with **Kotlin Multiplatform** & **Compose Multiplatform** — featuring deterministic integer accounting, Biometric + PIN security, a 3D Particle Globe Voice Entry, multi-step Budget & Goal wizards, and a dedicated Web SaaS workspace.

[![Kotlin](https://img.shields.io/badge/Kotlin-2.1.0-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white)](https://kotlinlang.org)
[![Compose Multiplatform](https://img.shields.io/badge/Compose%20Multiplatform-1.7.3-4285F4?style=for-the-badge&logo=jetpackcompose&logoColor=white)](https://www.jetbrains.com/lp/compose-multiplatform/)
[![Platforms](https://img.shields.io/badge/Platforms-Android%20%7C%20Web%20Wasm%20%7C%20Desktop%20%7C%20iOS-183B2D?style=for-the-badge)](https://github.com/ABHISHEK-DBZ/pocketmoney)
[![License: MIT](https://img.shields.io/badge/License-MIT-B5C982?style=for-the-badge)](LICENSE)

</div>

---

## Why PocketPilot AI?

Most finance apps either lock your data in the cloud or feel like clunky spreadsheets. **PocketPilot AI** runs **100% locally on your device** using SQLDelight, exact `Long` minor-unit currency math (zero floating-point rounding bugs), and an offline-capable AI copilot — with optional self-hosted Ktor + PostgreSQL sync when you want it.

### Platform Experiences
- **Android App:** Warm Ivory (`#F5F3EB`) & Forest Green (`#183B2D`) editorial fintech UI with Dark Mode, Fingerprint/Face Biometrics (`BiometricPrompt`), and smooth off-thread `Dispatchers.Default` rendering.
- **Web App (Wasm + PWA):** Dedicated Crisp Light SaaS workspace (`WebWorkspaceShell` + 3-column bento Dashboard) installable directly from Chrome/Edge as a Progressive Web App.
- **Desktop (JVM) & iOS:** Shared Kotlin Multiplatform domain, SQLDelight ledger, and native platform integrations.

---

## Core Modules

| Module | What It Does |
| --- | --- |
| **Overview & Multi-Account Ledger** | Net worth, cash-flow trends, expense breakdown, Cash/Savings/Current/Credit/Wallet accounts, internal transfers, privacy mask |
| **Budgets (7-Step Wizard)** | Monthly & weekly budgets, searchable categories, historical spending AI suggestions, 50%/80%/100% alerts, rollover, detail drill-down |
| **Savings Goals (6-Step Wizard)** | Templates (Emergency Fund, Laptop, Phone, Education, Travel, Car, House, Custom), progress rings, milestone badges, linked contributions |
| **Voice Entry (Particle Globe)** | Interactive 3D-projected Fibonacci-sphere Particle Globe with constellation lines & reactive pulse rings; parses natural speech on-device |
| **Bills & Subscriptions** | Recurring bills, due-soon/overdue status, credit card settlements vs expenses, subscription monthly/annual totals |
| **CSV Statement Import** | Android Storage Access Framework / file picker, auto column detection, manual mapping, duplicate prevention, preview before import |
| **Financial Wellness & Simulator** | Transparent 4-factor habit score (`0–100`), saving challenges, and What-If scenario simulator (runway, expense shock, goal projection) |
| **Security & Privacy** | Android Biometric Unlock + PBKDF2 PIN Lock with progressive lockout, AES-256-GCM encrypted backups, zero hardcoded secrets |

---

## Architecture

```mermaid
flowchart TB
    UI["Compose Multiplatform UI<br/>(Android Forest/Ivory · Web SaaS · Desktop · iOS)"]
    VM["ViewModels & Off-Thread Dispatchers<br/>(Dispatchers.Default + Conflated Flows)"]
    Domain["Shared Kotlin Domain<br/>(Money · Budgets · Goals · Analytics · Wellness · Simulator · Local AI)"]
    DB["SQLDelight 2.1.0<br/>(On-Device SQLite / sql.js)"]
    Server["Optional Self-Hosted Ktor + PostgreSQL 16<br/>(JWT Auth · Sync · AI Proxy)"]

    UI --> VM --> Domain --> DB
    Domain -. "Opt-in Consent" .-> Server
```

---

## Quick Start & Installation

### Prerequisites
- **JDK 17+**
- **Android Studio** (for Android emulator/device or Compose `@Preview`)
- **Gradle Wrapper** (included — no global Gradle install needed)

---

### 1. Android (APK & Local Build)

Build the installable Debug APK:
```powershell
.\gradlew.bat :composeApp:assembleDebug --max-workers=2
```
- **Output APK:** `composeApp/build/outputs/apk/debug/composeApp-debug.apk`
- Transfer the APK to your Android phone and tap to install (or install via Android Studio).
- Open `composeApp/src/androidMain/kotlin/com/pocketpilot/feature/dashboard/HomeScreenPreview.kt` in Android Studio to inspect `HomeScreenPreview` (Light & Dark) in Compose Preview.

Build the Release APK:
```powershell
.\gradlew.bat :composeApp:assembleRelease --max-workers=2
```

---

### 2. Web App (Wasm + Installable PWA)

Run the live development server:
```powershell
.\gradlew.bat :composeApp:wasmJsBrowserDevelopmentRun
```
Open **`http://localhost:8080/`** in Chrome or Edge. You can click **Install PocketPilot AI** in the browser address bar to install it as a standalone PWA.

Build the production static bundle:
```powershell
.\gradlew.bat :composeApp:wasmJsBrowserProductionWebpack --max-workers=2
```
- **Output Bundle:** `composeApp/build/dist/wasmJs/productionExecutable/`

---

### 3. Desktop App (Windows / macOS / Linux)

Launch the desktop app directly:
```powershell
.\gradlew.bat :composeApp:run
```
Or build the standalone JAR:
```powershell
.\gradlew.bat :composeApp:desktopJar --max-workers=2
```

---

### 4. iOS App (macOS + Xcode)

1. Open `iosApp/iosApp.xcodeproj` in **Xcode** on macOS.
2. Select your simulator or iOS device and press **Run (`⌘R`)**.

---

### 5. Optional Backend Server (Ktor + PostgreSQL)

1. Copy the template environment file and set your own local values:
   ```bash
   cp server/.env.example server/.env
   ```
2. Start the server:
   ```powershell
   .\gradlew.bat :server:run
   ```
> **Note:** Core personal finance features work 100% offline without running `:server`.

---

## Running Tests

```powershell
# Shared domain, database & UI unit tests
.\gradlew.bat :composeApp:desktopTest --max-workers=2

# Backend integration tests
.\gradlew.bat :server:test --max-workers=2
```

---

## Security & Privacy

- **Zero Secrets Committed:** `.env`, `local.properties`, keystores (`.jks`, `.keystore`), and local databases (`.db`, `.sqlite`) are excluded via `.gitignore`.
- **Exact Money Math:** All monetary values use `Money(minorUnits: Long, currency: CurrencyCode)` — never `Float` or `Double`.
- **Read-Only AI Tools:** `ReadOnlyFinancialTools` exposes zero mutation methods to the AI assistant.

---

## License

Licensed under the [MIT License](LICENSE).
