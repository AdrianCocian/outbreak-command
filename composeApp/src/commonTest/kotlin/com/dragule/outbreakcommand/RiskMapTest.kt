package com.dragule.outbreakcommand

import com.dragule.outbreakcommand.sim.Kernel
import com.dragule.outbreakcommand.sim.RiskMap
import com.dragule.outbreakcommand.sim.Scenario
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class RiskMapTest {
    private val scenario = Scenario.default()
    private val county = scenario.county
    private val riskMap = scenario.riskMap

    private fun highRisk(numbers: DoubleArray): List<Int> = numbers.indices.filter { numbers[it] > RiskMap.THRESHOLD }

    @Test
    fun pairProbabilityIsCloseToThePaperValuesForAFixedInfectiousPeriod() {
        // Paper: about 0.016, 0.012 and 4.6e-4 at 0, 1 and 10 km for a fixed 7.5-day infectious period.
        // A gamma-distributed period with the same mean gives slightly lower values.
        val kernel = Kernel.BOENDER_2007
        assertTrue(abs(RiskMap.pairProbability(kernel, 0.0) - 0.016) <= 0.05 * 0.016)
        assertTrue(abs(RiskMap.pairProbability(kernel, 1.0) - 0.012) <= 0.05 * 0.012)
        assertTrue(abs(RiskMap.pairProbability(kernel, 10.0) - 4.6e-4) <= 0.05 * 4.6e-4)
    }

    @Test
    fun withoutCullingTheDenseClusterIsHighRiskAndTheScatteredFarmsAreNot() {
        val high = highRisk(riskMap.reproductionNumbers())
        assertTrue(high.size > 300, "high-risk farms: ${high.size}")
        assertTrue(high.all { county.isInCluster(it) }, "a scattered farm was classified as high-risk")
    }

    @Test
    fun defaultCountyMatchesTheNumbersQuotedInTheScienceScreen() {
        assertEquals(373, highRisk(riskMap.reproductionNumbers()).size)
        assertEquals(267, highRisk(riskMap.reproductionNumbers(ringRadiusKm = 1.0)).size)
        assertEquals(0, highRisk(riskMap.reproductionNumbers(ringRadiusKm = 3.0)).size)
    }

    @Test
    fun oneKilometreRingLeavesMostHighRiskFarmsHighRisk() {
        // Paper: with 1 km ring culling most high-risk farms remain high-risk.
        val without = highRisk(riskMap.reproductionNumbers()).size
        val withRing = highRisk(riskMap.reproductionNumbers(ringRadiusKm = 1.0)).size
        assertTrue(withRing < without)
        assertTrue(2 * withRing > without, "1 km ring: $withRing of $without high-risk farms remain")
    }

    @Test
    fun fiveKilometreRingLeavesNoHighRiskFarm() {
        // Paper: 5 km ring culling is fully effective in the best case.
        assertEquals(0, highRisk(riskMap.reproductionNumbers(ringRadiusKm = 5.0)).size)
    }

    @Test
    fun aWiderRingNeverRaisesAReproductionNumber() {
        val rings = listOf(0.0, 1.0, 3.0, 5.0).map { riskMap.reproductionNumbers(ringRadiusKm = it) }
        for (i in 0 until county.size) {
            for (k in 1 until rings.size) {
                assertTrue(rings[k][i] <= rings[k - 1][i] + 1e-12)
            }
        }
    }

    @Test
    fun removedFarmsAreNeitherSourcesNorTargets() {
        val all = riskMap.reproductionNumbers()
        val evenOnly = riskMap.reproductionNumbers { it % 2 == 0 }
        for (i in 0 until county.size) {
            if (i % 2 == 0) {
                assertTrue(evenOnly[i] < all[i], "removing neighbours must lower R of farm $i")
            } else {
                assertEquals(0.0, evenOnly[i])
            }
        }
        assertTrue(riskMap.reproductionNumbers { false }.all { it == 0.0 })
    }
}
