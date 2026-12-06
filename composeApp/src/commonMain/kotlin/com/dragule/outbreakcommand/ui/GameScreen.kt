package com.dragule.outbreakcommand.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.dragule.outbreakcommand.game.Difficulty
import com.dragule.outbreakcommand.game.GameController
import com.dragule.outbreakcommand.model.FarmStatus
import com.dragule.outbreakcommand.sim.Policy
import com.dragule.outbreakcommand.sim.RiskMap

private val CHOICE_BUTTON_PADDING = PaddingValues(horizontal = 8.dp, vertical = 8.dp)
private const val LEGEND_ITEMS_PER_ROW = 3

/** The weekly decision screen: map on one side, status and controls on the other. */
@Composable
fun GameScreen(controller: GameController, onDebrief: () -> Unit) {
    val showDebrief = {
        controller.finish()
        onDebrief()
    }
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        if (maxWidth >= Dimensions.wideLayoutMinWidth) {
            Row(modifier = Modifier.fillMaxSize().padding(12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                MapPanel(controller, fillHeight = true, modifier = Modifier.weight(1.25f).fillMaxHeight())
                Column(
                    modifier = Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    ControlCards(controller, showDebrief)
                }
            }
        } else {
            Column(
                modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                MapPanel(controller, fillHeight = false, modifier = Modifier.fillMaxWidth())
                ControlCards(controller, showDebrief)
            }
        }
    }
}

/** The map with its legend and the risk-map switch. */
@Composable
private fun MapPanel(controller: GameController, fillHeight: Boolean, modifier: Modifier = Modifier) {
    val state = controller.state
    val ringRadiusKm = controller.policy.ringRadiusKm
    val riskNumbers = remember(state, ringRadiusKm, controller.riskMapVisible) {
        if (controller.riskMapVisible) controller.riskNumbers() else null
    }
    Column(modifier = modifier) {
        CountyCanvas(
            county = controller.scenario.county,
            state = state,
            reveal = false,
            ringRadiusKm = ringRadiusKm,
            modifier = if (fillHeight) Modifier.weight(1f).fillMaxWidth() else Modifier.fillMaxWidth().aspectRatio(1f),
            riskNumbers = riskNumbers,
        )
        Legend(reveal = false, riskMap = riskNumbers != null)
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Risk map (local reproduction number)", style = MaterialTheme.typography.labelLarge)
                Text(riskCaption(riskNumbers, ringRadiusKm), style = MaterialTheme.typography.labelSmall)
            }
            Switch(checked = controller.riskMapVisible, onCheckedChange = { controller.showRiskMap(it) })
        }
    }
}

private fun riskCaption(riskNumbers: DoubleArray?, ringRadiusKm: Double): String {
    if (riskNumbers == null) return "Which farms would infect more than one other farm?"
    val highRisk = riskNumbers.count { it > RiskMap.THRESHOLD }
    val measure = when {
        ringRadiusKm > 0.0 -> "with a ${ringRadiusKm.toInt()} km ring culled at once"
        else -> "without ring culling"
    }
    return "$highRisk farms that look healthy have R > 1 $measure."
}

@Composable
fun Legend(reveal: Boolean, riskMap: Boolean = false) {
    val items = buildList {
        when {
            riskMap -> {
                add(FarmColors.highRisk to "High risk (R > 1)")
                add(FarmColors.lowRisk to "Low risk (R < 1)")
            }

            reveal -> {
                add(FarmColors.susceptible to "Never infected")
                add(FarmColors.latent to "Latent")
                add(FarmColors.infectious to "Infectious, undetected")
            }

            else -> add(FarmColors.susceptible to "Looks healthy")
        }
        add(FarmColors.detected to "Detected")
        add(FarmColors.culled to "Culled")
        add(FarmColors.depopulated to "Died out")
    }
    // Short rows, so the legend never overflows a phone screen.
    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
        for (rowItems in items.chunked(LEGEND_ITEMS_PER_ROW)) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                for ((color, label) in rowItems) {
                    LegendItem(color, label)
                }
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
private fun ControlCards(controller: GameController, showDebrief: () -> Unit) {
    StatusCard(controller)
    DecisionsCard(controller, showDebrief)
    DetectionsCard(controller)
    ScenarioCard(controller)
}

@Composable
private fun StatusCard(controller: GameController) {
    val state = controller.state
    val last = controller.history.lastOrNull()
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(Dimensions.cardPadding)) {
            Text("Week ${controller.week} of ${controller.maxWeeks}", style = MaterialTheme.typography.titleLarge)
            Text(
                "Outbreak seed ${controller.scenario.seed} - ${controller.difficulty.label}",
                style = MaterialTheme.typography.labelSmall,
            )
            Spacer(Modifier.height(8.dp))
            StatLine("Detected farms (total)", state.cumulativeDetections.toString())
            StatLine("Detected last week", (last?.newDetections ?: state.count(FarmStatus.DETECTED)).toString())
            StatLine("Awaiting culling", state.count(FarmStatus.DETECTED).toString())
            StatLine("Culled farms (total)", state.culled.toString())
            StatLine("Culled last week", (last?.culledThisWeek ?: 0).toString())
            StatLine("Died out, never culled", state.depopulated.toString())
        }
    }
}

@Composable
private fun DecisionsCard(controller: GameController, showDebrief: () -> Unit) {
    val policy = controller.policy
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(Dimensions.cardPadding), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("This week's decisions", style = MaterialTheme.typography.titleMedium)
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Text(cullDetectedLabel(policy), modifier = Modifier.weight(1f))
                Switch(
                    checked = policy.effectiveCullDetected,
                    onCheckedChange = { controller.chooseCullDetected(it) },
                    enabled = policy.ringRadiusKm == 0.0,
                )
            }
            Text("Pre-emptive ring around detected farms", style = MaterialTheme.typography.labelMedium)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                for (radius in Policy.RING_OPTIONS_KM) {
                    ChoiceButton(
                        label = if (radius == 0.0) "None" else "${radius.toInt()} km",
                        selected = policy.ringRadiusKm == radius,
                        onClick = { controller.chooseRingRadius(radius) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            Text("Weekly culling capacity (farms per week)", style = MaterialTheme.typography.labelMedium)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                for (preset in Policy.CAPACITY_PRESETS) {
                    ChoiceButton(
                        label = capacityLabel(preset.farmsPerWeek),
                        selected = policy.weeklyCullCapacity == preset.farmsPerWeek,
                        onClick = { controller.chooseCapacity(preset.farmsPerWeek) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            Spacer(Modifier.height(4.dp))
            if (controller.isClosed) {
                Text(closedMessage(controller), style = MaterialTheme.typography.bodyMedium)
                Button(onClick = showDebrief, modifier = Modifier.fillMaxWidth()) {
                    Text("See the debrief")
                }
            } else {
                Button(onClick = { controller.advanceWeek() }, modifier = Modifier.fillMaxWidth()) {
                    Text("Advance one week")
                }
                OutlinedButton(onClick = showDebrief, modifier = Modifier.fillMaxWidth()) {
                    Text("Stop here and see the debrief")
                }
            }
        }
    }
}

private fun cullDetectedLabel(policy: Policy): String = when {
    policy.ringRadiusKm > 0.0 -> "Cull detected farms (part of the ring)"
    else -> "Cull detected farms"
}

private fun closedMessage(controller: GameController): String = when {
    controller.state.isOver -> "No infected farm is left. The outbreak is over."
    controller.week >= controller.maxWeeks -> "Week ${controller.maxWeeks} reached."
    else -> "You stopped this game to see the debrief. Restart the outbreak to play it again."
}

/** Button label for a weekly culling capacity. */
fun capacityLabel(farmsPerWeek: Int): String =
    if (farmsPerWeek >= Policy.UNLIMITED_CAPACITY) "No limit" else farmsPerWeek.toString()

@Composable
private fun DetectionsCard(controller: GameController) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(Dimensions.cardPadding)) {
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
}

@Composable
private fun ScenarioCard(controller: GameController) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(Dimensions.cardPadding), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Scenario", style = MaterialTheme.typography.titleMedium)
            for (difficulty in Difficulty.entries) {
                ChoiceButton(
                    label = difficulty.label,
                    selected = controller.difficulty == difficulty,
                    onClick = { controller.chooseDifficulty(difficulty) },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                ChoiceButton(
                    label = "Restart this outbreak",
                    selected = false,
                    onClick = { controller.replaySameOutbreak() },
                    modifier = Modifier.weight(1f),
                )
                ChoiceButton(
                    label = "New outbreak",
                    selected = false,
                    onClick = { controller.newOutbreak() },
                    modifier = Modifier.weight(1f),
                )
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

/** A compact button that is filled when [selected]; its label never wraps, so rows of them fit on a phone. */
@Composable
fun ChoiceButton(label: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    if (selected) {
        Button(onClick = onClick, modifier = modifier, contentPadding = CHOICE_BUTTON_PADDING) {
            ChoiceLabel(label)
        }
    } else {
        OutlinedButton(onClick = onClick, modifier = modifier, contentPadding = CHOICE_BUTTON_PADDING) {
            ChoiceLabel(label)
        }
    }
}

@Composable
private fun ChoiceLabel(label: String) {
    Text(
        text = label,
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Ellipsis,
        style = MaterialTheme.typography.labelMedium,
    )
}
