# PocketPilot AI — Settings, Privacy & Legal Centre Architecture

## 12-Section Settings Architecture (`SettingsScreen.kt`)
1. **My Profile** (optional display name, local-only vs cloud status)
2. **Preferences** (currency, first day of week, date format, emergency reserve months)
3. **Appearance & Accessibility** (Dark/Light theme, `PocketToggle`, Reduce Motion, optional `AmbientMode`: Off, Calm Ambient, Snow Globe, Study/Focus)
4. **Notifications** (alert toggle, lead days, deep link to `NotificationCentreScreen`)
5. **Privacy Centre** (Data Inventory, formula-safe CSV export, local wipe vs cloud `DELETE /api/v1/account`)
6–9. **Security, AI, Sync & Backups** (links to `SecurityPrivacyScreen`, `BankConnectionsScreen`, `AiAssistantScreen`)
10–11. **Legal Centre & Support** (13 in-app legal documents + `ReleaseReadinessChecker` for unresolved owner placeholders)
12. **About & Updates** (`UpdateManager` + `PlatformUpdateProvider`)

All preferences persist locally in SQLDelight `UserProfileSettings` (schema v6, `5.sqm`).
