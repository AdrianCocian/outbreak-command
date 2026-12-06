package com.dragule.outbreakcommand

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.awt.ComposeWindow
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.WindowPosition
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import com.dragule.outbreakcommand.game.GameController
import com.dragule.outbreakcommand.sim.Policy
import com.dragule.outbreakcommand.ui.App
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.awt.MouseInfo
import java.awt.Point
import java.awt.Robot
import java.awt.event.InputEvent
import java.io.File
import javax.swing.SwingUtilities
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.test.Test

/**
 * Plays a scripted demo of the shared UI in a real desktop window, with the real mouse, for the
 * screencast. The window is 1180 x 780 dp, undecorated, at the top-left corner of the screen;
 * the screencast workflow records that part of the screen with ffmpeg while this runs.
 *
 * It writes the time of every caption to desktop-captions.tsv in the directory named by the
 * environment variable OUTBREAK_DEMO_DIR, and only runs when that variable is set.
 */
class DesktopDemo {
    @Test
    fun playDemo() {
        val directory = System.getenv(OUTPUT_DIRECTORY_VARIABLE)?.takeIf { it.isNotBlank() } ?: return
        System.setProperty("java.awt.headless", "false")
        val output = File(directory).apply { mkdirs() }
        val controller = GameController()
        val captions = mutableListOf<String>()
        var failure: Throwable? = null

        application(exitProcessOnExit = false) {
            Window(
                onCloseRequest = ::exitApplication,
                title = "Outbreak Command",
                undecorated = true,
                resizable = false,
                state = rememberWindowState(
                    position = WindowPosition(0.dp, 0.dp),
                    size = DpSize(WINDOW_WIDTH.dp, WINDOW_HEIGHT.dp),
                ),
            ) {
                App(controller)
                LaunchedEffect(Unit) {
                    try {
                        withContext(Dispatchers.IO) { DemoScript(window, controller, captions).run() }
                    } catch (error: Throwable) {
                        failure = error
                    } finally {
                        exitApplication()
                    }
                }
            }
        }

        File(output, "desktop-captions.tsv").writeText(captions.joinToString(separator = "\n", postfix = "\n"))
        failure?.let { throw it }
    }

    private companion object {
        const val OUTPUT_DIRECTORY_VARIABLE = "OUTBREAK_DEMO_DIR"
        const val WINDOW_WIDTH = 1180
        const val WINDOW_HEIGHT = 780
    }
}

/**
 * The demo itself. Targets are the centres of the controls in the 1180 x 780 dp layout, as rendered
 * by ScreenshotGenerator on Linux; every click is checked against the game state, so a target that
 * misses fails the run instead of producing a misleading video.
 */
private class DemoScript(
    private val window: ComposeWindow,
    private val controller: GameController,
    private val captions: MutableList<String>,
) {
    private val robot = Robot()
    private var origin = Point(0, 0)

    fun run() {
        Thread.sleep(STARTUP_MILLIS)
        SwingUtilities.invokeAndWait { origin = window.contentPane.locationOnScreen }
        robot.mouseMove(origin.x + 640, origin.y + 420)

        caption("The same app on desktop: one Compose UI in commonMain, laid out for a wide window.")
        hold(6.0)
        click(START_OUTBREAK)
        caption("Map and decisions side by side. Week 0: one confirmed farm.")
        hold(5.0)

        click(RISK_MAP_SWITCH) { controller.riskMapVisible }
        caption(
            "Risk map: each farm's local reproduction number R, as in Boender et al. (2007). " +
                "Purple farms have R above 1.",
        )
        hold(8.0)
        click(RING_1_KM) { controller.policy.ringRadiusKm == 1.0 }
        caption("With a 1 km ring around the detected farm, most purple farms stay purple.")
        hold(7.0)
        click(RING_3_KM) { controller.policy.ringRadiusKm == 3.0 }
        caption("With a 3 km ring, no farm keeps R above 1, at the cost of culling every farm inside it.")
        hold(7.0)

        click(RING_NONE) { controller.policy.ringRadiusKm == 0.0 }
        click(RISK_MAP_SWITCH) { !controller.riskMapVisible }
        caption("The paper's best case: no limit on culling capacity and a 5 km ring.")
        click(NO_LIMIT) { controller.policy.weeklyCullCapacity == Policy.UNLIMITED_CAPACITY }
        click(RING_5_KM) { controller.policy.ringRadiusKm == 5.0 }
        hold(3.0)
        click(ADVANCE_ONE_WEEK) { controller.week == 1 }
        caption("Over in one week: no infected farm is left.")
        hold(4.0)
        click(SEE_THE_DEBRIEF, searchVertically = true) { controller.debrief != null }
        caption(
            "Debrief: 3 farms infected, 289 farms lost. Five fixed strategies are replayed on the same " +
                "outbreak, at the same capacity.",
        )
        hold(9.0)
        scroll(DEBRIEF_TEXT, notches = 6)
        caption("Reading the numbers: the trade-off in plain words.")
        hold(7.0)

        click(THE_SCIENCE)
        caption("The science screen separates what comes from the paper from the game's own assumptions.")
        hold(4.0)
        repeat(3) {
            scroll(SCIENCE_TEXT, notches = 5)
            hold(3.0)
        }
    }

    private fun caption(text: String) {
        captions += "${System.currentTimeMillis()}\t$text"
        println("caption: $text")
    }

    private fun hold(seconds: Double) = Thread.sleep((seconds * 1000).roundToInt().toLong())

    /** Moves to [target] and clicks; if [effect] is given, waits for it and tries nearby points if it fails. */
    private fun click(target: Point, searchVertically: Boolean = false, effect: (() -> Boolean)? = null) {
        val offsets = if (searchVertically) listOf(0, -12, 12, -24, 24, -36, 36) else listOf(0, -8, 8)
        for (offset in offsets) {
            moveTo(Point(target.x, target.y + offset))
            Thread.sleep(250)
            robot.mousePress(InputEvent.BUTTON1_DOWN_MASK)
            Thread.sleep(90)
            robot.mouseRelease(InputEvent.BUTTON1_DOWN_MASK)
            if (effect == null || waitFor(effect)) {
                Thread.sleep(700)
                return
            }
            println("no effect at ${target.x},${target.y + offset}; trying a nearby point")
        }
        error("clicking at ${target.x},${target.y} had no effect")
    }

    private fun scroll(target: Point, notches: Int) {
        moveTo(target)
        repeat(notches) {
            robot.mouseWheel(1)
            Thread.sleep(160)
        }
    }

    /** Glides the pointer to [target] (layout coordinates) with an ease-in-out curve. */
    private fun moveTo(target: Point) {
        val start = MouseInfo.getPointerInfo().location
        val endX = origin.x + target.x
        val endY = origin.y + target.y
        for (step in 1..MOVE_STEPS) {
            val progress = (1 - cos(PI * step / MOVE_STEPS)) / 2
            robot.mouseMove(
                (start.x + (endX - start.x) * progress).roundToInt(),
                (start.y + (endY - start.y) * progress).roundToInt(),
            )
            Thread.sleep(MOVE_STEP_MILLIS)
        }
    }

    private fun waitFor(condition: () -> Boolean): Boolean {
        val deadline = System.currentTimeMillis() + EFFECT_TIMEOUT_MILLIS
        while (System.currentTimeMillis() < deadline) {
            if (condition()) return true
            Thread.sleep(50)
        }
        return false
    }

    private companion object {
        const val STARTUP_MILLIS = 3000L
        const val MOVE_STEPS = 32
        const val MOVE_STEP_MILLIS = 16L
        const val EFFECT_TIMEOUT_MILLIS = 2000L

        val START_OUTBREAK = Point(105, 212)
        val RISK_MAP_SWITCH = Point(622, 744)
        val RING_NONE = Point(730, 426)
        val RING_1_KM = Point(852, 426)
        val RING_3_KM = Point(974, 426)
        val RING_5_KM = Point(1097, 426)
        val NO_LIMIT = Point(1097, 502)
        val ADVANCE_ONE_WEEK = Point(914, 566)
        val SEE_THE_DEBRIEF = Point(914, 595)
        val THE_SCIENCE = Point(1121, 32)
        val DEBRIEF_TEXT = Point(834, 420)
        val SCIENCE_TEXT = Point(400, 420)
    }
}
