package com.pocketpilot.domain.security

actual object BiometricAuthenticator {
    actual fun isBiometricAvailable(): Boolean = false

    actual suspend fun authenticate(promptTitle: String): BiometricResult =
        BiometricResult.Unavailable("Biometric hardware authentication is not available on Desktop JVM; use your PIN.")
}
