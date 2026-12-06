package com.dragule.outbreakcommand.game

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.dragule.outbreakcommand.sim.EpidemicState
import com.dragule.outbreakcommand.sim.Policy
import com.dragule.outbreakcommand.sim.Runs
import com.dragule.outbreakcommand.sim.Scenario
import com.dragule.outbreakcommand.sim.SimParams
import com.dragule.outbreakcommand.sim.Summary
import com.dragule.outbreakcommand.sim.WeeklyRecord
import kotlin.random.Random

/** How late the outbreak is recognised; later means more hidden infections at the start. */
enum class Difficulty(val label: String, val recognitionDay: Int) {
    EARLY("Early recognition (day 7)", 7),
    STANDARD("Standard recognition (day 14)", 14),
    LATE("Late recognition (day 21)", 21),
}

/** Everything the debrief screen needs; [comparisonCapacity] is the weekly capacity the fixed strategies were run at. */
data class Debrief(
    val yours: Summary,
    val counterfactuals: List<Summary>,
    val finalState: EpidemicState,
    val comparisonCapacity: Int,
)

/**
 * Holds the game state as Compose state so that every screen recomposes on change.
 * All logic lives in the sim package; this class only sequences turns.
 */
class GameController(initialSeed: Int = Scenario.DEFAULT_SEED) {
    var difficulty: Difficulty by mutableStateOf(Difficulty.STANDARD)
        private set

    var scenario: Scenario by mutableStateOf(Scenario.default(initialSeed))
        private set

    var state: EpidemicState by mutableStateOf(scenario.initialState())
        private set

    var policy: Policy by mutableStateOf(Policy.cullDetectedOnly(DEFAULT_CAPACITY))
        private set

    var history: List<WeeklyRecord> by mutableStateOf(emptyList())
        private set

    var debrief: Debrief? by mutableStateOf(null)
        private set

    /** Whether the map colours farms by their local reproduction number instead of by status. */
    var riskMapVisible: Boolean by mutableStateOf(false)
        private set

    val week: Int
        get() = scenario.weekOf(state)

    val maxWeeks: Int
        get() = scenario.params.maxWeeks

    /** True once the epidemic has ended or the last week has been played. */
    val isOver: Boolean
        get() = state.isOver || week >= maxWeeks

    /** True once no further week can be played: the game is over or the debrief has been opened. */
    val isClosed: Boolean
        get() = isOver || debrief != null

    fun chooseCullDetected(enabled: Boolean) {
        policy = policy.copy(cullDetected = enabled)
    }

    fun chooseRingRadius(radiusKm: Double) {
        policy = policy.copy(ringRadiusKm = radiusKm, cullDetected = policy.cullDetected || radiusKm > 0.0)
    }

    fun chooseCapacity(farmsPerWeek: Int) {
        policy = policy.copy(weeklyCullCapacity = farmsPerWeek)
    }

    fun chooseDifficulty(value: Difficulty) {
        difficulty = value
        newGame(scenario.seed)
    }

    fun showRiskMap(visible: Boolean) {
        riskMapVisible = visible
    }

    /**
     * Local reproduction number of every farm that still looks healthy to the player, for the ring
     * currently selected. Detected, culled and died-out farms are left out, so the map shrinks as
     * the outbreak is fought; hidden infections are counted like healthy farms, so nothing leaks.
     */
    fun riskNumbers(): DoubleArray = scenario.riskMap.reproductionNumbers(policy.ringRadiusKm) { farm ->
        !state.statusOf(farm).isVisibleToPlayer
    }

    /** Applies this week's policy, simulates seven days and records the week. */
    fun advanceWeek() {
        if (isClosed) return
        val before = state
        val after = scenario.simulator.advanceWeek(before, policy)
        history = history + Runs.record(before, after, week + 1, policy)
        state = after
    }

    /** Ends the game and computes the counterfactuals at the current capacity. */
    fun finish() {
        if (debrief != null) return
        val capacity = policy.weeklyCullCapacity
        debrief = Debrief(
            yours = Runs.summarize("Your decisions", state, history),
            counterfactuals = Runs.standardComparison(scenario, capacity),
            finalState = state,
            comparisonCapacity = capacity,
        )
    }

    fun replaySameOutbreak() = newGame(scenario.seed)

    fun newOutbreak() = newGame(Random.nextInt(1, 1_000_000))

    private fun newGame(seed: Int) {
        scenario = Scenario.default(seed, SimParams(recognitionDay = difficulty.recognitionDay))
        state = scenario.initialState()
        history = emptyList()
        debrief = null
    }

    companion object {
        val DEFAULT_CAPACITY: Int = Policy.CAPACITY_PRESETS[1].farmsPerWeek
    }
}
