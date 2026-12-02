package com.pocketpilot.domain.security

actual object BackupCrypto {
    actual fun isSupported(): Boolean = false
    actual fun encrypt(plaintextUtf8: String, passphrase: String, iterations: Int): EncryptedPayload =
        throw UnsupportedOperationException("Encrypted backup on Web Wasm requires Web Crypto API integration.")
    actual fun decrypt(payload: EncryptedPayload, passphrase: String, iterations: Int): String =
        throw UnsupportedOperationException("Encrypted backup on Web Wasm requires Web Crypto API integration.")
}
