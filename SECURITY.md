# Security Policy

## Supported Versions
| Version | Status |
| :--- | :--- |
| `0.1.0` (main) | Active development |

## Implemented Security Controls & Known Boundaries
- **Credential & Token Isolation:** Auth/sync tokens use platform `SecureStorage` abstractions rather than plaintext config files.
- **Encrypted Portable Backups:** `EncryptedBackupEngine` encrypts user-initiated backup exports.
- **AI Privacy Controls:** Layer 1 deterministic AI runs offline with zero network egress. Layer 2 cloud AI requires explicit `AIConsent`, uses `ReadOnlyFinancialTools`, and redacts sensitive identifiers via `SensitiveDataRedactor`.
- **Known Boundary (SQLite at Rest):** The local SQLDelight SQLite database file is **not** full-database encrypted (SQLCipher is not bundled in `0.1.0`). Physical/OS-level access to the local database file exposes stored ledger rows.
- **Known Boundary (Bank Integration):** `AccountAggregatorBoundaryProvider` is an architectural boundary only; live RBI Account Aggregator connectivity is not active.

For full details, see [docs/security.md](docs/security.md) and [docs/privacy.md](docs/privacy.md).

## Reporting a Vulnerability
Please **do not** open a public GitHub issue for security vulnerabilities.
Instead, report security issues privately to the repository maintainer with:
1. Affected module/file and version (`0.1.0`)
2. Reproduction steps or proof of concept
3. Potential impact and suggested mitigation (if known)
