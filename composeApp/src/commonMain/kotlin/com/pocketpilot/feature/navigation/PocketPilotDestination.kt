package com.pocketpilot.feature.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.PieChart
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Science
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.ui.graphics.vector.ImageVector

enum class PocketPilotDestination(
    val label: String,
    val compactLabel: String,
    val icon: ImageVector,
    val isPrimaryBottomNav: Boolean,
    val plannedPhase: Int,
) {
    HOME("Overview", "Home", Icons.Outlined.Home, isPrimaryBottomNav = true, plannedPhase = 1),
    ACCOUNTS("Accounts", "Accounts", Icons.Outlined.AccountBalance, isPrimaryBottomNav = true, plannedPhase = 2),
    TRANSACTIONS("Transactions", "Activity", Icons.AutoMirrored.Outlined.ReceiptLong, isPrimaryBottomNav = true, plannedPhase = 2),
    ANALYTICS("Insights & Reports", "Insights", Icons.Outlined.BarChart, isPrimaryBottomNav = true, plannedPhase = 4),
    MORE("More", "More", Icons.Outlined.GridView, isPrimaryBottomNav = true, plannedPhase = 11),

    BUDGETS("Budgets", "Budgets", Icons.Outlined.PieChart, isPrimaryBottomNav = false, plannedPhase = 3),
    SAVINGS_GOALS("Savings Goals", "Goals", Icons.Outlined.Savings, isPrimaryBottomNav = false, plannedPhase = 4),
    BILLS("Bills & Subs", "Bills", Icons.Outlined.Schedule, isPrimaryBottomNav = false, plannedPhase = 6),
    AI_ASSISTANT("AI Assistant", "AI", Icons.Outlined.AutoAwesome, isPrimaryBottomNav = false, plannedPhase = 5),
    CSV_IMPORT("CSV Import", "Import", Icons.Outlined.UploadFile, isPrimaryBottomNav = false, plannedPhase = 3),
    VOICE_ENTRY("Voice Entry", "Voice", Icons.Outlined.Mic, isPrimaryBottomNav = false, plannedPhase = 6),
    SIMULATOR("What-If Simulator", "Simulator", Icons.Outlined.Science, isPrimaryBottomNav = false, plannedPhase = 5),
    WELLNESS("Wellness", "Wellness", Icons.Outlined.FavoriteBorder, isPrimaryBottomNav = false, plannedPhase = 4),
    BANK_CONNECTIONS("Bank Links", "Banks", Icons.Outlined.AccountBalanceWallet, isPrimaryBottomNav = false, plannedPhase = 8),
    NOTIFICATIONS("Notifications", "Alerts", Icons.Outlined.Notifications, isPrimaryBottomNav = false, plannedPhase = 11),
    SECURITY("Security & Privacy", "Security", Icons.Outlined.Security, isPrimaryBottomNav = false, plannedPhase = 7),
    SETTINGS("Settings", "Settings", Icons.Outlined.Settings, isPrimaryBottomNav = false, plannedPhase = 7),
}
