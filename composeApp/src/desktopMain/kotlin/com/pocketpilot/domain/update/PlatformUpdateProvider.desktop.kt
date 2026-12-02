package com.pocketpilot.domain.update

actual object PlatformUpdateProvider {
    actual fun installedVersion(): String = UpdateManager.APP_VERSION

    actual fun channelLabel(): String {
        val os = System.getProperty("os.name").orEmpty().lowercase()
        return when {
            os.contains("win") -> "Windows MSIX / App Installer Channel"
            os.contains("mac") -> "macOS DMG / Homebrew Channel"
            else -> "Linux AppImage / Tarball Channel"
        }
    }

    actual fun isStoreManagedUpdateSupported(): Boolean = false

    actual fun supportSummary(): String =
        "${channelLabel()}: checks signed release metadata via HTTPS; OS installer handles verification without executing unsigned scripts."
}
