package com.pocketpilot.domain.security

enum class SecureStorageCapability(val label: String) {
    HARDWARE_BACKED("Hardware Keystore"),
    OS_PROTECTED("OS Protected Store"),
    UNSUPPORTED("Not Available on Target"),
}

data class SecureStorageStatus(
    val capability: SecureStorageCapability,
    val detail: String,
)

expect object SecureStorage {
    fun status(): SecureStorageStatus
    suspend fun putSecret(key: String, value: String): Boolean
    suspend fun getSecret(key: String): String?
    suspend fun deleteSecret(key: String)
}
