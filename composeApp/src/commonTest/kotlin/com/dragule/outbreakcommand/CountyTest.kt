package com.dragule.outbreakcommand

import com.dragule.outbreakcommand.model.County
import com.dragule.outbreakcommand.model.CountyParams
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class CountyTest {
    @Test
    fun generatesTheRequestedNumbersOfFarms() {
        val county = County.generate(seed = 1)
        val params = county.params
        assertEquals(params.clusterFarms + params.scatteredFarms, county.size)
        assertEquals(params.clusterFarms, (0 until county.size).count { county.isInCluster(it) })
    }

    @Test
    fun densitiesReproduceBoender2007HighAndLowRiskAreas() {
        // Paper: about 3.8 farms/km2 in the high-risk area, 0.5 farms/km2 elsewhere, critical 2.9.
        val params = CountyParams()
        assertTrue(params.clusterDensityPerKm2 in 3.5..4.2, "cluster density ${params.clusterDensityPerKm2}")
        assertTrue(params.scatteredDensityPerKm2 in 0.4..0.6, "scattered density ${params.scatteredDensityPerKm2}")
    }

    @Test
    fun allFarmsLieInsideTheCounty() {
        val county = County.generate(seed = 3)
        for (farm in county.farms) {
            assertTrue(farm.xKm in 0.0..county.params.widthKm)
            assertTrue(farm.yKm in 0.0..county.params.heightKm)
        }
    }

    @Test
    fun sameSeedGivesSameCounty() {
        val a = County.generate(seed = 42)
        val b = County.generate(seed = 42)
        assertEquals(a.farms, b.farms)
    }

    @Test
    fun differentSeedsGiveDifferentCounties() {
        val a = County.generate(seed = 1)
        val b = County.generate(seed = 2)
        assertTrue(a.farms != b.farms)
    }

    @Test
    fun distanceMatrixIsSymmetricWithZeroDiagonal() {
        val county = County.generate(seed = 5)
        for (i in 0 until county.size step 37) {
            assertEquals(0.0, county.distanceKm(i, i))
            for (j in 0 until county.size step 41) {
                assertTrue(abs(county.distanceKm(i, j) - county.distanceKm(j, i)) < 1e-12)
            }
        }
    }

    @Test
    fun ringSizesMatchThePaperScale() {
        // Paper: at about 4 farms/km2 a 5 km ring holds more than 300 farms (pi * 25 * 4 = 314).
        val county = County.generate(seed = 1)
        val centre = (0 until county.size).minByOrNull {
            val f = county.farms[it]
            val dx = f.xKm - county.params.clusterCenterXKm
            val dy = f.yKm - county.params.clusterCenterYKm
            dx * dx + dy * dy
        }!!
        val within5 = county.farmsWithin(centre, 5.0).size
        val within1 = county.farmsWithin(centre, 1.0).size
        assertTrue(within5 in 250..350, "farms within 5 km: $within5")
        assertTrue(within1 in 5..25, "farms within 1 km: $within1")
    }
}
