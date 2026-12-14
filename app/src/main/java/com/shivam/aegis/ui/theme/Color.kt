package com.shivam.aegis.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

object AegisColors {
    // Apple OLED & Tonal Elevation Surfaces
    val ObsidianBg = Color(0xFF000000)
    val GroupSurface = Color(0xFF141416)
    val ElevatedGlass = Color(0xFF1E1E22)
    val HairlineDivider = Color(0x1AFFFFFF)

    val SpecularStroke = Brush.verticalGradient(
        colors = listOf(Color(0x2EFFFFFF), Color(0x05FFFFFF))
    )

    // Apple Typography Hierarchy
    val TextPrimary = Color(0xFFF5F5F7)
    val TextSecondary = Color(0xFF86868B)
    val TextTertiary = Color(0xFF515154)

    // iOS Dark Mode System Accents
    val AppleGreen = Color(0xFF32D74B)
    val AppleBlue = Color(0xFF0A84FF)
    val AppleAmber = Color(0xFFFF9F0A)
    val AppleRed = Color(0xFFFF453A)

    // Backwards-compatible aliases used across existing sheets
    val CanvasBackground = ObsidianBg
    val CardSurface = GroupSurface
    val CardSurfacePressed = ElevatedGlass
    val HairlineBorder = HairlineDivider
    val PrimaryText = TextPrimary
    val SecondaryText = TextSecondary
    val MutedText = TextTertiary
    val AccentGreen = AppleGreen
    val AccentBlue = AppleBlue
    val AccentAmber = AppleAmber
    val AccentRed = AppleRed
}
