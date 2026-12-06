package com.dragule.outbreakcommand.ui

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.unit.dp
import com.dragule.outbreakcommand.model.County
import com.dragule.outbreakcommand.model.FarmStatus
import com.dragule.outbreakcommand.sim.EpidemicState
import com.dragule.outbreakcommand.sim.RiskMap

private const val CULLING_ZONE_ALPHA = 0.16f
private const val DOT_RADIUS_KM = 0.14f
private const val VISIBLE_DOT_SCALE = 1.25f

/**
 * The county map: every farm as a dot coloured by status.
 *
 * During play ([reveal] = false) hidden infections look like susceptible farms.
 * In the debrief ([reveal] = true) latent and infectious farms are shown in amber and orange.
 * With [riskNumbers], farms that look healthy are coloured by their local reproduction number.
 * Drawn entirely with the shared Compose Canvas API, so the same code runs on every target.
 */
@Composable
fun CountyCanvas(
    county: County,
    state: EpidemicState,
    reveal: Boolean,
    ringRadiusKm: Double,
    modifier: Modifier = Modifier,
    riskNumbers: DoubleArray? = null,
) {
    Canvas(modifier = modifier) {
        val params = county.params
        val widthKm = params.widthKm.toFloat()
        val heightKm = params.heightKm.toFloat()
        val scale = minOf(size.width / widthKm, size.height / heightKm)
        val origin = Offset((size.width - widthKm * scale) / 2f, (size.height - heightKm * scale) / 2f)
        val bounds = Rect(origin, Size(widthKm * scale, heightKm * scale))

        fun toCanvas(xKm: Double, yKm: Double): Offset =
            Offset(origin.x + xKm.toFloat() * scale, origin.y + yKm.toFloat() * scale)

        drawRect(color = FarmColors.county, topLeft = bounds.topLeft, size = bounds.size)
        drawCircle(
            color = FarmColors.cluster,
            radius = params.clusterRadiusKm.toFloat() * scale,
            center = toCanvas(params.clusterCenterXKm, params.clusterCenterYKm),
        )

        if (ringRadiusKm > 0.0) {
            val centres = county.farms
                .filter { state.detectionDay[it.id] != EpidemicState.NONE }
                .map { toCanvas(it.xKm, it.yKm) }
            drawCullingZone(centres, ringRadiusKm.toFloat() * scale, bounds)
        }

        val dot = (scale * DOT_RADIUS_KM).coerceIn(2.5.dp.toPx(), 4.5.dp.toPx())
        // Farms that look healthy first, so that detected, culled and died-out farms stay on top.
        for (drawVisible in listOf(false, true)) {
            for (farm in county.farms) {
                val status = state.statusOf(farm.id)
                val standsOut = status.isVisibleToPlayer || (reveal && status.isInfected)
                if (standsOut == drawVisible) {
                    drawCircle(
                        color = farmColor(status, reveal, riskNumbers?.get(farm.id)),
                        radius = if (standsOut) dot * VISIBLE_DOT_SCALE else dot,
                        center = toCanvas(farm.xKm, farm.yKm),
                    )
                }
            }
        }
    }
}

/** Draws the union of all culling rings as one translucent area, clipped to the county. */
private fun DrawScope.drawCullingZone(centres: List<Offset>, radius: Float, bounds: Rect) {
    val canvas = drawContext.canvas
    canvas.saveLayer(bounds, Paint().apply { alpha = CULLING_ZONE_ALPHA })
    clipRect(bounds.left, bounds.top, bounds.right, bounds.bottom) {
        for (centre in centres) {
            drawCircle(color = FarmColors.cullingZone, radius = radius, center = centre)
        }
    }
    canvas.restore()
}

/**
 * Colour of a farm dot. Hidden statuses are drawn as susceptible unless [reveal]; when a local
 * reproduction number is given, farms that look healthy are coloured as high-risk or low-risk.
 */
fun farmColor(status: FarmStatus, reveal: Boolean, riskNumber: Double? = null): Color = when (status) {
    FarmStatus.DETECTED -> FarmColors.detected
    FarmStatus.CULLED -> FarmColors.culled
    FarmStatus.DEPOPULATED -> FarmColors.depopulated
    FarmStatus.LATENT -> if (reveal) FarmColors.latent else healthyLookingColor(riskNumber)
    FarmStatus.INFECTIOUS -> if (reveal) FarmColors.infectious else healthyLookingColor(riskNumber)
    FarmStatus.SUSCEPTIBLE -> healthyLookingColor(riskNumber)
}

private fun healthyLookingColor(riskNumber: Double?): Color = when {
    riskNumber == null -> FarmColors.susceptible
    riskNumber > RiskMap.THRESHOLD -> FarmColors.highRisk
    else -> FarmColors.lowRisk
}
