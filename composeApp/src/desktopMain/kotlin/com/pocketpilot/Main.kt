package com.pocketpilot

import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.toPainter
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import java.awt.Dimension
import javax.imageio.ImageIO

fun main() = application {
    val windowIcon = remember {
        runCatching {
            val stream = Thread.currentThread().contextClassLoader?.getResourceAsStream("icon.png")
            stream?.use { ImageIO.read(it)?.toPainter() }
        }.getOrNull()
    }
    Window(
        onCloseRequest = ::exitApplication,
        title = "PocketPilot AI — Plan. Track. Grow.",
        icon = windowIcon,
        state = rememberWindowState(width = 1440.dp, height = 900.dp),
    ) {
        window.minimumSize = Dimension(960, 640)
        PocketPilotApp()
    }
}
