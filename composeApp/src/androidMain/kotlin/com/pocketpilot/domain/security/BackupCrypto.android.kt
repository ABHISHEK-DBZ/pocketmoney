package com.pocketpilot.domain.security

import java.security.SecureRandom
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

actual object BackupCrypto {
    private const val ITERATIONS = 100_000
    private const val KEY_BITS = 256
    private const val GCM_TAG_BITS = 128

    actual fun isSupported(): Boolean = true

    actual fun encrypt(plaintextUtf8: String, passphrase: String): EncryptedPayload {
        val random = SecureRandom()
        val salt = ByteArray(16).also { random.nextBytes(it) }
        val iv = ByteArray(12).also { random.nextBytes(it) }

        val key = deriveKey(passphrase, salt)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
        val ciphertext = cipher.doFinal(plaintextUtf8.encodeToByteArray())

        val enc = Base64.getEncoder()
        return EncryptedPayload(
            saltBase64 = enc.encodeToString(salt),
            ivBase64 = enc.encodeToString(iv),
            ciphertextBase64 = enc.encodeToString(ciphertext),
        )
    }

    actual fun decrypt(payload: EncryptedPayload, passphrase: String): String {
        val dec = Base64.getDecoder()
        val salt = dec.decode(payload.saltBase64)
        val iv = dec.decode(payload.ivBase64)
        val ciphertext = dec.decode(payload.ciphertextBase64)

        val key = deriveKey(passphrase, salt)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
        return cipher.doFinal(ciphertext).decodeToString()
    }

    private fun deriveKey(passphrase: String, salt: ByteArray): SecretKeySpec {
        val spec = PBEKeySpec(passphrase.toCharArray(), salt, ITERATIONS, KEY_BITS)
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        val bytes = factory.generateSecret(spec).encoded
        return SecretKeySpec(bytes, "AES")
    }
}
