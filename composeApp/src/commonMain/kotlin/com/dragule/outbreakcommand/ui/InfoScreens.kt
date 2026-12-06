package com.dragule.outbreakcommand.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

private val READING_WIDTH = 760.dp

/**
 * A scrollable list of titled paragraphs, used for "How to play" and "The science".
 * [action] is shown between the introduction and the sections.
 */
@Composable
fun SectionsScreen(
    title: String,
    intro: String,
    sections: List<Pair<String, String>>,
    action: @Composable () -> Unit = {},
) {
    Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
        Column(modifier = Modifier.widthIn(max = READING_WIDTH)) {
            Text(title, style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(8.dp))
            Text(intro, style = MaterialTheme.typography.bodyMedium)
            action()
            for ((heading, body) in sections) {
                Spacer(Modifier.height(14.dp))
                Text(heading, style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(4.dp))
                Text(body, style = MaterialTheme.typography.bodyMedium)
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
fun HowToPlayScreen(onPlay: () -> Unit) {
    SectionsScreen(title = "How to play", intro = Texts.TAGLINE, sections = Texts.HOW_TO_PLAY) {
        Spacer(Modifier.height(12.dp))
        Button(onClick = onPlay) {
            Text("Start the outbreak")
        }
    }
}

@Composable
fun ScienceScreen() {
    SectionsScreen(
        title = "The science behind the game",
        intro = "What is taken from the published model, and what is an assumption of this app.",
        sections = Texts.SCIENCE,
    )
}
