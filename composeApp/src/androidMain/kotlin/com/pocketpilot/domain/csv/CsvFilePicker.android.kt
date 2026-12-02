package com.pocketpilot.domain.csv

import kotlinx.coroutines.CompletableDeferred

object AndroidCsvPickerBridge {
    private var launcher: ((CompletableDeferred<PickedCsvFile?>) -> Unit)? = null

    fun register(trigger: (CompletableDeferred<PickedCsvFile?>) -> Unit) {
        launcher = trigger
    }

    suspend fun launch(): PickedCsvFile? {
        val trigger = launcher ?: return null
        val deferred = CompletableDeferred<PickedCsvFile?>()
        trigger(deferred)
        return deferred.await()
    }
}

actual object CsvFilePicker {
    actual suspend fun pickCsvFile(): PickedCsvFile? = AndroidCsvPickerBridge.launch()
}
