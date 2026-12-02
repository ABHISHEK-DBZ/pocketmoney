package com.pocketpilot

import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState

fun main() = application {
    Window(
        onCloseRequest = ::exitApplication,
        title = "PocketPilot AI — Personal Finance OS",
        state = rememberWindowState(width = 1280.dp, height = 820.dp),
    ) {
        PocketPilotApp()
    }
}
