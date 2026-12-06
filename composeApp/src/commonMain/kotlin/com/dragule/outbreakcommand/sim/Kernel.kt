package com.dragule.outbreakcommand.sim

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
        1.0 - kotlin.math.exp(-hazardPerDay(distanceKm) * infectiousDays)

    companion object {
        /**
         * Boender et al. (2007). The paper's text gives the kernel value at three distances:
         * 2.1e-3 per day at 0 km, 1.6e-3 per day at 1 km and 6.1e-5 per day at 10 km, and a
         * baseline hazard of 0.0020 per day in the sensitivity analysis. r0 and alpha appear only in
         * Table 1 (an image). The values below are back-calculated from the three quoted rates;
         * replace them with the Table 1 estimates once read from the paper (one line to change).
         */
        val BOENDER_2007: Kernel = Kernel(h0PerDay = 0.0021, r0Km = 1.774, alpha = 2.029)
    }
}
