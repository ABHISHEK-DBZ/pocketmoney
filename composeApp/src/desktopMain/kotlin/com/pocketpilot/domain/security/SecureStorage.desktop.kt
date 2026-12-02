package com.pocketpilot.domain.security

actual object SecureStorage {
    actual fun status(): SecureStorageStatus = SecureStorageStatus(
        capability = SecureStorageCapability.UNSUPPORTED,
        detail = "Desktop JVM has no native DPAPI/Keychain binding in this build; backups use user-supplied passphrases instead of stored keys.",
    )

    actual suspend fun putSecret(key: String, value: String): Boolean = false
    actual suspend fun getSecret(key: String): String? = null
    actual suspend fun deleteSecret(key: String) {}
}
