package com.zelagentic.studio.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// Dark Theme with #0A0E1A background, Emerald (#00E5A0) and Purple (#7C4DFF) accents.
object ZelColors {
    val Background = Color(0xFF0A0E1A)
    val Surface = Color(0xFF121A30)
    val SurfaceHigh = Color(0xFF1A2442)
    val Emerald = Color(0xFF00E5A0)
    val Purple = Color(0xFF7C4DFF)
    val Amber = Color(0xFFFFB74D)
    val Danger = Color(0xFFFF5370)
    val TextPrimary = Color(0xFFE8EEFF)
    val TextMuted = Color(0xFF8A94B8)
    val Border = Color(0x33FFFFFF)
}

private val ZelColorScheme = darkColorScheme(
    primary = ZelColors.Emerald,
    onPrimary = Color(0xFF00110A),
    secondary = ZelColors.Purple,
    onSecondary = Color.White,
    background = ZelColors.Background,
    onBackground = ZelColors.TextPrimary,
    surface = ZelColors.Surface,
    onSurface = ZelColors.TextPrimary,
    surfaceVariant = ZelColors.SurfaceHigh,
    onSurfaceVariant = ZelColors.TextMuted,
    error = ZelColors.Danger
)

@Composable
fun ZelTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = ZelColorScheme, content = content)
}
