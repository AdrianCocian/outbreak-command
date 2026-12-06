package com.dragule.outbreakcommand

import com.dragule.outbreakcommand.model.FarmStatus
import com.dragule.outbreakcommand.sim.Policy
import com.dragule.outbreakcommand.sim.Runs
import com.dragule.outbreakcommand.sim.Scenario
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PolicyTest {
    @Test
    fun choosingARingImpliesCullingDetectedFarms() {
        assertTrue(Policy(cullDetected = false, ringRadiusKm = 3.0, weeklyCullCapacity = 50).effectiveCullDetected)
        assertTrue(!Policy(cullDetected = false, ringRadiusKm = 0.0, weeklyCullCapacity = 50).effectiveCullDetected)
    }

    @Test
    fun labelsDescribeThePolicy() {
        assertEquals("Movement ban only, no culling", Policy.MOVEMENT_BAN_ONLY.label)
        assertEquals("Cull detected farms only", Policy.cullDetectedOnly(50).label)
        assertEquals("Cull detected + 3 km ring", Policy.ring(3.0, 50).label)
    }

    @Test
    fun weeklyCapacityIsNeverExceeded() {
        for (capacity in listOf(20, 50, 120)) {
            val summary = Runs.runFixedPolicy(Scenario.default(), Policy.ring(5.0, capacity))
            assertTrue(summary.weekly.all { it.culledThisWeek <= capacity }, "capacity $capacity exceeded")
        }
    }

    @Test
    fun detectedFarmsAreCulledBeforeRingFarms() {
        val scenario = Scenario.default()
        val start = scenario.initialState()
        val detectedAtStart = (0 until start.size).filter { start.statusOf(it) == FarmStatus.DETECTED }
        val after = scenario.simulator.applyCulling(start, Policy.ring(5.0, detectedAtStart.size))
        for (i in detectedAtStart) assertEquals(FarmStatus.CULLED, after.statusOf(i))
        assertEquals(detectedAtStart.size, after.culled)
    }

    @Test
    fun aFiveKilometreRingExhaustsAStandardWeeklyCapacity() {
        val scenario = Scenario.default()
        val start = scenario.initialState()
        val after = scenario.simulator.applyCulling(start, Policy.ring(5.0, 50))
        assertEquals(50, after.culled)
    }

    @Test
    fun underLimitedCapacityThreeAndFiveKilometreRingsBehaveTheSame() {
        // The paper's logistics point: the ring you can declare is not the ring you can cull.
        val scenario = Scenario.default()
        val ring3 = Runs.runFixedPolicy(scenario, Policy.ring(3.0, 20))
        val ring5 = Runs.runFixedPolicy(scenario, Policy.ring(5.0, 20))
        assertEquals(ring3.farmsLost, ring5.farmsLost)
        assertEquals(ring3.farmsEverInfected, ring5.farmsEverInfected)
    }

    @Test
    fun zeroCapacityMeansNoCullingAtAll() {
        val summary = Runs.runFixedPolicy(
            Scenario.default(),
            Policy(cullDetected = true, ringRadiusKm = 5.0, weeklyCullCapacity = 0),
        )
        assertEquals(0, summary.farmsCulled)
    }
}
