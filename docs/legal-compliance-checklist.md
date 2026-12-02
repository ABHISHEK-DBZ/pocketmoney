# PocketPilot AI — Legal Compliance & App Store Checklist

> **Honest Status:** Legal documents are drafted in `LegalDocumentRegistry.kt` and public routes are served by `:server`, **pending owner entity details and qualified legal counsel review**.

## India Regulatory Review
- **DPDP Act, 2023 & DPDP Rules, 2025:** Purpose-specific, independently revocable consents (`Cloud Sync`, `Cloud AI`, `Notifications`), data inventory, erasure workflows (`deleteAllUserData` + `DELETE /api/v1/account`), and Grievance Redressal placeholder. PocketPilot AI does **not** claim to be a registered Consent Manager.
- **IT Act & SPDI Rules, 2011:** Reasonable security practices documented (`PBKDF2-HMAC-SHA256` 600k server hashing, AES-GCM backups, TLS in prod); SQLite at-rest boundary explicitly disclosed.
- **CERT-In (2022 Directions):** Incident response procedure documented in `docs/incident-response.md`; operator deployment must configure NTP time sync and 180-day log retention on host infrastructure.
- **RBI Boundaries:** PocketPilot AI is **not** a bank, NBFC, Payment Aggregator, Account Aggregator, or licensed FIU. Mock bank data is labeled `DEMO DATA`; AA is boundary-only.

## Store Readiness (`ReleaseReadinessChecker`)
- **Blocked until owner fills `OperatorConfig`:** Legal operator name, entity type, address, support/privacy/grievance/security emails, website, Privacy URL, Terms URL, and `/delete-account` URL.
- **Google Play / Apple App Store:** In-app local deletion + authenticated `DELETE /api/v1/account` + public `/delete-account` route implemented; store URLs and declarations require owner domain deployment.
