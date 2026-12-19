package com.pouya.povia.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

object PoviaColors {
    val Bg = Color(0xFF04130D)
    val BgTop = Color(0xFF0B2A1D)
    val Surface = Color(0xFF0C241A)
    val SurfaceHigh = Color(0xFF123528)
    val Mint = Color(0xFF7CF5C8)
    val MintDeep = Color(0xFF2FBF8E)
    val Text = Color(0xFFE6FFF4)
    val TextDim = Color(0xFF8FB5A4)
    val Warn = Color(0xFFFFB86B)
    val Error = Color(0xFFFF8A8A)
}

private val scheme = darkColorScheme(
    primary = PoviaColors.Mint,
    onPrimary = PoviaColors.Bg,
    secondary = PoviaColors.MintDeep,
    background = PoviaColors.Bg,
    onBackground = PoviaColors.Text,
    surface = PoviaColors.Surface,
    onSurface = PoviaColors.Text,
    surfaceVariant = PoviaColors.SurfaceHigh,
    onSurfaceVariant = PoviaColors.TextDim,
    error = PoviaColors.Error,
    outline = PoviaColors.TextDim
)

@Composable
fun PoviaTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = scheme, typography = Typography(), content = content)
}
