# PocketPilot AI

**Your Money. Your Intelligence. Your Control.**

PocketPilot AI is a privacy-first, offline-first personal finance operating system built with **Kotlin Multiplatform** and **Compose Multiplatform**, targeting **Android**, **iOS**, **Desktop (JVM)**, and **Web (Wasm)**.

## Core Principles

- **Exact Financial Arithmetic:** Monetary values are represented using integer minor units (`Long`) and explicit `CurrencyCode` via `com.pocketpilot.core.money.Money` — never `Float` or `Double`.
- **Offline-First:** Core financial workflows work without an internet connection.
- **Privacy & Control:** AI assistants never mutate financial records directly, and sensitive balances can be masked on-screen.

## Project Structure

- `composeApp/` — Shared Kotlin Multiplatform & Compose Multiplatform application (`core/`, `feature/`).
- `iosApp/` — iOS SwiftUI host wrapping `MainViewController`.
- `docs/` — Architecture notes and design documentation.

## Building & Running (Phase 1)

### Desktop (JVM)
```bash
./gradlew :composeApp:desktopTest
./gradlew :composeApp:run
```

### Android
```bash
./gradlew :composeApp:assembleDebug
```

### Web (Wasm)
```bash
./gradlew :composeApp:wasmJsBrowserProductionWebpack
```

### iOS
iOS targets (`iosX64`, `iosArm64`, `iosSimulatorArm64`) are configured in `composeApp/build.gradle.kts` and `iosApp/`. Building and running iOS requires macOS and Xcode.

## License

Licensed under the [MIT License](LICENSE).
