package com.pocketpilot

import android.net.Uri
import android.os.Bundle
import android.provider.OpenableColumns
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import com.pocketpilot.data.db.AndroidDatabaseContext
import com.pocketpilot.domain.csv.AndroidCsvPickerBridge
import com.pocketpilot.domain.csv.PickedCsvFile
import kotlinx.coroutines.CompletableDeferred

class MainActivity : ComponentActivity() {
    private var pendingCsvDeferred: CompletableDeferred<PickedCsvFile?>? = null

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
        AndroidCsvPickerBridge.register { deferred ->
            pendingCsvDeferred?.complete(null)
            pendingCsvDeferred = deferred
            openCsvLauncher.launch(arrayOf("text/csv", "text/comma-separated-values", "text/plain"))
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
}
