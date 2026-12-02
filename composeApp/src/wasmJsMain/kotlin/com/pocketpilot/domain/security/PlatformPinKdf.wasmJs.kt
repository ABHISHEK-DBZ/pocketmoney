package com.pocketpilot.domain.security

actual object PlatformPinKdf {
    actual fun algorithmLabel(): String = "Iterated Salted SHA-256 (10,000 rounds)"
    actual fun deriveHashHex(pin: String, saltHex: String): String {
        var digest = PinHasher.sha256Hex("$saltHex:$pin")
        repeat(9_999) { digest = PinHasher.sha256Hex("$saltHex:$digest") }
        return digest
    }
}
