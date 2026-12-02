# PocketPilot AI — Automatic Update Architecture

## Overview
Updates are coordinated by `UpdateManager` (`composeApp/src/commonMain/.../UpdateManager.kt`) and platform-specific `PlatformUpdateProvider` implementations, consuming signed/HTTPS `UpdateMetadata` (`/api/v1/updates/latest`).

## Platform Channels
- **Android:** `PlatformUpdateProvider.android.kt` checks installer package (`com.android.vending`). Play-installed builds are eligible for Google Play In-App Updates (Flexible & Immediate). Sideloaded/debug APKs report `Sideloaded / Direct APK` honestly and never bypass Play signing.
- **iOS:** `PlatformUpdateProvider.ios.kt` compares `APP_VERSION` with App Store metadata and links to the App Store listing.
- **WebAssembly (`wasmJs`):** `sw.js` caches versioned core assets (`pocketpilot-wasm-v0.1.0`), cleans stale caches on activation, and supports controlled `SKIP_WAITING` reload when running in an HTTPS secure context.
- **Desktop (Windows/macOS/Linux):** Windows packaging provides `packaging/windows/PocketPilotAI.appinstaller` (MSIX template requiring owner-signed certificate & HTTPS domain). Linux/macOS use separate release channels.

## Security Guardrails
- Only `https://` (or `http://localhost` for local testing) URLs are accepted in `UpdateMetadata`.
- Zero arbitrary code, APK, or script downloading/execution.
- Remote configuration (`RemoteConfigState`) is strictly non-executable.
