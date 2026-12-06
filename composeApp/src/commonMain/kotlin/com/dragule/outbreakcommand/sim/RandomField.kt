package com.dragule.outbreakcommand.sim

import kotlin.random.Random

/**
 * Common random numbers: one uniform draw per (day, farm), generated up front from the seed.
 *
 * Because every policy is evaluated against the same draws, the debrief's counterfactual
 * runs ("what if I had done nothing?") differ from the player's game only through the
 * decisions taken, not through luck. This is the common-random-numbers technique used in
 * simulation studies to reduce variance between compared scenarios.
 *
 * Kotlin's seeded [Random] produces the same sequence on every platform, so a seed gives the
 * same epidemic on Android and on desktop.
 */
class RandomField(seed: Int, val days: Int, val farms: Int) {
    private val draws: DoubleArray = DoubleArray(days * farms).also { arr ->
        val rng = Random(seed)
        for (k in arr.indices) arr[k] = rng.nextDouble()
    }

    /** Uniform(0,1) draw for [farm] on [day]. */
    fun draw(day: Int, farm: Int): Double {
        require(day in 0 until days) { "day $day outside pre-generated range 0 until $days" }
        return draws[day * farms + farm]
    }
}
