package com.dragule.outbreakcommand

import androidx.compose.runtime.Composable
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.unit.Density
import com.dragule.outbreakcommand.game.GameController
import com.dragule.outbreakcommand.ui.App
import com.dragule.outbreakcommand.ui.Screen
import org.jetbrains.skia.EncodedImageFormat
import java.io.File
import kotlin.math.roundToInt
import kotlin.test.Test

/**
 * Renders every screen of the shared UI to PNG files, off-screen, on the desktop JVM.
 *
 * It only runs when the environment variable OUTBREAK_SCREENSHOT_DIR names an output directory, so
 * a normal test run is unaffected. CI uses it to produce the images in docs/screenshots and to
 * prove that every screen composes at desktop and phone sizes.
 */
class ScreenshotGenerator {
    private data class Device(val name: String, val widthDp: Int, val heightDp: Int, val density: Float)

    @Test
    fun renderEveryScreen() {
        val directory = System.getenv(OUTPUT_DIRECTORY_VARIABLE)?.takeIf { it.isNotBlank() } ?: return
        val output = File(directory).apply { mkdirs() }

        for (device in DEVICES) {
            val fresh = GameController()
            render(output, "${device.name}-1-help", device) { App(fresh, Screen.HOW_TO_PLAY) }
            render(output, "${device.name}-2-game-start", device) { App(fresh, Screen.GAME) }

            val played = playedGame()
            render(output, "${device.name}-3-game-week5", device) { App(played, Screen.GAME) }
            played.showRiskMap(true)
            render(output, "${device.name}-4-risk-map", device) { App(played, Screen.GAME) }
            played.showRiskMap(false)
            played.finish()
            render(output, "${device.name}-5-debrief", device) { App(played, Screen.DEBRIEF) }
            render(output, "${device.name}-6-science", device) { App(played, Screen.SCIENCE) }
        }
    }

    /** Three weeks of culling detected farms only, then two weeks with a 3 km ring. */
    private fun playedGame(): GameController = GameController().apply {
        repeat(3) { advanceWeek() }
        chooseRingRadius(3.0)
        repeat(2) { advanceWeek() }
    }

    @OptIn(ExperimentalComposeUiApi::class)
    private fun render(output: File, name: String, device: Device, content: @Composable () -> Unit) {
        val scene = ImageComposeScene(
            width = (device.widthDp * device.density).roundToInt(),
            height = (device.heightDp * device.density).roundToInt(),
            density = Density(device.density),
            content = content,
        )
        try {
            val data = scene.render().encodeToData(EncodedImageFormat.PNG) ?: error("could not encode $name as PNG")
            File(output, "$name.png").writeBytes(data.bytes)
        } finally {
            scene.close()
        }
    }

    private companion object {
        const val OUTPUT_DIRECTORY_VARIABLE = "OUTBREAK_SCREENSHOT_DIR"

        /** Window-sized and full-length variants, so that scrolling content can be checked as well. */
        val DEVICES = listOf(
            Device("desktop", widthDp = 1180, heightDp = 780, density = 1f),
            Device("desktop-full", widthDp = 1180, heightDp = 1900, density = 1f),
            Device("phone", widthDp = 412, heightDp = 915, density = 2f),
            Device("phone-full", widthDp = 412, heightDp = 2700, density = 2f),
            Device("phone-small", widthDp = 360, heightDp = 740, density = 2f),
        )
    }
}
