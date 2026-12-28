package com.lenscraft.studio.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/** Refined Obsidian Studio Palette inspired by DaVinci Resolve & CapCut Pro. */
object StudioColors {
    val BgCanvas = Color(0xFF090A0D)
    val BgSurface = Color(0xFF12141A)
    val BgCard = Color(0xFF191C24)
    val BgElevated = Color(0xFF222734)
    val BorderSubtle = Color(0xFF2A3040)

    val CyanAccent = Color(0xFF19E6F5)
    val VioletAccent = Color(0xFF6E5BFF)
    val CoralRecord = Color(0xFFFF4567)
    val EmeraldSuccess = Color(0xFF10B981)
    val AmberGold = Color(0xFFF59E0B)

    val TextPrimary = Color(0xFFF3F4F6)
    val TextSecondary = Color(0xFF9CA3AF)
    val TextMuted = Color(0xFF6B7280)
}

private val LensCraftDarkScheme = darkColorScheme(
    primary = StudioColors.CyanAccent,
    onPrimary = Color(0xFF041318),
    secondary = StudioColors.VioletAccent,
    onSecondary = Color.White,
    tertiary = StudioColors.CoralRecord,
    background = StudioColors.BgCanvas,
    onBackground = StudioColors.TextPrimary,
    surface = StudioColors.BgSurface,
    onSurface = StudioColors.TextPrimary,
    surfaceVariant = StudioColors.BgCard,
    onSurfaceVariant = StudioColors.TextSecondary,
    outline = StudioColors.BorderSubtle
)

@Composable
fun LensCraftTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = LensCraftDarkScheme,
        content = content
    )
}
