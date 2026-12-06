package com.dragule.outbreakcommand.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.dragule.outbreakcommand.game.Debrief
import com.dragule.outbreakcommand.game.GameController
import com.dragule.outbreakcommand.sim.Interpretation
import com.dragule.outbreakcommand.sim.Policy
import com.dragule.outbreakcommand.sim.Summary

private val CURVE_HEIGHT = 120.dp

/** The reveal: true infection history, the comparison table and a plain-language reading of it. */
@Composable
fun DebriefScreen(controller: GameController, onPlayAgain: () -> Unit) {
    val debrief = controller.debrief ?: return
    val maxWeeks = controller.maxWeeks
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val wide = maxWidth >= Dimensions.wideLayoutMinWidth
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(Dimensions.screenPadding),
            verticalArrangement = Arrangement.spacedBy(Dimensions.sectionSpacing),
        ) {
            Header(controller.scenario.seed, debrief.comparisonCapacity)
            if (wide) {
                Row(horizontalArrangement = Arrangement.spacedBy(Dimensions.sectionSpacing)) {
                    RevealedMap(controller, debrief, modifier = Modifier.weight(1f))
                    Column(
                        modifier = Modifier.weight(1.4f),
                        verticalArrangement = Arrangement.spacedBy(Dimensions.sectionSpacing),
                    ) {
                        WeekByWeekCard(debrief, maxWeeks)
                        ComparisonCard(debrief, maxWeeks)
                    }
                }
            } else {
                RevealedMap(controller, debrief, modifier = Modifier.fillMaxWidth())
                WeekByWeekCard(debrief, maxWeeks)
                ComparisonCard(debrief, maxWeeks)
            }
            ReadingCard(debrief)
            PlayAgainButtons(controller, onPlayAgain)
        }
    }
}

@Composable
private fun Header(seed: Int, comparisonCapacity: Int) {
    val capacity = when {
        comparisonCapacity >= Policy.UNLIMITED_CAPACITY -> "no limit"
        else -> "$comparisonCapacity farms per week"
    }
    Column {
        Text("Debrief - outbreak seed $seed", style = MaterialTheme.typography.titleLarge)
        Text(
            "Everything you could not see during play is now shown. Five fixed strategies were replayed on " +
                "the same outbreak with the same random draws, at your last weekly capacity ($capacity).",
            style = MaterialTheme.typography.bodySmall,
        )
    }
}

/** The county at the moment the game ended, with latent and undetected infectious farms shown. */
@Composable
private fun RevealedMap(controller: GameController, debrief: Debrief, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        CountyCanvas(
            county = controller.scenario.county,
            state = debrief.finalState,
            reveal = true,
            ringRadiusKm = 0.0,
            modifier = Modifier.fillMaxWidth().aspectRatio(1f),
        )
        Legend(reveal = true)
    }
}

@Composable
private fun WeekByWeekCard(debrief: Debrief, maxWeeks: Int) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(Dimensions.cardPadding)) {
            Text("Your week by week", style = MaterialTheme.typography.titleMedium)
            WeeklyCurve(
                records = debrief.yours.weekly,
                maxWeeks = maxWeeks,
                showTrue = true,
                modifier = Modifier.fillMaxWidth().height(CURVE_HEIGHT),
            )
            Text(
                "Red: new detections. Orange: true new infections that week.",
                style = MaterialTheme.typography.labelSmall,
            )
        }
    }
}

@Composable
private fun ComparisonCard(debrief: Debrief, maxWeeks: Int) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(Dimensions.cardPadding)) {
            Text("Strategies compared on this outbreak", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(6.dp))
            TableHeader()
            TableRow(debrief.yours, highlight = true)
            for (summary in debrief.counterfactuals) {
                TableRow(summary, highlight = false)
            }
            Spacer(Modifier.height(6.dp))
            Text(
                "Culled (n) = culled farms (of which never infected). Lost = infected + culled without " +
                    "infection. Weeks = turns until no infected farm remained; a plus sign means still " +
                    "active at week $maxWeeks.",
                style = MaterialTheme.typography.labelSmall,
            )
        }
    }
}

@Composable
private fun ReadingCard(debrief: Debrief) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(Dimensions.cardPadding),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text("Reading the numbers", style = MaterialTheme.typography.titleMedium)
            for (line in Interpretation.lines(debrief.yours, debrief.counterfactuals)) {
                Text(line, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

@Composable
private fun PlayAgainButtons(controller: GameController, onPlayAgain: () -> Unit) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(
            onClick = {
                controller.replaySameOutbreak()
                onPlayAgain()
            },
            modifier = Modifier.weight(1f),
        ) {
            Text("Replay this outbreak")
        }
        OutlinedButton(
            onClick = {
                controller.newOutbreak()
                onPlayAgain()
            },
            modifier = Modifier.weight(1f),
        ) {
            Text("New outbreak")
        }
    }
}

@Composable
private fun TableHeader() {
    Row(modifier = Modifier.fillMaxWidth()) {
        Cell("Strategy", weight = 2.6f, bold = true)
        Cell("Infected", weight = 1f, bold = true)
        Cell("Culled (n)", weight = 1.2f, bold = true)
        Cell("Lost", weight = 0.8f, bold = true)
        Cell("Weeks", weight = 0.8f, bold = true)
    }
}

@Composable
private fun TableRow(summary: Summary, highlight: Boolean) {
    Row(modifier = Modifier.fillMaxWidth()) {
        Cell(summary.label, weight = 2.6f, bold = highlight)
        Cell(summary.farmsEverInfected.toString(), weight = 1f, bold = highlight)
        Cell("${summary.farmsCulled} (${summary.farmsCulledUninfected})", weight = 1.2f, bold = highlight)
        Cell(summary.farmsLost.toString(), weight = 0.8f, bold = highlight)
        Cell(if (summary.contained) summary.weeks.toString() else "${summary.weeks}+", weight = 0.8f, bold = highlight)
    }
}

@Composable
private fun RowScope.Cell(text: String, weight: Float, bold: Boolean) {
    Text(
        text = text,
        modifier = Modifier.weight(weight).padding(vertical = 2.dp),
        style = MaterialTheme.typography.bodySmall,
        fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
        maxLines = 2,
    )
}
