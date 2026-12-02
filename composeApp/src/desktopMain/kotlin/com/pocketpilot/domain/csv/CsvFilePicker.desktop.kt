package com.pocketpilot.domain.csv

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.awt.FileDialog
import java.awt.Frame
import java.io.File

actual object CsvFilePicker {
    actual suspend fun pickCsvFile(): PickedCsvFile? = withContext(Dispatchers.IO) {
        val dialog = FileDialog(null as Frame?, "Select CSV Bank Statement", FileDialog.LOAD).apply {
            setFilenameFilter { _, name -> name.endsWith(".csv", ignoreCase = true) }
            isVisible = true
        }
        val fileName = dialog.file ?: return@withContext null
        val dir = dialog.directory ?: return@withContext null
        val file = File(dir, fileName)
        if (!file.exists()) return@withContext null
        PickedCsvFile(
            fileName = file.name,
            content = file.readText(),
        )
    }
}
