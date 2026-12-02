package com.pocketpilot.domain.security

actual object BiometricAuthenticator {
    actual fun isBiometricAvailable(): Boolean = false

    actual suspend fun authenticate(promptTitle: String): BiometricResult =
        BiometricResult.Unavailable("Biometric authentication is not enabled in Web Wasm; use your PIN.")
}
