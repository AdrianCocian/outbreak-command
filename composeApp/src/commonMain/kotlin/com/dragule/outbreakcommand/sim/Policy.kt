package com.dragule.outbreakcommand.sim

/** A named weekly culling capacity. */
data class CapacityPreset(val name: String, val farmsPerWeek: Int)

/**
 * What the county veterinarian decides for the coming week.
 *
 * Only two interventions exist, both evaluated in Boender et al. (2007):
 * culling detected farms (which shortens their infectious period) and pre-emptive
 * ring culling at 1, 3 or 5 km around detected farms. Both are limited by a weekly
 * culling capacity, the model's stand-in for teams, equipment and rendering capacity.
 *
 * The capacity presets are the author's assumption, not data; see docs/SCIENCE.md.
 */
data class Policy(val cullDetected: Boolean = true, val ringRadiusKm: Double = 0.0, val weeklyCullCapacity: Int = 50) {
    init {
        require(ringRadiusKm >= 0.0)
        require(weeklyCullCapacity >= 0)
    }

    /** A ring always includes its centre: choosing a radius implies culling detected farms. */
    val effectiveCullDetected: Boolean
        get() = cullDetected || ringRadiusKm > 0.0

    val label: String
        get() = when {
            weeklyCullCapacity == 0 || !effectiveCullDetected -> "Movement ban only, no culling"
            ringRadiusKm > 0.0 -> "Cull detected + ${ringRadiusKm.toInt()} km ring"
            else -> "Cull detected farms only"
        }

    companion object {
        val RING_OPTIONS_KM: List<Double> = listOf(0.0, 1.0, 3.0, 5.0)

        /** More farms per week than the county holds: every ordered cull is carried out at once. */
        const val UNLIMITED_CAPACITY: Int = 1000

        /**
         * Weekly culling capacity presets, farms per week. Assumption; see docs/SCIENCE.md.
         * The last preset is effectively unlimited and reproduces the paper's best case, in which
         * a whole ring is culled before any farm inside it can transmit.
         */
        val CAPACITY_PRESETS: List<CapacityPreset> = listOf(
            CapacityPreset("Limited", 20),
            CapacityPreset("Standard", 50),
            CapacityPreset("Surge", 120),
            CapacityPreset("Unlimited", UNLIMITED_CAPACITY),
        )

        val MOVEMENT_BAN_ONLY: Policy = Policy(cullDetected = false, ringRadiusKm = 0.0, weeklyCullCapacity = 0)

        fun cullDetectedOnly(capacity: Int): Policy =
            Policy(cullDetected = true, ringRadiusKm = 0.0, weeklyCullCapacity = capacity)

        fun ring(radiusKm: Double, capacity: Int): Policy =
            Policy(cullDetected = true, ringRadiusKm = radiusKm, weeklyCullCapacity = capacity)
    }
}
