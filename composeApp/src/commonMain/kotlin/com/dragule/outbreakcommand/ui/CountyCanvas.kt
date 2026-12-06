package com.dragule.outbreakcommand.ui

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import com.dragule.outbreakcommand.model.County
import com.dragule.outbreakcommand.model.FarmStatus
import com.dragule.outbreakcommand.sim.EpidemicState

/**
 * The county map: every farm as a dot coloured by status.
 *
 * During play ([reveal] = false) hidden infections look like susceptible farms.
 * In the debrief ([reveal] = true) latent and infectious farms are shown in amber and orange.
 * Drawn entirely with the shared Compose Canvas API, so the same code runs on every target.
 */
@Composable
fun CountyCanvas(
    county: County,
    state: EpidemicState,
    reveal: Boolean,
    ringRadiusKm: Double,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val p = county.params
        val widthKm = p.widthKm.toFloat()
        val heightKm = p.heightKm.toFloat()
        val scale = minOf(size.width / widthKm, size.height / heightKm)
        val offsetX = (size.width - widthKm * scale) / 2f
        val offsetY = (size.height - heightKm * scale) / 2f

        fun px(xKm: Double): Float = offsetX + xKm.toFloat() * scale
        fun py(yKm: Double): Float = offsetY + yKm.toFloat() * scale

        drawRect(
            color = FarmColors.county,
            topLeft = Offset(offsetX, offsetY),
            size = Size(widthKm * scale, heightKm * scale),
        )
        drawCircle(
            color = FarmColors.cluster,
            radius = p.clusterRadiusKm.toFloat() * scale,
            center = Offset(px(p.clusterCenterXKm), py(p.clusterCenterYKm)),
        )

        if (ringRadiusKm > 0.0) {
            val ringPx = ringRadiusKm.toFloat() * scale
            for (i in 0 until county.size) {
                if (state.detectionDay[i] != EpidemicState.NONE) {
                    val f = county.farms[i]
                    drawCircle(color = FarmColors.ring, radius = ringPx, center = Offset(px(f.xKm), py(f.yKm)))
                }
            }
        }

        val dot = (scale * 0.14f).coerceIn(2.5f, 7f)
        for (i in 0 until county.size) {
            val f = county.farms[i]
            val color = colorFor(state.statusOf(i), reveal)
            drawCircle(color = color, radius = dot, center = Offset(px(f.xKm), py(f.yKm)))
        }
    }
}

/** Colour of a farm dot; hidden statuses are drawn as susceptible unless [reveal]. */
fun colorFor(status: FarmStatus, reveal: Boolean): Color = when (status) {
    FarmStatus.SUSCEPTIBLE -> FarmColors.susceptible
    FarmStatus.LATENT -> if (reveal) FarmColors.latent else FarmColors.susceptible
    FarmStatus.INFECTIOUS -> if (reveal) FarmColors.infectious else FarmColors.susceptible
    FarmStatus.DETECTED -> FarmColors.detected
    FarmStatus.CULLED -> FarmColors.culled
    FarmStatus.DEPOPULATED -> FarmColors.depopulated
}
