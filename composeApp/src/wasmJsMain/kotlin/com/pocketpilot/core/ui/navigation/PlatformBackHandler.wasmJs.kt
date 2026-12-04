package com.pocketpilot.core.ui.navigation

import androidx.compose.runtime.Composable

@Composable
actual fun PlatformBackHandler(
    enabled: Boolean,
    onBack: () -> Unit,
) {
    // Web handles back navigation via UI back button and Escape key.
}
