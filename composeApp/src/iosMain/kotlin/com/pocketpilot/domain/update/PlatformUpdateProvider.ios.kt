package com.pocketpilot.domain.update

actual object PlatformUpdateProvider {
    actual fun installedVersion(): String = UpdateManager.APP_VERSION

    actual fun channelLabel(): String = "Apple App Store"

    actual fun isStoreManagedUpdateSupported(): Boolean = true

    actual fun supportSummary(): String =
        "iOS updates are delivered through Apple App Store automatic updates and version comparison."
}
