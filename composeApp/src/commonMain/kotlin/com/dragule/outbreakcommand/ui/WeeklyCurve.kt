package com.dragule.outbreakcommand.ui

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import com.dragule.outbreakcommand.sim.WeeklyRecord

/**
 * Bar chart of new detections per week (red). With [showTrue], the true number of new
 * infections (orange, narrower bar) is drawn beside each red bar: the debrief's reveal.
 */
@Composable
fun WeeklyCurve(records: List<WeeklyRecord>, maxWeeks: Int, showTrue: Boolean, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val weeks = maxWeeks.coerceAtLeast(1)
        val top = 6f
        val bottom = size.height - 2f
        val plotHeight = bottom - top
        val maxValue = records
            .maxOfOrNull { maxOf(it.newDetections, if (showTrue) it.newInfectionsTrue else 0) }
            ?.coerceAtLeast(1) ?: 1
        val slot = size.width / weeks

        drawLine(
            color = FarmColors.axis,
            start = Offset(0f, bottom),
            end = Offset(size.width, bottom),
            strokeWidth = 1.5f,
        )

        records.forEachIndexed { index, record ->
            val x0 = index * slot
            val detectedHeight = plotHeight * record.newDetections / maxValue
            val barWidth = if (showTrue) slot * 0.4f else slot * 0.7f
            drawRect(
                color = FarmColors.detected,
                topLeft = Offset(x0 + slot * 0.15f, bottom - detectedHeight),
                size = Size(barWidth, detectedHeight),
            )
            if (showTrue) {
                val trueHeight = plotHeight * record.newInfectionsTrue / maxValue
                drawRect(
                    color = FarmColors.infectious,
                    topLeft = Offset(x0 + slot * 0.55f, bottom - trueHeight),
                    size = Size(slot * 0.3f, trueHeight),
                )
            }
        }
    }
}
