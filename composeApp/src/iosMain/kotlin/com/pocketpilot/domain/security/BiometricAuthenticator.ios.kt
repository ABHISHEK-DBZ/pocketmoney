package com.pocketpilot.domain.security

actual object BiometricAuthenticator {
    actual fun isBiometricAvailable(): Boolean = false

    actual suspend fun authenticate(promptTitle: String): BiometricResult =
        BiometricResult.Unavailable("iOS LocalAuthentication requires macOS/Xcode build; use your PIN.")
}
