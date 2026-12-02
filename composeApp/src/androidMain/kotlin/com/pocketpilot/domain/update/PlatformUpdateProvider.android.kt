package com.pocketpilot.domain.update

import android.os.Build
import com.pocketpilot.data.db.AndroidDatabaseContext

actual object PlatformUpdateProvider {
    actual fun installedVersion(): String = UpdateManager.APP_VERSION

    actual fun channelLabel(): String =
        if (isStoreManagedUpdateSupported()) "Google Play In-App Updates" else "Sideloaded / Direct APK"

    actual fun isStoreManagedUpdateSupported(): Boolean {
        val ctx = runCatching { AndroidDatabaseContext.requireContext() }.getOrNull() ?: return false
        val installer = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                ctx.packageManager.getInstallSourceInfo(ctx.packageName).installingPackageName
            } else {
                @Suppress("DEPRECATION")
                ctx.packageManager.getInstallerPackageName(ctx.packageName)
            }
        }.getOrNull()
        return installer == "com.android.vending"
    }

    actual fun supportSummary(): String =
        if (isStoreManagedUpdateSupported()) {
            "Installed via Google Play Store. Flexible & Immediate Play In-App Updates supported."
        } else {
            "Installed outside Google Play (sideloaded/debug APK); Play In-App Updates unavailable."
        }
}
