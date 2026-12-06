package com.dragule.outbreakcommand

import com.dragule.outbreakcommand.sim.Interpretation
import com.dragule.outbreakcommand.sim.Policy
import com.dragule.outbreakcommand.sim.Runs
import com.dragule.outbreakcommand.sim.Scenario
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class InterpretationTest {
    @Test
    fun debriefTextMentionsTheKeyNumbersOfTheDefaultOutbreak() {
        val scenario = Scenario.default()
        val yours = Runs.runFixedPolicy(scenario, Policy.ring(3.0, 50), label = "Your decisions")
        val others = Runs.standardComparison(scenario, 50)
        val lines = Interpretation.lines(yours, others)
        val text = lines.joinToString("\n")
        assertTrue(lines.size >= 4, "expected several lines, got ${lines.size}")
        assertTrue(text.contains("Your decisions: ${yours.farmsEverInfected} farms were infected"))
        val none = others.first { it.label == Policy.MOVEMENT_BAN_ONLY.label }
        assertTrue(text.contains("Without any culling, ${none.farmsEverInfected} farms"))
        assertTrue(
            text.contains("3 km and 5 km rings gave identical results"),
            "capacity-bound rings should be explained",
        )

        val unlimited = Policy.UNLIMITED_CAPACITY
        val bestCase = Runs.runFixedPolicy(scenario, Policy.ring(5.0, unlimited), label = "Your decisions")
        val bestCaseText = Interpretation.lines(bestCase, Runs.standardComparison(scenario, unlimited))
            .joinToString("\n")
        assertTrue(bestCaseText.contains("over 1 week,"), "a one-week game should read in the singular")
        assertFalse(bestCaseText.contains("1 weeks"), bestCaseText)
    }

    @Test
    fun oneKilometreRingParadoxIsExplainedWhenItOccurs() {
        val scenario = Scenario.default()
        val others = Runs.standardComparison(scenario, 50)
        val detected = others.first { it.label == Policy.cullDetectedOnly(50).label }
        val ring1 = others.first { it.label == Policy.ring(1.0, 50).label }
        val paradox = ring1.farmsEverInfected < detected.farmsEverInfected && ring1.farmsLost > detected.farmsLost
        val text = Interpretation.lines(detected, others).joinToString("\n")
        assertTrue(text.contains("1 km ring reduced infections") == paradox)
    }
}
