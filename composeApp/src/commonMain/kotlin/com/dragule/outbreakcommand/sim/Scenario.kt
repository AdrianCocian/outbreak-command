package com.dragule.outbreakcommand.sim

import com.dragule.outbreakcommand.model.County
import kotlin.random.Random

/**
 * Everything that defines one playable outbreak: the county, the kernel, the timing
 * parameters, the index case and the pre-generated random draws. Two scenarios built
 * from the same seed are identical on every platform.
 */
class Scenario(val seed: Int, val county: County, val kernel: Kernel, val params: SimParams) {
    private val field = RandomField(seed = seed * 31 + 17, days = params.totalDays, farms = county.size)

    val simulator: Simulator = Simulator(county, kernel, params, field)

    /** Local reproduction numbers of this county, computed the first time the risk map is shown. */
    val riskMap: RiskMap by lazy { RiskMap(county, kernel) }

    /**
     * The first infected farm: chosen from the seed among farms in the inner part of the dense
     * cluster (within 60% of the cluster radius), so every scenario starts in the poultry-dense heart
     * of the county where the paper locates the real epidemic risk.
     */
    val indexFarm: Int = run {
        val p = county.params
        val inner = (0 until county.size).filter {
            val f = county.farms[it]
            val dx = f.xKm - p.clusterCenterXKm
            val dy = f.yKm - p.clusterCenterYKm
            dx * dx + dy * dy <= (INDEX_CASE_RADIUS_FRACTION * p.clusterRadiusKm).let { r -> r * r }
        }
        require(inner.isNotEmpty()) { "county has no farms near the cluster centre" }
        inner[Random(seed + 101).nextInt(inner.size)]
    }

    /** Simulation day on which play starts: the day the outbreak is recognised. */
    val startDay: Int
        get() = params.recognitionDay

    /** State at the start of play: one or more farms detected, hidden infections present. */
    fun initialState(): EpidemicState = simulator.preRoll(EpidemicState.initial(county.size, indexFarm))

    /** Number of completed weekly turns represented by [state]. */
    fun weekOf(state: EpidemicState): Int = (state.day - startDay) / params.daysPerWeek

    companion object {
        /**
         * Chosen after scanning seeds 1-40: under "cull detected farms only" this outbreak grows to
         * about 220 infected farms, a 1 km ring lowers infections but loses more farms overall, and a
         * 3 km ring beats the 1 km ring on both counts, so the first game shows the trade-offs clearly.
         */
        const val DEFAULT_SEED: Int = 22
        private const val INDEX_CASE_RADIUS_FRACTION: Double = 0.6

        fun default(seed: Int = DEFAULT_SEED, params: SimParams = SimParams()): Scenario = Scenario(
            seed = seed,
            county = County.generate(seed),
            kernel = Kernel.BOENDER_2007,
            params = params,
        )
    }
}
