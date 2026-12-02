package com.pocketpilot.domain.voice

actual object SpeechRecognizer {
    actual fun isNativeSpeechSupported(): Boolean = false

    actual suspend fun recognizeOnce(): SpeechRecognitionResult =
        SpeechRecognitionResult.Unavailable(
            "Desktop JVM does not include a built-in microphone speech recognizer. Please use the manual text entry box below.",
        )
}
