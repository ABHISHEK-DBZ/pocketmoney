package com.pocketpilot.domain.csv

import kotlinx.browser.document
import kotlinx.coroutines.suspendCancellableCoroutine
import org.w3c.dom.HTMLInputElement
import org.w3c.files.FileReader
import org.w3c.files.get
import kotlin.coroutines.resume

actual object CsvFilePicker {
    actual suspend fun pickCsvFile(): PickedCsvFile? = suspendCancellableCoroutine { cont ->
        val input = document.createElement("input") as HTMLInputElement
        input.type = "file"
        input.accept = ".csv,text/csv"
        input.onchange = {
            val file = input.files?.get(0)
            if (file == null) {
                if (cont.isActive) cont.resume(null)
            } else {
                val reader = FileReader()
                reader.onload = {
                    val text = reader.result?.toString()
                    if (cont.isActive) {
                        cont.resume(if (text != null) PickedCsvFile(file.name, text) else null)
                    }
                }
                reader.onerror = {
                    if (cont.isActive) cont.resume(null)
                }
                reader.readAsText(file)
            }
        }
        input.click()
    }
}
