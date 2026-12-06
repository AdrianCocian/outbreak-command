package com.dragule.outbreakcommand.model

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

/**
 * Parameters of the synthetic county.
 *
 * The defaults reproduce the two farm densities reported by Boender et al. (2007) for
 * the Netherlands: about 3.8 farms/km2 in the high-risk poultry-dense area and about
 * 0.5 farms/km2 elsewhere, with a critical density of 2.9 farms/km2. The cluster is
 * therefore above the epidemic threshold and the scattered farms are below it.
 */
data class CountyParams(
    val widthKm: Double = 20.0,
    val heightKm: Double = 20.0,
    val clusterCenterXKm: Double = 10.0,
    val clusterCenterYKm: Double = 10.0,
    val clusterRadiusKm: Double = 5.7,
    val clusterFarms: Int = 400,
    val scatteredFarms: Int = 150,
) {
    val clusterAreaKm2: Double
        get() = PI * clusterRadiusKm * clusterRadiusKm

    val clusterDensityPerKm2: Double
        get() = clusterFarms / clusterAreaKm2

    val scatteredDensityPerKm2: Double
        get() = scatteredFarms / (widthKm * heightKm - clusterAreaKm2)
}

/**
 * The farm population and the pre-computed pairwise distance matrix.
 *
 * All computation is pure Kotlin so that it runs unchanged on every target.
 */
class County(val farms: List<Farm>, val params: CountyParams) {
    val size: Int = farms.size

    private val distances: DoubleArray = DoubleArray(size * size).also { d ->
        for (i in 0 until size) {
            for (j in i + 1 until size) {
                val dx = farms[i].xKm - farms[j].xKm
                val dy = farms[i].yKm - farms[j].yKm
                val dist = sqrt(dx * dx + dy * dy)
                d[i * size + j] = dist
                d[j * size + i] = dist
            }
        }
    }

    /** Euclidean distance in km between two farms. */
    fun distanceKm(i: Int, j: Int): Double = distances[i * size + j]

    /** True if the farm lies inside the dense cluster. */
    fun isInCluster(i: Int): Boolean {
        val dx = farms[i].xKm - params.clusterCenterXKm
        val dy = farms[i].yKm - params.clusterCenterYKm
        return sqrt(dx * dx + dy * dy) <= params.clusterRadiusKm
    }

    /** Indices of all farms (other than [center]) within [radiusKm] of [center]. */
    fun farmsWithin(center: Int, radiusKm: Double): List<Int> = (0 until size).filter {
        it != center &&
            distanceKm(center, it) <= radiusKm
    }

    companion object {
        /**
         * Generates a county from a seed: [CountyParams.clusterFarms] farms uniformly inside the
         * cluster disc and [CountyParams.scatteredFarms] farms uniformly outside it.
         * The same seed always yields the same county on every platform.
         */
        fun generate(seed: Int, params: CountyParams = CountyParams()): County {
            val rng = Random(seed)
            val farms = ArrayList<Farm>(params.clusterFarms + params.scatteredFarms)
            repeat(params.clusterFarms) {
                // Uniform point in a disc: radius ~ R * sqrt(u), angle ~ 2*pi*v.
                val r = params.clusterRadiusKm * sqrt(rng.nextDouble())
                val theta = 2.0 * PI * rng.nextDouble()
                farms += Farm(
                    id = farms.size,
                    xKm = params.clusterCenterXKm + r * cos(theta),
                    yKm = params.clusterCenterYKm + r * sin(theta),
                )
            }
            var placed = 0
            while (placed < params.scatteredFarms) {
                val x = rng.nextDouble() * params.widthKm
                val y = rng.nextDouble() * params.heightKm
                val dx = x - params.clusterCenterXKm
                val dy = y - params.clusterCenterYKm
                if (sqrt(dx * dx + dy * dy) > params.clusterRadiusKm) {
                    farms += Farm(id = farms.size, xKm = x, yKm = y)
                    placed++
                }
            }
            return County(farms, params)
        }
    }
}
