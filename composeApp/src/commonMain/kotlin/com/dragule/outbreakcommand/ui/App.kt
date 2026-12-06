package com.dragule.outbreakcommand.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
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

/** Root composable shared by every target. Navigation is a single piece of state. */
@Composable
fun App() {
    val controller = remember { GameController() }
    var screen by remember { mutableStateOf(Screen.HOW_TO_PLAY) }

    MaterialTheme {
        Surface(modifier = Modifier.fillMaxSize()) {
            Column(modifier = Modifier.fillMaxSize()) {
                TopBar(current = screen, hasDebrief = controller.debrief != null, onSelect = { screen = it })
                when (screen) {
                    Screen.GAME -> GameScreen(controller = controller, onDebrief = { screen = Screen.DEBRIEF })

                    Screen.DEBRIEF ->
                        if (controller.debrief != null) {
                            DebriefScreen(controller = controller, onPlayAgain = { screen = Screen.GAME })
                        } else {
                            GameScreen(controller = controller, onDebrief = { screen = Screen.DEBRIEF })
                        }

                    Screen.HOW_TO_PLAY -> HowToPlayScreen()

                    Screen.SCIENCE -> ScienceScreen()
                }
            }
        }
    }
}

@Composable
private fun TopBar(current: Screen, hasDebrief: Boolean, onSelect: (Screen) -> Unit) {
    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val wide = maxWidth >= 600.dp
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (wide) {
                Text(Texts.APP_NAME, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            }
            for (s in Screen.entries) {
                if (s == Screen.DEBRIEF && !hasDebrief) continue
                ChoiceButton(
                    label = if (wide) s.title else s.shortTitle,
                    selected = s == current,
                    onClick = { onSelect(s) },
                    modifier = if (wide) Modifier else Modifier.weight(1f),
                )
            }
        }
    }
}
