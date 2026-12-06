package com.dragule.outbreakcommand.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.dragule.outbreakcommand.game.GameController

enum class Screen(val title: String, val shortTitle: String) {
    GAME("Game", "Play"),
    DEBRIEF("Debrief", "Debrief"),
    HOW_TO_PLAY("How to play", "Help"),
    SCIENCE("The science", "Science"),
}

private val WIDE_TOP_BAR_MIN_WIDTH = 600.dp

/**
 * Root composable shared by every target. Navigation is a single piece of state.
 *
 * The parameters exist so that tests and the screenshot generator can open the app on a given
 * screen with a prepared game; the platform entry points call `App()` with the defaults.
 */
@Composable
fun App(controller: GameController = remember { GameController() }, initialScreen: Screen = Screen.HOW_TO_PLAY) {
    var screen by remember { mutableStateOf(initialScreen) }

    MaterialTheme {
        Surface(modifier = Modifier.fillMaxSize()) {
            Column(modifier = Modifier.fillMaxSize().safeDrawingPadding()) {
                TopBar(current = screen, hasDebrief = controller.debrief != null, onSelect = { screen = it })
                when (screen) {
                    Screen.GAME -> GameScreen(controller = controller, onDebrief = { screen = Screen.DEBRIEF })
                    Screen.DEBRIEF -> DebriefScreen(controller = controller, onPlayAgain = { screen = Screen.GAME })
                    Screen.HOW_TO_PLAY -> HowToPlayScreen(onPlay = { screen = Screen.GAME })
                    Screen.SCIENCE -> ScienceScreen()
                }
            }
        }
    }
}

@Composable
private fun TopBar(current: Screen, hasDebrief: Boolean, onSelect: (Screen) -> Unit) {
    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val wide = maxWidth >= WIDE_TOP_BAR_MIN_WIDTH
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (wide) {
                Text(Texts.APP_NAME, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            }
            for (destination in Screen.entries) {
                if (destination != Screen.DEBRIEF || hasDebrief) {
                    ChoiceButton(
                        label = if (wide) destination.title else destination.shortTitle,
                        selected = destination == current,
                        onClick = { onSelect(destination) },
                        modifier = if (wide) Modifier else Modifier.weight(1f),
                    )
                }
            }
        }
    }
}
