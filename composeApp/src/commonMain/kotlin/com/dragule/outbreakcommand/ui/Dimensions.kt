package com.dragule.outbreakcommand.ui

import androidx.compose.ui.unit.dp

/** Sizes shared by the screens, so that the phone and desktop layouts switch at the same widths. */
internal object Dimensions {
    /** From this width on, the game and the debrief use two columns. */
    val wideLayoutMinWidth = 840.dp

    /** From this width on, the top bar shows the app name and full screen titles. */
    val wideTopBarMinWidth = 600.dp

    val screenPadding = 12.dp
    val cardPadding = 12.dp
    val sectionSpacing = 12.dp
}
