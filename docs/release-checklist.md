# PocketPilot AI — Release Checklist

- [x] `LICENSE` (MIT) present and verified
- [x] `.gitignore` excludes `.env`, `*.env.local`, `local.properties`, `*.keystore`, `*.jks`, and build outputs
- [x] `server/.env.example` contains no real secrets
- [x] No hardcoded API keys or JWT secrets in client or server source files
- [x] `:composeApp:desktopTest` passes (48/48)
- [x] `:server:test` and `:server:build` pass (3/3)
- [x] `:composeApp:assembleDebug` and `:composeApp:assembleRelease` pass
- [x] `:composeApp:desktopJar` and `:composeApp:wasmJsBrowserProductionWebpack` pass
- [x] Release signing: Android release APK is unsigned (`isMinifyEnabled = false`); configure a release keystore before Play Store distribution.
- [ ] Push to GitHub and verify all 5 CI jobs (`.github/workflows/ci.yml`), including live PostgreSQL 16 and macOS iOS compilation.
