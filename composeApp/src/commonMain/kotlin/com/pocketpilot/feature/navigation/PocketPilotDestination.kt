package com.pocketpilot.feature.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Mic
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
    val icon: ImageVector,
    val isPrimaryBottomNav: Boolean,
    val plannedPhase: Int,
) {
    HOME("Home", Icons.Outlined.Home, isPrimaryBottomNav = true, plannedPhase = 1),
    TRANSACTIONS("Transactions", Icons.AutoMirrored.Outlined.ReceiptLong, isPrimaryBottomNav = true, plannedPhase = 2),
    BUDGETS("Budgets", Icons.Outlined.PieChart, isPrimaryBottomNav = true, plannedPhase = 3),
    AI_ASSISTANT("AI Assistant", Icons.Outlined.AutoAwesome, isPrimaryBottomNav = true, plannedPhase = 5),
    ANALYTICS("Analytics", Icons.Outlined.BarChart, isPrimaryBottomNav = true, plannedPhase = 4),

    ACCOUNTS("Accounts", Icons.Outlined.AccountBalance, isPrimaryBottomNav = false, plannedPhase = 2),
    BANK_CONNECTIONS("Bank Links", Icons.Outlined.AccountBalanceWallet, isPrimaryBottomNav = false, plannedPhase = 8),
    CSV_IMPORT("CSV Import", Icons.Outlined.UploadFile, isPrimaryBottomNav = false, plannedPhase = 3),
    SAVINGS_GOALS("Savings Goals", Icons.Outlined.Savings, isPrimaryBottomNav = false, plannedPhase = 4),
    WELLNESS("Wellness", Icons.Outlined.FavoriteBorder, isPrimaryBottomNav = false, plannedPhase = 4),
    VOICE_ENTRY("Voice Entry", Icons.Outlined.Mic, isPrimaryBottomNav = false, plannedPhase = 6),
    BILLS("Bills & Subs", Icons.Outlined.Schedule, isPrimaryBottomNav = false, plannedPhase = 6),
    SIMULATOR("Simulator", Icons.Outlined.Science, isPrimaryBottomNav = false, plannedPhase = 5),
    SECURITY("Security", Icons.Outlined.Security, isPrimaryBottomNav = false, plannedPhase = 7),
    SETTINGS("Settings", Icons.Outlined.Settings, isPrimaryBottomNav = false, plannedPhase = 7),
}
