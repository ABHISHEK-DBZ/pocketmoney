package com.pocketpilot.domain.voice

import kotlinx.coroutines.CompletableDeferred

object AndroidSpeechBridge {
    private var launcher: ((CompletableDeferred<SpeechRecognitionResult>) -> Unit)? = null

    fun register(trigger: (CompletableDeferred<SpeechRecognitionResult>) -> Unit) {
        launcher = trigger
    }

    suspend fun launch(): SpeechRecognitionResult {
        val trigger = launcher ?: return SpeechRecognitionResult.Unavailable("Android speech bridge not initialized.")
        val deferred = CompletableDeferred<SpeechRecognitionResult>()
        trigger(deferred)
        return deferred.await()
    }
}

actual object SpeechRecognizer {
    actual fun isNativeSpeechSupported(): Boolean = true
    actual suspend fun recognizeOnce(): SpeechRecognitionResult = AndroidSpeechBridge.launch()
}
