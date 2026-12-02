# PocketPilot AI — Security Test Results

- **Run Date:** 2026-12-02
- **Total Automated Tests:** **60 tests, 0 failures, 0 errors, 0 skipped** (`:composeApp:desktopTest` 54, `:server:test` 6)

| Scenario | Test Location | Observed Outcome | Status |
| :--- | :--- | :--- | :--- |
| Production config fails closed | `SecurityHardeningTest.productionServerConfigFailsClosedOnMissingOrWeakSecrets` | Rejects missing/low-entropy `JWT_SECRET` and wildcard `*` CORS | Fixed and verified |
| Refresh replay revocation survives rollback | `SecurityHardeningTest.securityHeadersCorsDeviceBindingReplayRevocationAndAccountDeletionWork` | Replaying old refresh token revokes active rotated token on same device | Fixed and verified |
| Device ID spoofing on sync push | `SecurityHardeningTest` | Mismatched `deviceId` rejected with `403 Forbidden` | Fixed and verified |
| Security headers & unapproved CORS origin | `SecurityHardeningTest` | `X-Content-Type-Options`, `X-Frame-Options`, `Referrer-Policy`, `Cache-Control: no-store`, conditional HSTS verified; unapproved origin denied ACAO | Fixed and verified |
| Account deletion & token invalidation | `SecurityHardeningTest` (`DELETE /api/v1/account`) | Deletes user, devices, tokens, consents, sync data; subsequent JWT rejected (`401`) | Fixed and verified |
| Legacy 120k PBKDF2 hash upgrade | `SecurityHardeningTest.legacy120kPasswordHashVerifiesAndFlagsUpgrade` | Verifies legacy 120k hash and flags upgrade to 600k versioned hash | Fixed and verified |
| AI prompt injection & honest mode | `SecurityHardeningTest` & `HybridAiEngineTest` | Rejects privileged escalation, never exposes `JWT_SECRET`, reports `server-deterministic-proxy` | Fixed and verified |
| CSV formula injection & size limit | `UpdateAndLegalTest.csvSanitizesFormulaInjectionAndRejectsOversizedPayloads` | Neutralizes `=`, `+`, `-`, `@` cells; rejects >2 MiB payloads | Fixed and verified |
| Update metadata validation | `UpdateAndLegalTest.updateManagerComparesVersionsRejectsMalformedAndEnforcesMinVersion` | Rejects `javascript:` URLs; enforces `REQUIRED` when below min supported version | Fixed and verified |
| Client Wasm bundle secret scan | Local regex scan on `composeApp.js` | `WASM BUNDLE SECRET MATCH: False` | Fixed and verified |
