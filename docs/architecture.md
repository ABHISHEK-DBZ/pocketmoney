# PocketPilot AI — Architecture Overview

## Multiplatform Targets
- **Android** (`androidTarget`, JVM 17, `minSdk = 26`, `compileSdk = 35`)
- **Desktop** (`jvm("desktop")`)
- **Web** (`wasmJs` browser executable)
- **iOS** (`iosX64`, `iosArm64`, `iosSimulatorArm64` static framework `ComposeApp`; compiled on macOS/Xcode)

## Phase 1 Packages
- `com.pocketpilot.core.money` — `Money` and `CurrencyCode` exact integer minor-unit arithmetic.
- `com.pocketpilot.core.ui.theme` — Midnight Navy / Deep Blue / Emerald Green Light & Dark themes, spacing, typography, and shapes.
- `com.pocketpilot.core.ui.components` — Reusable cards, buttons, text fields, dialogs, empty/loading/error states.
- `com.pocketpilot.core.ui.charts` — Custom Canvas `CashFlowBarChart`, `ExpenseDonutChart`, and `GoalProgressBar`.
- `com.pocketpilot.feature.navigation` — Adaptive navigation destinations (Mobile bottom bar + drawer; Desktop/Web collapsible sidebar).
- `com.pocketpilot.feature.dashboard` — Module A Dashboard (`DashboardViewModel`, `DashboardUiState`, `DashboardScreen`).
