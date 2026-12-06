package com.dragule.outbreakcommand.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.dragule.outbreakcommand.game.Difficulty
import com.dragule.outbreakcommand.game.GameController
import com.dragule.outbreakcommand.model.FarmStatus
import com.dragule.outbreakcommand.sim.Policy

/** The weekly decision screen: map on one side, status and controls on the other. */
@Composable
fun GameScreen(controller: GameController, onDebrief: () -> Unit) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val wide = maxWidth >= 840.dp
        if (wide) {
            Row(modifier = Modifier.fillMaxSize().padding(12.dp)) {
                MapPanel(controller, modifier = Modifier.weight(1.25f).fillMaxSize())
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f).fillMaxSize().verticalScroll(rememberScrollState())) {
                    ControlPanel(controller, onDebrief)
                }
            }
        } else {
            Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(12.dp)) {
                MapPanel(controller, modifier = Modifier.fillMaxWidth().height(340.dp))
                Spacer(Modifier.height(12.dp))
                ControlPanel(controller, onDebrief)
            }
        }
    }
}

@Composable
private fun MapPanel(controller: GameController, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        CountyCanvas(
            county = controller.scenario.county,
            state = controller.state,
            reveal = false,
            ringRadiusKm = controller.policy.ringRadiusKm,
            modifier = Modifier.weight(1f).fillMaxWidth(),
        )
        Legend(reveal = false)
    }
}

@Composable
fun Legend(reveal: Boolean) {
    val items = buildList {
        add(FarmColors.susceptible to if (reveal) "Never infected" else "Looks healthy")
        if (reveal) {
            add(FarmColors.latent to "Latent")
            add(FarmColors.infectious to "Infectious, undetected")
        }
        add(FarmColors.detected to "Detected")
        add(FarmColors.culled to "Culled")
        add(FarmColors.depopulated to "Died out")
    }
    // Rows of three so the legend never overflows a phone screen.
    Column(modifier = Modifier.fillMaxWidth().padding(top = 6.dp)) {
        for (rowItems in items.chunked(3)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                for ((color, label) in rowItems) LegendItem(color, label)
            }
        }
    }
}

@Composable
private fun LegendItem(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(modifier = Modifier.size(10.dp).background(color, CircleShape))
        Spacer(Modifier.width(4.dp))
        Text(label, style = MaterialTheme.typography.labelSmall)
    }
}

@Composable
private fun ControlPanel(controller: GameController, onDebrief: () -> Unit) {
    val state = controller.state
    val last = controller.history.lastOrNull()
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text("Week ${controller.week} of ${controller.maxWeeks}", style = MaterialTheme.typography.titleLarge)
            Text(
                "Outbreak seed ${controller.scenario.seed} - ${controller.difficulty.label}",
                style = MaterialTheme.typography.labelSmall,
            )
            Spacer(Modifier.height(8.dp))
            StatLine("Detected farms (total)", state.cumulativeDetections.toString())
            StatLine("Detected this week", (last?.newDetections ?: state.count(FarmStatus.DETECTED)).toString())
            StatLine("Awaiting culling", state.count(FarmStatus.DETECTED).toString())
            StatLine("Culled farms (total)", state.culled.toString())
            StatLine("Culled last week", "${last?.culledThisWeek ?: 0} of ${controller.capacityPreset.farmsPerWeek}")
            StatLine("Died out, never culled", state.depopulated.toString())
        }
    }
    Spacer(Modifier.height(12.dp))

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text("This week's decisions", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Text("Cull detected farms", modifier = Modifier.weight(1f))
                Switch(
                    checked = controller.policy.effectiveCullDetected,
                    onCheckedChange = { controller.setCullDetected(it) },
                    enabled = controller.policy.ringRadiusKm == 0.0,
                )
            }
            Spacer(Modifier.height(6.dp))
            Text("Pre-emptive ring around detected farms", style = MaterialTheme.typography.labelMedium)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                for (radius in Policy.RING_OPTIONS_KM) {
                    val label = if (radius == 0.0) "None" else "${radius.toInt()} km"
                    ChoiceButton(
                        label = label,
                        selected = controller.policy.ringRadiusKm == radius,
                        onClick = { controller.setRingRadius(radius) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            Text("Weekly culling capacity (farms per week)", style = MaterialTheme.typography.labelMedium)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                for (preset in Policy.CAPACITY_PRESETS) {
                    val label = if (preset.farmsPerWeek >= 1000) "No limit" else preset.farmsPerWeek.toString()
                    ChoiceButton(
                        label = label,
                        selected = controller.policy.weeklyCullCapacity == preset.farmsPerWeek,
                        onClick = { controller.setCapacity(preset.farmsPerWeek) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            if (controller.isOver) {
                Text(
                    if (state.isOver) "No infected farm is left. The outbreak is over." else "Week ${controller.maxWeeks} reached.",
                    style = MaterialTheme.typography.bodyMedium,
                )
                Spacer(Modifier.height(6.dp))
                Button(onClick = {
                    controller.finish()
                    onDebrief()
                }, modifier = Modifier.fillMaxWidth()) {
                    Text("See the debrief")
                }
            } else {
                Button(onClick = { controller.advanceWeek() }, modifier = Modifier.fillMaxWidth()) {
                    Text("Advance one week")
                }
                OutlinedButton(onClick = {
                    controller.finish()
                    onDebrief()
                }, modifier = Modifier.fillMaxWidth()) {
                    Text("Stop here and see the debrief")
                }
            }
        }
    }
    Spacer(Modifier.height(12.dp))

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text("New detections per week", style = MaterialTheme.typography.titleMedium)
            WeeklyCurve(
                records = controller.history,
                maxWeeks = controller.maxWeeks,
                showTrue = false,
                modifier = Modifier.fillMaxWidth().height(110.dp),
            )
            Text("Weeks 1 to ${controller.maxWeeks}, left to right", style = MaterialTheme.typography.labelSmall)
        }
    }
    Spacer(Modifier.height(12.dp))

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text("Scenario", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(6.dp))
            for (difficulty in Difficulty.entries) {
                ChoiceButton(
                    label = difficulty.label,
                    selected = controller.difficulty == difficulty,
                    onClick = { controller.chooseDifficulty(difficulty) },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            Spacer(Modifier.height(6.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedButton(onClick = { controller.replaySameOutbreak() }, modifier = Modifier.weight(1f)) {
                    Text("Restart this outbreak")
                }
                OutlinedButton(onClick = { controller.newOutbreak() }, modifier = Modifier.weight(1f)) {
                    Text("New outbreak")
                }
            }
        }
    }
}

@Composable
private fun StatLine(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth()) {
        Text(label, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
        Text(value, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
fun ChoiceButton(label: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    if (selected) {
        Button(onClick = onClick, modifier = modifier) { Text(label, maxLines = 1) }
    } else {
        OutlinedButton(onClick = onClick, modifier = modifier) { Text(label, maxLines = 1) }
    }
}
