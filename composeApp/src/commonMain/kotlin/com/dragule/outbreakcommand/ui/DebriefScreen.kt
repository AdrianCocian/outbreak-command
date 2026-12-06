package com.dragule.outbreakcommand.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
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

private val CARD_PADDING = 12.dp
private val MAP_HEIGHT = 340.dp
private val CURVE_HEIGHT = 120.dp

/** The reveal: true infection history, the comparison table and a plain-language reading of it. */
@Composable
fun DebriefScreen(controller: GameController, onPlayAgain: () -> Unit) {
    val debrief = controller.debrief ?: return
    val capacity = if (debrief.comparisonCapacity >= Policy.UNLIMITED_CAPACITY) {
        "no limit"
    } else {
        "${debrief.comparisonCapacity} farms per week"
    }
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column {
            Text("Debrief - outbreak seed ${controller.scenario.seed}", style = MaterialTheme.typography.titleLarge)
            Text(
                "Everything you could not see during play is now shown. Five fixed strategies were replayed on " +
                    "the same outbreak with the same random draws, at your last weekly capacity ($capacity).",
                style = MaterialTheme.typography.bodySmall,
            )
        }
        Column {
            CountyCanvas(
                county = controller.scenario.county,
                state = debrief.finalState,
                reveal = true,
                ringRadiusKm = 0.0,
                modifier = Modifier.fillMaxWidth().height(MAP_HEIGHT),
            )
            Legend(reveal = true)
        }
        WeekByWeekCard(debrief, controller.maxWeeks)
        ComparisonCard(debrief, controller.maxWeeks)
        ReadingCard(debrief)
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
}

@Composable
private fun WeekByWeekCard(debrief: Debrief, maxWeeks: Int) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(CARD_PADDING)) {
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
        Column(modifier = Modifier.padding(CARD_PADDING)) {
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
        Column(modifier = Modifier.padding(CARD_PADDING), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Reading the numbers", style = MaterialTheme.typography.titleMedium)
            for (line in Interpretation.lines(debrief.yours, debrief.counterfactuals)) {
                Text(line, style = MaterialTheme.typography.bodyMedium)
            }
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
