package com.dragule.outbreakcommand.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/**
 * One light colour scheme on every platform: a deep teal accent on warm neutral surfaces, so that
 * the status colours of the map (red, black, amber, purple) are the only strong colours on screen.
 */
private val OutbreakColors = lightColorScheme(
    primary = Color(0xFF0B5D5E),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFCDE8E5),
    onPrimaryContainer = Color(0xFF00201F),
    secondary = Color(0xFF4A6362),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFCCE8E6),
    onSecondaryContainer = Color(0xFF051F1F),
    background = Color(0xFFFAFAF7),
    onBackground = Color(0xFF1A1C1B),
    surface = Color(0xFFFAFAF7),
    onSurface = Color(0xFF1A1C1B),
    surfaceVariant = Color(0xFFE3E7E5),
    onSurfaceVariant = Color(0xFF424846),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF4F5F2),
    surfaceContainer = Color(0xFFEEF0EC),
    surfaceContainerHigh = Color(0xFFE9EBE7),
    surfaceContainerHighest = Color(0xFFE3E6E1),
    outline = Color(0xFF727977),
    outlineVariant = Color(0xFFC2C8C5),
)

@Composable
fun OutbreakTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = OutbreakColors, content = content)
}
