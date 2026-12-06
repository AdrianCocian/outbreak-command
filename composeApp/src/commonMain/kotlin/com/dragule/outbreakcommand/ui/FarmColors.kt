package com.dragule.outbreakcommand.ui

import androidx.compose.ui.graphics.Color

/** Colours shared by the map, the curve and the legend. */
object FarmColors {
    val susceptible: Color = Color(0xFFBDBDBD)
    val latent: Color = Color(0xFFFFC107)
    val infectious: Color = Color(0xFFFF7043)
    val detected: Color = Color(0xFFD32F2F)
    val culled: Color = Color(0xFF212121)
    val depopulated: Color = Color(0xFF6D4C41)

    /** Risk map: farms whose local reproduction number is above or below 1. */
    val highRisk: Color = Color(0xFF7E57C2)
    val lowRisk: Color = Color(0xFFB2DFDB)

    val county: Color = Color(0xFFF5F5F5)
    val cluster: Color = Color(0x14000000)
    val cullingZone: Color = Color(0xFFD32F2F)
    val axis: Color = Color(0xFF9E9E9E)
}
