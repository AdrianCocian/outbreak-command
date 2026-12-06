package com.dragule.outbreakcommand

import com.dragule.outbreakcommand.sim.Kernel
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class KernelTest {
    private val kernel = Kernel.BOENDER_2007

    private fun assertWithin(expected: Double, actual: Double, relative: Double, message: String) {
        assertTrue(abs(actual - expected) <= relative * expected, "$message: expected $expected, got $actual")
    }

    @Test
    fun hazardAtZeroEqualsBaseline() {
        assertEquals(kernel.h0PerDay, kernel.hazardPerDay(0.0))
    }

    @Test
    fun hazardMatchesValuesQuotedInBoender2007() {
        // Boender et al. 2007, Results: 2.1e-3 per day at 0 km and 1.6e-3 at 1 km; 6.1e-5 at 10 km follows
        // from the infection probability of 4.6e-4 over 7.5 days that the paper gives for that distance.
        assertWithin(2.1e-3, kernel.hazardPerDay(0.0), 0.02, "h(0 km)")
        assertWithin(1.6e-3, kernel.hazardPerDay(1.0), 0.02, "h(1 km)")
        assertWithin(6.1e-5, kernel.hazardPerDay(10.0), 0.02, "h(10 km)")
    }

    @Test
    fun infectionProbabilityOverSevenAndAHalfDaysMatchesPaper() {
        // Paper: approximately 0.016, 0.012 and 4.6e-4 at 0, 1 and 10 km for a 7.5 d infectious period.
        assertWithin(0.016, kernel.infectionProbability(0.0, 7.5), 0.05, "P(0 km)")
        assertWithin(0.012, kernel.infectionProbability(1.0, 7.5), 0.05, "P(1 km)")
        assertWithin(4.6e-4, kernel.infectionProbability(10.0, 7.5), 0.05, "P(10 km)")
    }

    @Test
    fun hazardDecreasesWithDistance() {
        var previous = kernel.hazardPerDay(0.0)
        for (tenths in 1..300) {
            val h = kernel.hazardPerDay(tenths / 10.0)
            assertTrue(h < previous, "hazard must decrease monotonically")
            previous = h
        }
    }
}
