# PocketPilot AI — Incident Response & Release Update Procedure

## Incident Response (`incident-response.md` & `release-update-procedure.md`)
1. **Detection & Containment:** Correlate error responses via `correlationId` returned by `StatusPages`. Revoke compromised device sessions via `DELETE /api/v1/devices/{deviceId}` or rotate `JWT_SECRET` in the deployment secrets manager.
2. **Credential Rotation:** Immediately revoke/rotate exposed `JWT_SECRET`, `DATABASE_PASSWORD`, or `AI_PROVIDER_API_KEY`; never commit secrets to Git.
3. **CERT-In / DPDP Notification:** Operator must evaluate reporting obligations (including CERT-In 6-hour reporting window and DPDP breach notice rules once operative) with legal counsel.

## Controlled Release Procedure
1. Complete `OperatorConfig` owner fields and verify `ReleaseReadinessChecker.evaluate()` passes.
2. Run all 7 Gradle verification targets + live PostgreSQL CI (`ci.yml`).
3. Create a signed/annotated Git tag (`vX.Y.Z`) to trigger `.github/workflows/release.yml` (separate from `ci.yml`).
4. Verify generated artifacts, sign Android Release APK / Windows MSIX outside the repository, and publish store/update metadata only after explicit maintainer approval.
