package com.pocketpilot.domain.security

actual object BiometricAuthenticator {
    actual fun isBiometricAvailable(): Boolean = false

    actual suspend fun authenticate(promptTitle: String): BiometricResult =
        BiometricResult.Unavailable("Biometric prompt requires androidx.biometric on Android; use your PIN to unlock.")
}
