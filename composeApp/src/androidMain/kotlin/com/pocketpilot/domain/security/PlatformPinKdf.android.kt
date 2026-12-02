package com.pocketpilot.domain.security

import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

actual object PlatformPinKdf {
    private const val ITERATIONS = 120_000
    private const val KEY_BITS = 256

    actual fun algorithmLabel(): String = "PBKDF2WithHmacSHA256 ($ITERATIONS iterations)"

    actual fun deriveHashHex(pin: String, saltHex: String): String {
        val spec = PBEKeySpec(pin.toCharArray(), saltHex.encodeToByteArray(), ITERATIONS, KEY_BITS)
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        val bytes = factory.generateSecret(spec).encoded
        return bytes.joinToString("") { b ->
            ((b.toInt() and 0xFF) + 0x100).toString(16).substring(1)
        }
    }
}
