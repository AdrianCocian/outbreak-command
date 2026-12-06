package com.dragule.outbreakcommand

import com.dragule.outbreakcommand.model.FarmStatus
import com.dragule.outbreakcommand.sim.Policy
import com.dragule.outbreakcommand.sim.Runs
import com.dragule.outbreakcommand.sim.Scenario
import com.dragule.outbreakcommand.sim.Summary
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Pins the default outbreak (seed 22, standard recognition) to the numbers published in
 * docs/SCIENCE.md and in the README, so that the documentation cannot drift from the code.
 */
class DefaultOutbreakTest {
    private val scenario = Scenario.default()

    private fun assertOutcome(summary: Summary, infected: Int, culledUninfected: Int, weeks: Int) {
        assertEquals(infected, summary.farmsEverInfected, "${summary.label}: farms infected")
        assertEquals(culledUninfected, summary.farmsCulledUninfected, "${summary.label}: culled without infection")
        assertEquals(infected + culledUninfected, summary.farmsLost, "${summary.label}: farms lost")
        assertEquals(weeks, summary.weeks, "${summary.label}: weeks")
        assertTrue(summary.contained, "${summary.label}: the outbreak should have ended")
    }

    @Test
    fun playStartsWithOneDetectedFarmAndTwoHiddenInfections() {
        val start = scenario.initialState()
        assertEquals(1, start.count(FarmStatus.DETECTED))
        assertEquals(2, start.activeInfections - start.count(FarmStatus.DETECTED))
    }

    @Test
    fun fixedStrategiesAtFiftyFarmsPerWeek() {
        assertOutcome(
            Runs.runFixedPolicy(scenario, Policy.MOVEMENT_BAN_ONLY),
            infected = 465,
            culledUninfected = 0,
            weeks = 17,
        )
        assertOutcome(
            Runs.runFixedPolicy(scenario, Policy.cullDetectedOnly(50)),
            infected = 218,
            culledUninfected = 0,
            weeks = 15,
        )
        assertOutcome(
            Runs.runFixedPolicy(scenario, Policy.ring(1.0, 50)),
            infected = 65,
            culledUninfected = 306,
            weeks = 9,
        )
        assertOutcome(
            Runs.runFixedPolicy(scenario, Policy.ring(3.0, 50)),
            infected = 13,
            culledUninfected = 237,
            weeks = 5,
        )
        assertOutcome(
            Runs.runFixedPolicy(scenario, Policy.ring(5.0, 50)),
            infected = 13,
            culledUninfected = 237,
            weeks = 5,
        )
    }

    @Test
    fun bestCaseFiveKilometreRing() {
        val unlimited = Runs.runFixedPolicy(scenario, Policy.ring(5.0, Policy.UNLIMITED_CAPACITY))
        assertOutcome(unlimited, infected = 3, culledUninfected = 286, weeks = 1)
    }
}
