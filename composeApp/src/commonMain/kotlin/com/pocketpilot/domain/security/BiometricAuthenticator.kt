package com.pocketpilot.domain.security

sealed interface BiometricResult {
    data object Success : BiometricResult
    data object Cancelled : BiometricResult
    data class Failed(val reason: String) : BiometricResult
    data class Unavailable(val reason: String) : BiometricResult
}

expect object BiometricAuthenticator {
    fun isBiometricAvailable(): Boolean
    suspend fun authenticate(promptTitle: String): BiometricResult
}
