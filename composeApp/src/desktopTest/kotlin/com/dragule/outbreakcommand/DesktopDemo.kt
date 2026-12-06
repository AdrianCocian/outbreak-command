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
import kotlin.math.roundToLong
import kotlin.test.Test

/**
 * Plays a scripted demo of the shared UI in a real desktop window, with the real mouse, for the
 * screencast. The window is 1180 x 780 dp, undecorated, at the top-left corner of the screen;
 * the screencast workflow records that part of the screen with ffmpeg while this runs.
 *
 * The demo keeps pace with the narration: before a new line starts, it waits until the previous one
 * has been spoken. It reads how long each line lasts from narration-durations.tsv, and writes the
 * moment each line starts to desktop-captions.tsv, both in the directory named by the environment
 * variable OUTBREAK_DEMO_DIR. It only runs when that variable is set.
 */
class DesktopDemo {
    @Test
    fun playDemo() {
        val directory = System.getenv(OUTPUT_DIRECTORY_VARIABLE)?.takeIf { it.isNotBlank() } ?: return
        System.setProperty("java.awt.headless", "false")
        val output = File(directory).apply { mkdirs() }
        val controller = GameController()
        val narration = Narration(File(output, "narration-durations.tsv"))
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
                        withContext(Dispatchers.IO) { DemoScript(window, controller, narration).run() }
                    } catch (error: Throwable) {
                        failure = error
                    } finally {
                        exitApplication()
                    }
                }
            }
        }

        File(output, "desktop-captions.tsv").writeText(narration.started.joinToString(separator = "\n", postfix = "\n"))
        failure?.let { throw it }
    }

    private companion object {
        const val OUTPUT_DIRECTORY_VARIABLE = "OUTBREAK_DEMO_DIR"
        const val WINDOW_WIDTH = 1180
        const val WINDOW_HEIGHT = 780
    }
}

/** The narration lines: how long each one lasts, and when each one started in this run. */
private class Narration(durations: File) {
    private val millis: Map<String, Long> =
        durations.readLines().filter { it.isNotBlank() }.associate { row ->
            val (id, seconds) = row.split('\t')
            id to (seconds.toDouble() * 1000).roundToLong()
        }
    private var busyUntil = 0L

    /** One row per line: the time it started, in milliseconds since the epoch, and its id. */
    val started = mutableListOf<String>()

    /** Starts the line [id], once the previous line has been spoken. */
    fun say(id: String) {
        finish()
        val now = System.currentTimeMillis()
        started += "$now\t$id"
        busyUntil = now + LEAD_MILLIS + millis.getValue(id) + GAP_MILLIS
        println("line $id")
    }

    /** Waits until the current line has been spoken, plus [extraSeconds]. */
    fun finish(extraSeconds: Double = 0.0) {
        val delay = busyUntil + (extraSeconds * 1000).roundToLong() - System.currentTimeMillis()
        if (delay > 0) Thread.sleep(delay)
    }

    private companion object {
        const val LEAD_MILLIS = 300L
        const val GAP_MILLIS = 500L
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
    private val narration: Narration,
) {
    private val robot = Robot()
    private var origin = Point(0, 0)

    fun run() {
        Thread.sleep(STARTUP_MILLIS)
        SwingUtilities.invokeAndWait { origin = window.contentPane.locationOnScreen }
        robot.mouseMove(origin.x + 640, origin.y + 420)

        // The same app, in the wide layout.
        narration.say("d1")
        hold(3.5)
        click(START_OUTBREAK)
        narration.finish(extraSeconds = 1.0)

        // The risk map, without a ring and with rings of 1 km and 3 km.
        click(RISK_MAP_SWITCH) { controller.riskMapVisible }
        narration.say("d3")
        narration.finish()
        click(RING_1_KM) { controller.policy.ringRadiusKm == 1.0 }
        narration.say("d4")
        narration.finish(extraSeconds = 1.5)
        click(RING_3_KM) { controller.policy.ringRadiusKm == 3.0 }
        narration.say("d5")
        narration.finish(extraSeconds = 1.0)

        // The paper's best case: unlimited capacity and a 5 km ring.
        click(RING_NONE) { controller.policy.ringRadiusKm == 0.0 }
        click(RISK_MAP_SWITCH) { !controller.riskMapVisible }
        narration.say("d6")
        click(NO_LIMIT) { controller.policy.weeklyCullCapacity == Policy.UNLIMITED_CAPACITY }
        click(RING_5_KM) { controller.policy.ringRadiusKm == 5.0 }
        narration.finish()
        click(ADVANCE_ONE_WEEK) { controller.week == 1 }
        narration.say("d7")
        narration.finish(extraSeconds = 1.0)

        // The debrief and its reading of the numbers.
        click(SEE_THE_DEBRIEF, searchVertically = true) { controller.debrief != null }
        narration.say("d8")
        narration.finish(extraSeconds = 1.0)
        scroll(DEBRIEF_TEXT, notches = 6)
        narration.say("d9")
        narration.finish(extraSeconds = 1.0)

        // The science screen.
        click(THE_SCIENCE)
        narration.say("d10")
        repeat(3) {
            hold(2.0)
            scroll(SCIENCE_TEXT, notches = 5)
        }
        narration.finish(extraSeconds = 2.0)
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
