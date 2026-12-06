package com.dragule.outbreakcommand.sim

import kotlin.math.exp
import kotlin.math.pow

/**
 * Distance-dependent transmission kernel between farms.
 *
 * h(r) = h0 / (1 + (r / r0)^alpha)
 *
 * This is the three-parameter logistic form that Boender et al. (2007) estimated by
 * maximum likelihood from the 2003 H7N7 epidemic in the Netherlands
 * (PLoS Comput Biol 3(4): e71, doi:10.1371/journal.pcbi.0030071).
 * h(r) is the infection hazard per day that one infectious farm poses to a
 * susceptible farm at distance r km.
 */
data class Kernel(val h0PerDay: Double, val r0Km: Double, val alpha: Double) {
    /** Hazard per day from one infectious farm at [distanceKm]. */
    fun hazardPerDay(distanceKm: Double): Double = h0PerDay / (1.0 + (distanceKm / r0Km).pow(alpha))

    /** Probability that a farm at [distanceKm] is infected over [infectiousDays] by one infectious farm. */
    fun infectionProbability(distanceKm: Double, infectiousDays: Double): Double =
        1.0 - exp(-hazardPerDay(distanceKm) * infectiousDays)

    companion object {
        /**
         * The kernel of Boender et al. (2007), reproduced from the values in the paper's Results:
         * 2.1e-3 per day next to an infected farm, 1.6e-3 per day at 1 km, and an infection
         * probability of 4.6e-4 at 10 km over 7.5 days, which corresponds to 6.1e-5 per day.
         * The three constants were calculated so that the kernel passes through those three values.
         * The fitted parameters and their confidence intervals are in the paper's Table 1, which is
         * published as an image; see docs/SCIENCE.md.
         */
        val BOENDER_2007: Kernel = Kernel(h0PerDay = 0.0021, r0Km = 1.774, alpha = 2.029)
    }
}
