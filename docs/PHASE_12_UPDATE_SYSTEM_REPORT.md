# PocketPilot AI — Phase 12 Automatic Update System Report

## Summary (`release/automatic-updates`)
- **Central Coordinator (`UpdateManager.kt`):** Semantic version comparison, `OPTIONAL`/`RECOMMENDED`/`REQUIRED` severity based on `minimumSupportedVersion`, strict `https://` metadata URL validation, and `RemoteConfigState` non-executable config model.
- **Android (`PlatformUpdateProvider.android.kt`):** Detects `com.android.vending` installer source so Google Play In-App Updates are distinguished from sideloaded/debug APKs.
- **iOS (`PlatformUpdateProvider.ios.kt`):** App Store version comparison channel (requires macOS/Xcode & App Store listing).
- **Web Wasm (`PlatformUpdateProvider.wasmJs.kt`, `sw.js`):** Versioned Service Worker cache (`pocketpilot-wasm-v0.1.0`) with stale-cache cleanup on activation and `SKIP_WAITING` controlled reload.
- **Desktop (`PlatformUpdateProvider.desktop.kt`, `packaging/windows/PocketPilotAI.appinstaller`):** Windows MSIX / App Installer manifest template with owner domain/publisher placeholders (no signing keys committed) and separate Linux/macOS channels.
- **Controlled Release CI (`.github/workflows/release.yml`):** Tag-triggered (`v*`), least-privilege (`contents: read`), builds verified candidate artifacts without auto-publishing to stores.
