package com.shivam.aegis.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val AegisDarkScheme = darkColorScheme(
    primary = AegisColors.AppleBlue,
    secondary = AegisColors.AppleGreen,
    tertiary = AegisColors.AppleAmber,
    background = AegisColors.ObsidianBg,
    surface = AegisColors.GroupSurface,
    surfaceVariant = AegisColors.ElevatedGlass,
    onBackground = AegisColors.TextPrimary,
    onSurface = AegisColors.TextPrimary,
    onSurfaceVariant = AegisColors.TextSecondary,
    error = AegisColors.AppleRed
)

@Composable
fun AegisTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = AegisDarkScheme,
        typography = AegisTypography,
        content = content
    )
}
