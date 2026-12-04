package com.pocketpilot

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.OpenableColumns
import android.speech.RecognizerIntent
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import com.pocketpilot.data.db.AndroidDatabaseContext
import com.pocketpilot.domain.csv.AndroidCsvPickerBridge
import com.pocketpilot.domain.csv.PickedCsvFile
import com.pocketpilot.domain.security.AndroidBiometricBridge
import com.pocketpilot.domain.voice.AndroidSpeechBridge
import com.pocketpilot.domain.voice.SpeechRecognitionResult
import kotlinx.coroutines.CompletableDeferred

class MainActivity : FragmentActivity() {
    private var pendingCsvDeferred: CompletableDeferred<PickedCsvFile?>? = null
    private var pendingSpeechDeferred: CompletableDeferred<SpeechRecognitionResult>? = null

    private val requestMicPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        val deferred = pendingSpeechDeferred
        if (!granted) {
            pendingSpeechDeferred = null
            deferred?.complete(
                SpeechRecognitionResult.PermissionDenied(
                    "Microphone permission was denied. You can still enter transactions manually.",
                ),
            )
        } else if (deferred != null) {
            launchSpeechIntent(deferred)
        }
    }

    private val speechIntentLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        val deferred = pendingSpeechDeferred
        pendingSpeechDeferred = null
        if (deferred == null) return@registerForActivityResult
        if (result.resultCode == RESULT_OK) {
            val matches = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            val transcript = matches?.firstOrNull()?.trim().orEmpty()
            if (transcript.isNotEmpty()) {
                deferred.complete(SpeechRecognitionResult.Success(transcript))
            } else {
                deferred.complete(SpeechRecognitionResult.Error("No speech recognized. Please try again or type manually."))
            }
        } else {
            deferred.complete(SpeechRecognitionResult.Cancelled)
        }
    }

    private val requestNotificationsPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { /* handled when scheduling reminders */ }

    private val openCsvLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri: Uri? ->
        val deferred = pendingCsvDeferred
        pendingCsvDeferred = null
        if (uri == null || deferred == null) {
            deferred?.complete(null)
            return@registerForActivityResult
        }
        val picked = runCatching {
            val fileName = resolveFileName(uri) ?: "statement.csv"
            val text = contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            if (text != null) PickedCsvFile(fileName, text) else null
        }.getOrNull()
        deferred.complete(picked)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        AndroidDatabaseContext.init(applicationContext)
        AndroidBiometricBridge.register(this)
        AndroidCsvPickerBridge.register { deferred ->
            pendingCsvDeferred?.complete(null)
            pendingCsvDeferred = deferred
            openCsvLauncher.launch(arrayOf("text/csv", "text/comma-separated-values", "text/plain"))
        }
        AndroidSpeechBridge.register { deferred ->
            pendingSpeechDeferred?.complete(SpeechRecognitionResult.Cancelled)
            pendingSpeechDeferred = deferred
            val hasPermission = ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) ==
                PackageManager.PERMISSION_GRANTED
            if (hasPermission) {
                launchSpeechIntent(deferred)
            } else {
                requestMicPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            }
        }
        if (Build.VERSION.SDK_INT >= 33) {
            val hasNotifPerm = ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED
            if (!hasNotifPerm) {
                requestNotificationsPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
        enableEdgeToEdge()
        setContent {
            PocketPilotApp()
        }
    }

    private fun resolveFileName(uri: Uri): String? {
        contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0) return cursor.getString(idx)
            }
        }
        return uri.lastPathSegment
    }

    private fun launchSpeechIntent(deferred: CompletableDeferred<SpeechRecognitionResult>) {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak a transaction (e.g. Spent 250 rupees on food today)")
        }
        if (intent.resolveActivity(packageManager) == null) {
            pendingSpeechDeferred = null
            deferred.complete(
                SpeechRecognitionResult.Unavailable("No speech recognition service installed on this device."),
            )
            return
        }
        speechIntentLauncher.launch(intent)
    }
}
