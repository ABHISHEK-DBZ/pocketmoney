package com.pocketpilot.domain.voice

actual object SpeechRecognizer {
    actual fun isNativeSpeechSupported(): Boolean = false

    actual suspend fun recognizeOnce(): SpeechRecognitionResult =
        SpeechRecognitionResult.Unavailable(
            "iOS speech recognition requires macOS/Xcode SFSpeechRecognizer setup. Please use manual text entry.",
        )
}
