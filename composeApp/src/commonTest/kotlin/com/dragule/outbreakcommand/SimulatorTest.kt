package com.dragule.outbreakcommand

import com.dragule.outbreakcommand.model.County
import com.dragule.outbreakcommand.model.CountyParams
import com.dragule.outbreakcommand.model.Farm
import com.dragule.outbreakcommand.model.FarmStatus
import com.dragule.outbreakcommand.sim.EpidemicState
import com.dragule.outbreakcommand.sim.Kernel
import com.dragule.outbreakcommand.sim.Policy
import com.dragule.outbreakcommand.sim.Runs
import com.dragule.outbreakcommand.sim.Scenario
import com.dragule.outbreakcommand.sim.SimParams
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SimulatorTest {
    /** A county with one farm at the cluster centre: no transmission is possible. */
    private fun lonelyScenario(params: SimParams = SimParams()): Scenario {
        val p = CountyParams()
        val county = County(listOf(Farm(0, p.clusterCenterXKm, p.clusterCenterYKm)), p)
        return Scenario(seed = 1, county = county, kernel = Kernel.BOENDER_2007, params = params)
    }

    @Test
    fun indexCaseFollowsThePaperTimeline() {
        val scenario = lonelyScenario()
        val sim = scenario.simulator
        var s = EpidemicState.initial(size = 1, indexFarm = 0)
        assertEquals(FarmStatus.LATENT, s.statusOf(0))
        s = sim.stepDay(s) // day 1
        assertEquals(FarmStatus.LATENT, s.statusOf(0))
        s = sim.stepDay(s) // day 2: end of the 2-day latent period
        assertEquals(FarmStatus.INFECTIOUS, s.statusOf(0))
        repeat(3) { s = sim.stepDay(s) } // day 5
        assertEquals(FarmStatus.INFECTIOUS, s.statusOf(0))
        s = sim.stepDay(s) // day 6: mortality signal
        assertEquals(FarmStatus.DETECTED, s.statusOf(0))
        assertEquals(6, s.detectionDay[0])
        repeat(15) { s = sim.stepDay(s) } // day 21: flock died out, never culled
        assertEquals(FarmStatus.DEPOPULATED, s.statusOf(0))
        assertTrue(s.isOver)
        assertEquals(1, s.everInfected)
        assertEquals(0, s.culled)
    }

    @Test
    fun playStartsOnRecognitionDayWithTheIndexCaseVisible() {
        val scenario = lonelyScenario()
        val start = scenario.initialState()
        assertEquals(scenario.params.recognitionDay, start.day)
        assertEquals(FarmStatus.DETECTED, start.statusOf(0))
        assertEquals(0, scenario.weekOf(start))
    }

    @Test
    fun noInfectiousFarmMeansNoNewInfection() {
        val scenario = Scenario.default()
        val sim = scenario.simulator
        // Cull everything that is visible or hidden with an unlimited ring, then step: nothing new may appear.
        var s = scenario.initialState()
        repeat(6) { s = sim.advanceWeek(s, Policy.ring(20.0, 100_000)) }
        assertTrue(s.isOver)
        val before = s.everInfected
        repeat(14) { s = sim.stepDay(s) }
        assertEquals(before, s.everInfected)
    }

    @Test
    fun sameSeedAndPolicyGiveIdenticalRuns() {
        val a = Runs.runFixedPolicy(Scenario.default(7), Policy.cullDetectedOnly(50))
        val b = Runs.runFixedPolicy(Scenario.default(7), Policy.cullDetectedOnly(50))
        assertEquals(a, b)
    }

    @Test
    fun differentSeedsGiveDifferentRuns() {
        val a = Runs.runFixedPolicy(Scenario.default(7), Policy.cullDetectedOnly(50))
        val b = Runs.runFixedPolicy(Scenario.default(8), Policy.cullDetectedOnly(50))
        assertTrue(a.weekly != b.weekly)
    }

    @Test
    fun weeklyRecordsAddUpToTheSummary() {
        val scenario = Scenario.default()
        val start = scenario.initialState()
        val summary = Runs.runFixedPolicy(scenario, Policy.ring(1.0, 50))
        assertEquals(summary.farmsEverInfected, start.everInfected + summary.weekly.sumOf { it.newInfectionsTrue })
        assertEquals(summary.farmsCulled, summary.weekly.sumOf { it.culledThisWeek })
        assertEquals(summary.farmsEverInfected, summary.weekly.last().cumulativeInfectionsTrue)
    }

    @Test
    fun withoutCullingTheDenseClusterBurnsAndTheEpidemicEndsByItself() {
        val summary = Runs.runFixedPolicy(Scenario.default(), Policy.MOVEMENT_BAN_ONLY)
        assertEquals(0, summary.farmsCulled)
        assertTrue(summary.farmsEverInfected > 300, "infected ${summary.farmsEverInfected}")
        assertTrue(summary.farmsDepopulated > 300)
        assertTrue(summary.contained, "burn-out should end the epidemic within ${SimParams().maxWeeks} weeks")
    }

    @Test
    fun cullingDetectedFarmsReducesInfectionsComparedWithNoCulling() {
        val scenario = Scenario.default()
        val none = Runs.runFixedPolicy(scenario, Policy.MOVEMENT_BAN_ONLY)
        val detected = Runs.runFixedPolicy(scenario, Policy.cullDetectedOnly(50))
        assertTrue(detected.farmsEverInfected < none.farmsEverInfected)
        assertEquals(0, detected.farmsCulledUninfected)
    }

    @Test
    fun threeKilometreRingLowersInfectionsFurtherOnTheDefaultOutbreak() {
        val scenario = Scenario.default()
        val detected = Runs.runFixedPolicy(scenario, Policy.cullDetectedOnly(50))
        val ring3 = Runs.runFixedPolicy(scenario, Policy.ring(3.0, 50))
        assertTrue(ring3.farmsEverInfected < detected.farmsEverInfected)
        assertTrue(ring3.farmsCulledUninfected > 0)
        assertFalse(ring3.weekly.isEmpty())
    }

    @Test
    fun unlimitedCapacityFiveKilometreRingContainsWithinTwoWeeksAtHighCost() {
        // The paper's best case: the whole ring is culled before anything inside it can transmit.
        val summary = Runs.runFixedPolicy(Scenario.default(), Policy.ring(5.0, 1000))
        assertTrue(summary.contained)
        assertTrue(summary.weeks <= 2, "weeks ${summary.weeks}")
        assertTrue(summary.farmsCulled > 200, "culled ${summary.farmsCulled}")
    }
}
