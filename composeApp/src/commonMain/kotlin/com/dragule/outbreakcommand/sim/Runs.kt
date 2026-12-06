package com.dragule.outbreakcommand.sim

/** What happened during one weekly turn. [newInfectionsTrue] is hidden from the player until the debrief. */
data class WeeklyRecord(
    val week: Int,
    val policy: Policy,
    val culledThisWeek: Int,
    val newDetections: Int,
    val cumulativeDetections: Int,
    val newInfectionsTrue: Int,
    val cumulativeInfectionsTrue: Int,
)

/** Outcome of one complete run, played or counterfactual. */
data class Summary(
    val label: String,
    val farmsEverInfected: Int,
    val farmsCulled: Int,
    val farmsCulledUninfected: Int,
    val farmsDepopulated: Int,
    val weeks: Int,
    val contained: Boolean,
    val peakWeeklyDetections: Int,
    val weekly: List<WeeklyRecord>,
) {
    /** Farms that either became infected or were culled without being infected. */
    val farmsLost: Int
        get() = farmsEverInfected + farmsCulledUninfected
}

/** Runs the model under fixed policies, used for the debrief's counterfactuals. */
object Runs {
    fun record(before: EpidemicState, after: EpidemicState, week: Int, policy: Policy): WeeklyRecord {
        val firstDay = before.day + 1
        val lastDay = after.day
        var culled = 0
        var newDetections = 0
        var newInfections = 0
        for (i in 0 until after.size) {
            if (after.cullDay[i] == before.day) culled++
            if (after.detectionDay[i] in firstDay..lastDay) newDetections++
            if (after.infectionDay[i] in firstDay..lastDay) newInfections++
        }
        return WeeklyRecord(
            week = week,
            policy = policy,
            culledThisWeek = culled,
            newDetections = newDetections,
            cumulativeDetections = after.cumulativeDetections,
            newInfectionsTrue = newInfections,
            cumulativeInfectionsTrue = after.everInfected,
        )
    }

    fun summarize(label: String, finalState: EpidemicState, weekly: List<WeeklyRecord>): Summary = Summary(
        label = label,
        farmsEverInfected = finalState.everInfected,
        farmsCulled = finalState.culled,
        farmsCulledUninfected = finalState.culledUninfected,
        farmsDepopulated = finalState.depopulated,
        weeks = weekly.size,
        contained = finalState.isOver,
        peakWeeklyDetections = weekly.maxOfOrNull { it.newDetections } ?: 0,
        weekly = weekly,
    )

    /** Plays [scenario] from its initial state with the same [policy] every week. */
    fun runFixedPolicy(scenario: Scenario, policy: Policy, label: String = policy.label): Summary {
        var state = scenario.initialState()
        val weekly = ArrayList<WeeklyRecord>()
        var week = 0
        while (!state.isOver && week < scenario.params.maxWeeks) {
            val before = state
            state = scenario.simulator.advanceWeek(before, policy)
            week++
            weekly += record(before, state, week, policy)
        }
        return summarize(label, state, weekly)
    }

    /** The standard comparison set shown in the debrief, at the player's culling capacity. */
    fun standardComparison(scenario: Scenario, capacity: Int): List<Summary> = listOf(
        runFixedPolicy(scenario, Policy.MOVEMENT_BAN_ONLY),
        runFixedPolicy(scenario, Policy.cullDetectedOnly(capacity)),
        runFixedPolicy(scenario, Policy.ring(1.0, capacity)),
        runFixedPolicy(scenario, Policy.ring(3.0, capacity)),
        runFixedPolicy(scenario, Policy.ring(5.0, capacity)),
    )
}
