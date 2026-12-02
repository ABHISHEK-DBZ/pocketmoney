package com.pocketpilot.domain.security

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import com.pocketpilot.data.db.AndroidDatabaseContext
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

actual object SecureStorage {
    private const val KEY_ALIAS = "pocketpilot_master_wrap_key"
    private const val PREFS_NAME = "pocketpilot_secure_prefs"

    actual fun status(): SecureStorageStatus = SecureStorageStatus(
        capability = SecureStorageCapability.HARDWARE_BACKED,
        detail = "Android Keystore AES-256-GCM wrapped preferences.",
    )

    actual suspend fun putSecret(key: String, value: String): Boolean = runCatching {
        val ctx = AndroidDatabaseContext.requireContext()
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
        val iv = cipher.iv
        val ct = cipher.doFinal(value.encodeToByteArray())
        val combined = Base64.encodeToString(iv + ct, Base64.NO_WRAP)
        ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit().putString(key, combined).apply()
        true
    }.getOrDefault(false)

    actual suspend fun getSecret(key: String): String? = runCatching {
        val ctx = AndroidDatabaseContext.requireContext()
        val raw = ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).getString(key, null) ?: return null
        val bytes = Base64.decode(raw, Base64.NO_WRAP)
        val iv = bytes.copyOfRange(0, 12)
        val ct = bytes.copyOfRange(12, bytes.size)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), GCMParameterSpec(128, iv))
        cipher.doFinal(ct).decodeToString()
    }.getOrNull()

    actual suspend fun deleteSecret(key: String) {
        runCatching {
            val ctx = AndroidDatabaseContext.requireContext()
            ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit().remove(key).apply()
        }
    }

    private fun getOrCreateKey(): SecretKey {
        val ks = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (ks.getKey(KEY_ALIAS, null) as? SecretKey)?.let { return it }
        val gen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        gen.init(
            KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build(),
        )
        return gen.generateKey()
    }
}
