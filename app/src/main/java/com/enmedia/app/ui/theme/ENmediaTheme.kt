package com.enmedia.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

object ENColors {
    val BgVoid = Color(0xFF000000)
    val BgCard = Color(0xFF0E0E10)
    val BgInput = Color(0xFF070708)
    val BgElevated = Color(0xFF18181C)
    val BgDock = Color(0xE00C0C0E)
    val BgTabActive = Color(0xFF1B1B20)

    val BorderSubtle = Color(0x14FFFFFF)
    val BorderStrong = Color(0x29FFFFFF)

    val TextPrimary = Color(0xFFF5F5F7)
    val TextSecondary = Color(0xFF9E9EA6)
    val TextMuted = Color(0xFF63636B)

    val InkCta = Color(0xFFF5F5F7)
    val InkCtaText = Color(0xFF060607)

    val AccentGreen = Color(0xFF32D583)
    val AccentGreenDim = Color(0x2432D583)
    val AccentAmber = Color(0xFFE8B86D)
    val AccentAmberDim = Color(0x24E8B86D)
    val AccentMint = Color(0xFF5CE1A8)
    val AccentMintDim = Color(0x245CE1A8)
    val AccentRed = Color(0xFFFF4D4F)
    val AccentRedDim = Color(0x24FF4D4F)
}

private val ENColorScheme = darkColorScheme(
    primary = ENColors.InkCta,
    onPrimary = ENColors.InkCtaText,
    background = ENColors.BgVoid,
    onBackground = ENColors.TextPrimary,
    surface = ENColors.BgCard,
    onSurface = ENColors.TextPrimary,
    surfaceVariant = ENColors.BgElevated,
    onSurfaceVariant = ENColors.TextSecondary,
    error = ENColors.AccentRed
)

@Composable
fun ENmediaTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = ENColorScheme,
        content = content
    )
}
