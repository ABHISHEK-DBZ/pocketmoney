package com.pocketpilot.domain.voice

actual object SpeechRecognizer {
    actual fun isNativeSpeechSupported(): Boolean = false

    actual suspend fun recognizeOnce(): SpeechRecognitionResult =
        SpeechRecognitionResult.Unavailable(
            "Browser Web Speech API is not enabled in this Wasm build. Please type your transaction below.",
        )
}
