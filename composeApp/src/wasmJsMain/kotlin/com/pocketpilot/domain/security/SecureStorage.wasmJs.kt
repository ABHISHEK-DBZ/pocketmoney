package com.pocketpilot.domain.security

actual object SecureStorage {
    actual fun status(): SecureStorageStatus = SecureStorageStatus(
        capability = SecureStorageCapability.UNSUPPORTED,
        detail = "Browser WebAssembly does not expose a hardware-backed keystore; passphrase-based operations only.",
    )

    actual suspend fun putSecret(key: String, value: String): Boolean = false
    actual suspend fun getSecret(key: String): String? = null
    actual suspend fun deleteSecret(key: String) {}
}
