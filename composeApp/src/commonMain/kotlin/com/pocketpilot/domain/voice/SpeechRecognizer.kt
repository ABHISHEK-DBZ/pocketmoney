package com.pocketpilot.domain.voice

sealed interface SpeechRecognitionResult {
    data class Success(val transcript: String) : SpeechRecognitionResult
    data class PermissionDenied(val reason: String) : SpeechRecognitionResult
    data class Unavailable(val reason: String) : SpeechRecognitionResult
    data class Error(val message: String) : SpeechRecognitionResult
    data object Cancelled : SpeechRecognitionResult
}

expect object SpeechRecognizer {
    fun isNativeSpeechSupported(): Boolean
    suspend fun recognizeOnce(): SpeechRecognitionResult
}
