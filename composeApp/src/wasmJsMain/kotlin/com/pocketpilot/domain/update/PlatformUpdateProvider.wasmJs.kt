package com.pocketpilot.domain.update

private fun hasWebServiceWorker(): Boolean =
    js("""typeof window !== 'undefined' && window.isSecureContext === true && 'serviceWorker' in navigator""")

actual object PlatformUpdateProvider {
    actual fun installedVersion(): String = UpdateManager.APP_VERSION

    actual fun channelLabel(): String = "WebAssembly Service Worker Bundle"

    actual fun isStoreManagedUpdateSupported(): Boolean = hasWebServiceWorker()

    actual fun supportSummary(): String =
        if (hasWebServiceWorker()) {
            "HTTPS Service Worker supported: atomic bundle updates activate safely on controlled reload."
        } else {
            "Running in local/non-HTTPS context without active Service Worker; reload page to update."
        }
}
