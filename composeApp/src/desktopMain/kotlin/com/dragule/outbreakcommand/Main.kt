package com.dragule.outbreakcommand

import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import com.dragule.outbreakcommand.ui.App

/** Desktop (JVM) entry point: the only desktop-specific Kotlin in the project. */
fun main() = application {
    Window(
        onCloseRequest = ::exitApplication,
        title = "Outbreak Command",
        state = rememberWindowState(width = 1180.dp, height = 780.dp),
    ) {
        App()
    }
}
