package com.pocketpilot.domain.csv

data class PickedCsvFile(
    val fileName: String,
    val content: String,
)

expect object CsvFilePicker {
    suspend fun pickCsvFile(): PickedCsvFile?
}
