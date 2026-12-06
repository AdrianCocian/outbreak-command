package com.dragule.outbreakcommand.sim

import com.dragule.outbreakcommand.model.FarmStatus

/**
 * Immutable snapshot of the epidemic on one simulated day.
 *
 * Arrays are indexed by farm id. Day numbers count from the start of the silent pre-roll
 * (day 0 = infection of the index case); [NONE] marks "never happened".
 */
class EpidemicState(
    val day: Int,
    private val statusCode: IntArray,
    val infectionDay: IntArray,
    val detectionDay: IntArray,
    val cullDay: IntArray,
) {
    val size: Int
        get() = statusCode.size

    fun statusOf(farm: Int): FarmStatus = FarmStatus.entries[statusCode[farm]]

    fun count(status: FarmStatus): Int = statusCode.count { it == status.ordinal }

    /** Farms that currently carry infection, whether or not the player can see them. */
    val activeInfections: Int
        get() = statusCode.count { FarmStatus.entries[it].isInfected }

    /** Farms that have ever been infected, including those later culled. */
    val everInfected: Int
        get() = infectionDay.count { it != NONE }

    val culled: Int
        get() = cullDay.count { it != NONE }

    /** Farms whose flock died out without being culled. */
    val depopulated: Int
        get() = count(FarmStatus.DEPOPULATED)

    /** Culled farms that were never infected: the cost of pre-emptive culling. */
    val culledUninfected: Int
        get() = (0 until size).count { cullDay[it] != NONE && infectionDay[it] == NONE }

    val cumulativeDetections: Int
        get() = detectionDay.count { it != NONE }

    /** The epidemic is over when no farm carries infection any more. */
    val isOver: Boolean
        get() = activeInfections == 0

    /** Mutable working copy used by the simulator; never exposed. */
    internal fun mutableCopy(day: Int): Builder =
        Builder(day, statusCode.copyOf(), infectionDay.copyOf(), detectionDay.copyOf(), cullDay.copyOf())

    internal class Builder(
        val day: Int,
        val statusCode: IntArray,
        val infectionDay: IntArray,
        val detectionDay: IntArray,
        val cullDay: IntArray,
    ) {
        fun status(farm: Int): FarmStatus = FarmStatus.entries[statusCode[farm]]

        fun set(farm: Int, status: FarmStatus) {
            statusCode[farm] = status.ordinal
        }

        fun build(): EpidemicState = EpidemicState(day, statusCode, infectionDay, detectionDay, cullDay)
    }

    companion object {
        const val NONE: Int = Int.MIN_VALUE

        /** All farms susceptible, except [indexFarm] infected (latent) on day 0. */
        fun initial(size: Int, indexFarm: Int): EpidemicState {
            val status = IntArray(size) { FarmStatus.SUSCEPTIBLE.ordinal }
            val infection = IntArray(size) { NONE }
            status[indexFarm] = FarmStatus.LATENT.ordinal
            infection[indexFarm] = 0
            return EpidemicState(
                day = 0,
                statusCode = status,
                infectionDay = infection,
                detectionDay = IntArray(size) { NONE },
                cullDay = IntArray(size) { NONE },
            )
        }
    }
}
