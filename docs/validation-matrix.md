# PocketPilot AI — Platform Validation Matrix

| Platform / Component | Configured | Compiled Locally (Win 11) | Automated Tests | CI Workflow Job | Runtime / Device Verified | Honest Notes |
| :--- | :---: | :---: | :---: | :---: | :---: | :--- |
| **Desktop (JVM)** | Yes | Yes (`desktopJar`) | 48/48 passed (`desktopTest`) | Job A | Test-verified (SQLite + domain + sync) | Interactive GUI launch via `./gradlew :composeApp:run` |
| **Android** | Yes | Yes (`assembleDebug` & `assembleRelease`) | Shared `commonTest` + JVM | Job B | Not run on emulator/device (no `adb` device attached) | Keystore, `OpenDocument` CSV, `RecognizerIntent` voice, `POST_NOTIFICATIONS` implemented |
| **Web (Wasm)** | Yes | Yes (`wasmJsBrowserProductionWebpack`) | Shared `commonMain` compiled | Job C | Not launched in Chromium in this headless session | `WebWorkerDriver` (`sql.js`) + manual CSV/text fallbacks; native mic/push/AES-backup marked unsupported |
| **iOS** | Yes | No (disabled on Windows) | Not run | Job E (`macos-14`: `linkDebugFrameworkIosSimulatorArm64`) | Not simulator/device tested | Requires macOS + Xcode; Keychain/SFSpeechRecognizer/UNUserNotificationCenter stubs documented |
| **Ktor Server + PostgreSQL** | Yes | Yes (`:server:build`) | 3/3 passed (`:server:test` via H2 PG mode) | Job D (PostgreSQL 16 service container) | Ktor `testApplication` verified | Live PostgreSQL 16 runs in CI Job D (`POSTGRES_REQUIRED=true`) |
