package com.dragule.outbreakcommand.sim

import com.dragule.outbreakcommand.model.County
import kotlin.math.pow

/**
 * Local reproduction numbers: the quantity behind the risk maps of Boender et al. (2007).
 *
 * R_i is the expected number of farms that farm i infects if it becomes infected while the farms
 * around it are still susceptible. In the paper's model farm i infects farm j with probability
 * 1 - exp(-h(d_ij) * T_i); averaging over a gamma-distributed infectious period T_i with mean T
 * and shape c gives
 *
 *     R_i = sum over j != i of  1 - (1 + h(d_ij) * T / c)^(-c)
 *
 * with T = 7.47 days and c = 11.1, the values the paper uses. A farm with R_i > 1 is high-risk:
 * once infected, it is expected to infect more than one other farm.
 *
 * Ring culling is represented as in the paper's best case: the kernel of the infected farm is set
 * to zero inside the culling radius, so farms within the ring are not counted.
 */
class RiskMap(private val county: County, kernel: Kernel) {
    private val size: Int = county.size

    /** Probability that farm i, once infected, infects farm j. Symmetric, zero on the diagonal. */
    private val infectionProbability: DoubleArray = DoubleArray(size * size).also { p ->
        for (i in 0 until size) {
            for (j in i + 1 until size) {
                val value = pairProbability(kernel, county.distanceKm(i, j))
                p[i * size + j] = value
                p[j * size + i] = value
            }
        }
    }

    /**
     * R_i for every farm, with a best-case culling ring of [ringRadiusKm] around each infected farm.
     *
     * Farms for which [isPresent] is false count neither as sources nor as targets (their entry
     * is 0). The game uses this to redraw the map as farms are culled or die out.
     */
    fun reproductionNumbers(ringRadiusKm: Double = 0.0, isPresent: (Int) -> Boolean = { true }): DoubleArray {
        val present = BooleanArray(size) { isPresent(it) }
        return DoubleArray(size) { i ->
            var sum = 0.0
            if (present[i]) {
                for (j in 0 until size) {
                    if (j != i && present[j] && county.distanceKm(i, j) > ringRadiusKm) {
                        sum += infectionProbability[i * size + j]
                    }
                }
            }
            sum
        }
    }

    companion object {
        /** Mean infectious period of the 241 infected farms of the 2003 epidemic, in days (paper). */
        const val MEAN_INFECTIOUS_DAYS: Double = 7.47

        /** Shape parameter of the gamma-distributed infectious period (paper). */
        const val INFECTIOUS_PERIOD_SHAPE: Double = 11.1

        /** Above this value an infected farm is expected to infect more than one other farm. */
        const val THRESHOLD: Double = 1.0

        /** Probability that an infected farm infects a farm at [distanceKm] during its infectious period. */
        fun pairProbability(kernel: Kernel, distanceKm: Double): Double {
            val hazardTimesMean = kernel.hazardPerDay(distanceKm) * MEAN_INFECTIOUS_DAYS
            return 1.0 - (1.0 + hazardTimesMean / INFECTIOUS_PERIOD_SHAPE).pow(-INFECTIOUS_PERIOD_SHAPE)
        }
    }
}
