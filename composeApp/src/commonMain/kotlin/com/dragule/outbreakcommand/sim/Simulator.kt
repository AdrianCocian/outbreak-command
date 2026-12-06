package com.dragule.outbreakcommand.sim

import com.dragule.outbreakcommand.model.County
import com.dragule.outbreakcommand.model.FarmStatus
import kotlin.math.exp

/**
 * Discrete-time, farm-level, stochastic spatial transmission model.
 *
 * Each day, every susceptible farm j receives a force of infection
 * lambda_j = sum over infectious farms i of h(d_ij), and is infected with probability
 * 1 - exp(-lambda_j), using the pre-generated draw for (day, j). This is the
 * daily-step form of the model Boender et al. (2007) fitted to the 2003 Dutch epidemic.
 *
 * Culling happens once per week, at the start of the turn, under the weekly capacity.
 */
class Simulator(val county: County, val kernel: Kernel, val params: SimParams, private val field: RandomField) {
    /** h(d_ij) for every farm pair, computed once; the daily step then only sums. */
    private val hazard: DoubleArray = DoubleArray(county.size * county.size).also { h ->
        val n = county.size
        for (i in 0 until n) {
            for (j in 0 until n) {
                h[i * n + j] = if (i == j) 0.0 else kernel.hazardPerDay(county.distanceKm(i, j))
            }
        }
    }

    /** Advances the epidemic by one day: age-based transitions, then transmission. */
    fun stepDay(state: EpidemicState): EpidemicState {
        val next = state.mutableCopy(day = state.day + 1)
        val day = next.day
        val n = county.size

        for (i in 0 until n) {
            val age = day - next.infectionDay[i]
            if (next.status(i) == FarmStatus.LATENT && age >= params.latentDays) {
                next.set(i, FarmStatus.INFECTIOUS)
            }
            if (next.status(i) == FarmStatus.INFECTIOUS && age >= params.detectionDay) {
                next.set(i, FarmStatus.DETECTED)
                next.detectionDay[i] = day
            }
            if (next.status(i).isInfectious && age >= params.uncontrolledInfectiousDays) {
                next.set(i, FarmStatus.DEPOPULATED)
            }
        }

        val sources = IntArray(n)
        var sourceCount = 0
        for (i in 0 until n) {
            if (next.status(i).isInfectious) {
                sources[sourceCount++] = i
            }
        }
        if (sourceCount == 0) return next.build()

        for (j in 0 until n) {
            if (next.status(j) != FarmStatus.SUSCEPTIBLE) continue
            var lambda = 0.0
            for (k in 0 until sourceCount) {
                lambda += hazard[sources[k] * n + j]
            }
            val probability = 1.0 - exp(-lambda)
            if (field.draw(day, j) < probability) {
                next.set(j, FarmStatus.LATENT)
                next.infectionDay[j] = day
            }
        }
        return next.build()
    }

    /**
     * Executes the week's culling under [policy], within the weekly capacity.
     *
     * Order of priority: detected farms (earliest detection first), then farms inside the
     * ring around every farm ever detected, nearest to a detected farm first. Rings persist
     * until completed, so a ring started in one week is finished in later weeks if capacity allows.
     * Farms with hidden infections inside a ring are culled like any other: this is exactly
     * how pre-emptive culling removes infections nobody has seen yet.
     */
    fun applyCulling(state: EpidemicState, policy: Policy): EpidemicState {
        var capacity = policy.weeklyCullCapacity
        if (capacity <= 0 || !policy.effectiveCullDetected) return state
        val next = state.mutableCopy(day = state.day)
        val n = county.size

        val detected = (0 until n)
            .filter { next.status(it) == FarmStatus.DETECTED }
            .sortedWith(compareBy({ next.detectionDay[it] }, { it }))
        for (i in detected) {
            if (capacity == 0) break
            cull(next, i)
            capacity--
        }

        if (policy.ringRadiusKm > 0.0 && capacity > 0) {
            val centres = (0 until n).filter { next.detectionDay[it] != EpidemicState.NONE }
            val nearestCentreKm = HashMap<Int, Double>()
            for (c in centres) {
                for (j in 0 until n) {
                    if (j == c) continue
                    val status = next.status(j)
                    if (status == FarmStatus.CULLED || status == FarmStatus.DETECTED) continue
                    val d = county.distanceKm(c, j)
                    if (d <= policy.ringRadiusKm) {
                        val previous = nearestCentreKm[j]
                        if (previous == null || d < previous) nearestCentreKm[j] = d
                    }
                }
            }
            val ordered = nearestCentreKm.entries.sortedWith(compareBy({ it.value }, { it.key }))
            for (entry in ordered) {
                if (capacity == 0) break
                cull(next, entry.key)
                capacity--
            }
        }
        return next.build()
    }

    /** One player turn: cull under the policy, then simulate seven days. */
    fun advanceWeek(state: EpidemicState, policy: Policy): EpidemicState {
        var s = applyCulling(state, policy)
        repeat(params.daysPerWeek) { s = stepDay(s) }
        return s
    }

    /** Silent spread from the infection of the index case until the outbreak is recognised. */
    fun preRoll(initial: EpidemicState): EpidemicState {
        var s = initial
        repeat(params.recognitionDay) { s = stepDay(s) }
        return s
    }

    private fun cull(builder: EpidemicState.Builder, farm: Int) {
        builder.set(farm, FarmStatus.CULLED)
        builder.cullDay[farm] = builder.day
    }
}
