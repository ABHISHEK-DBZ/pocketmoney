package com.pocketpilot.domain.security

import androidx.biometric.BiometricManager
import androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_STRONG
import androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_WEAK
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.lang.ref.WeakReference

internal object AndroidBiometricBridge {
    private var activityRef: WeakReference<FragmentActivity>? = null

    fun register(activity: FragmentActivity) {
        activityRef = WeakReference(activity)
    }

    fun isAvailable(): Boolean {
        val activity = activityRef?.get() ?: return false
        val manager = BiometricManager.from(activity)
        val result = manager.canAuthenticate(BIOMETRIC_STRONG or BIOMETRIC_WEAK)
        return result == BiometricManager.BIOMETRIC_SUCCESS
    }

    suspend fun authenticate(promptTitle: String): BiometricResult {
        val activity = activityRef?.get()
            ?: return BiometricResult.Unavailable("Biometric prompt requires an active screen.")

        val manager = BiometricManager.from(activity)
        val canAuth = manager.canAuthenticate(BIOMETRIC_STRONG or BIOMETRIC_WEAK)
        if (canAuth != BiometricManager.BIOMETRIC_SUCCESS) {
            val reason = when (canAuth) {
                BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED ->
                    "No fingerprint or face biometric enrolled in device settings."
                BiometricManager.BIOMETRIC_ERROR_NO_HARDWARE ->
                    "This device does not have biometric hardware."
                BiometricManager.BIOMETRIC_ERROR_HW_UNAVAILABLE ->
                    "Biometric hardware is currently unavailable."
                else -> "Biometric authentication is unavailable; use your PIN."
            }
            return BiometricResult.Unavailable(reason)
        }

        val deferred = CompletableDeferred<BiometricResult>()
        withContext(Dispatchers.Main) {
            val executor = ContextCompat.getMainExecutor(activity)
            val prompt = BiometricPrompt(
                activity,
                executor,
                object : BiometricPrompt.AuthenticationCallback() {
                    override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                        if (!deferred.isCompleted) deferred.complete(BiometricResult.Success)
                    }

                    override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                        if (deferred.isCompleted) return
                        val mapped = when (errorCode) {
                            BiometricPrompt.ERROR_USER_CANCELED,
                            BiometricPrompt.ERROR_NEGATIVE_BUTTON,
                            BiometricPrompt.ERROR_CANCELED -> BiometricResult.Cancelled
                            else -> BiometricResult.Failed(errString.toString().ifBlank { "Biometric authentication failed." })
                        }
                        deferred.complete(mapped)
                    }

                    override fun onAuthenticationFailed() {
                        // BiometricPrompt handles retries natively; only complete on terminal error/success.
                    }
                },
            )

            val promptInfo = BiometricPrompt.PromptInfo.Builder()
                .setTitle(promptTitle)
                .setSubtitle("Verify your identity to access PocketPilot AI")
                .setNegativeButtonText("Use PIN")
                .setAllowedAuthenticators(BIOMETRIC_STRONG or BIOMETRIC_WEAK)
                .build()

            prompt.authenticate(promptInfo)
        }
        return deferred.await()
    }
}

actual object BiometricAuthenticator {
    actual fun isBiometricAvailable(): Boolean = AndroidBiometricBridge.isAvailable()

    actual suspend fun authenticate(promptTitle: String): BiometricResult =
        AndroidBiometricBridge.authenticate(promptTitle)
}
