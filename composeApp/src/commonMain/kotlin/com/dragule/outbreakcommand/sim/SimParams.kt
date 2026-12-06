package com.dragule.outbreakcommand.sim

/**
 * Timing parameters of the farm-level infection process.
 *
 * [latentDays] and [detectionDay] follow the assumptions Boender et al. (2007) used to build
 * their infection matrix: a farm is infected 6 days before mortality first rises (so it becomes
 * detectable at day 6), stays latent for 2 days, then is infectious until culled.
 *
 * [recognitionDay] and [uncontrolledInfectiousDays] are the author's assumptions, needed to turn
 * the fitted model into a game, and are labelled as such in the app (see docs/SCIENCE.md).
 */
data class SimParams(
    /** Days between infection and the start of infectiousness. */
    val latentDays: Int = 2,
    /** Days between infection and the mortality signal that makes a farm visible. */
    val detectionDay: Int = 6,
    /**
     * Day on which the outbreak is recognised and play begins. The index case was infected on
     * day 0; the paper notes that detection was "imperfect and slow" in the first week of the
     * 2003 epidemic. Assumption.
     */
    val recognitionDay: Int = 14,
    /**
     * Days after infection at which a farm that was never culled stops being infectious
     * (the flock has died out). Only matters when culling is absent or capacity-limited. Assumption.
     */
    val uncontrolledInfectiousDays: Int = 21,
    /** Length of the game in weekly turns. */
    val maxWeeks: Int = 20,
    val daysPerWeek: Int = 7,
) {
    init {
        require(latentDays >= 0) { "latentDays must be >= 0" }
        require(detectionDay > latentDays) { "detectionDay must be after latentDays" }
        require(recognitionDay >= detectionDay) { "recognitionDay must be >= detectionDay" }
        require(uncontrolledInfectiousDays > detectionDay) { "uncontrolledInfectiousDays must be > detectionDay" }
        require(maxWeeks > 0 && daysPerWeek > 0)
    }

    /** Total simulated days including the silent pre-roll before recognition. */
    val totalDays: Int
        get() = recognitionDay + maxWeeks * daysPerWeek + 1
}
