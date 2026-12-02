# PocketPilot AI — Release & Update Procedure

1. Verify `OperatorConfig` contains no `[OWNER_*_REQUIRED]` placeholders (`ReleaseReadinessChecker.evaluate()` returns `isReadyForPublicRelease = true`).
2. Run the full multi-platform verification suite (`:composeApp:desktopTest`, `:server:test`, `:server:build`, `:composeApp:assembleDebug`, `:composeApp:assembleRelease`, `:composeApp:desktopJar`, `:composeApp:wasmJsBrowserProductionWebpack`).
3. Ensure `sw.js` `CACHE_VERSION` and `UpdateManager.APP_VERSION` match the release tag.
4. Tag the release (`git tag -a vX.Y.Z -m "Release vX.Y.Z"`) and push only after explicit maintainer approval to trigger `.github/workflows/release.yml`.
5. Sign Android Release APK and Windows MSIX outside Git using protected CI/owner signing secrets, then publish store updates and `/api/v1/updates/latest` metadata atomically.
