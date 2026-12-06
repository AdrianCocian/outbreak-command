package com.dragule.outbreakcommand.model

/**
 * A commercial poultry farm on a flat county map. Coordinates are kilometres.
 *
 * Farms are the individual units of the model, exactly as in Boender et al. (2007):
 * they differ only by location and infection status.
 */
data class Farm(val id: Int, val xKm: Double, val yKm: Double)

/**
 * Epidemiological status of a farm.
 *
 * LATENT and INFECTIOUS farms are invisible to the player during play ("fog of war");
 * the player only sees DETECTED, CULLED and DEPOPULATED farms. Everything is revealed in the debrief.
 *
 * DEPOPULATED means the flock died out without official culling: the farm is no longer
 * infectious. It only occurs when culling capacity was insufficient or absent.
 */
enum class FarmStatus {
    SUSCEPTIBLE,
    LATENT,
    INFECTIOUS,
    DETECTED,
    CULLED,
    DEPOPULATED,
    ;

    /** True for farms that can transmit infection to neighbours. */
    val isInfectious: Boolean
        get() = this == INFECTIOUS || this == DETECTED

    /** True for farms that currently carry infection, detected or not. */
    val isInfected: Boolean
        get() = this == LATENT || this == INFECTIOUS || this == DETECTED

    /** True for farms the player can see as affected. */
    val isVisibleToPlayer: Boolean
        get() = this == DETECTED || this == CULLED || this == DEPOPULATED
}
