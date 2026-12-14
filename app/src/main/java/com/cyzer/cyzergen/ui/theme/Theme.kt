package com.cyzer.cyzergen.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

val CyzerGenShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(28.dp)
)

private val DarkColorScheme = darkColorScheme(
    primary = CyzerColors.Accent,
    onPrimary = Color.Black,
    primaryContainer = CyzerColors.Background,
    onPrimaryContainer = CyzerColors.TextPrimary,
    secondary = CyzerColors.Accent,
    background = CyzerColors.Background,
    onBackground = CyzerColors.TextPrimary,
    surface = CyzerColors.Surface,
    onSurface = CyzerColors.TextPrimary,
    surfaceVariant = CyzerColors.SurfaceHighlight,
    outline = CyzerColors.Outline
)

@Composable
fun CyzerGenTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = DarkColorScheme,
        typography = CyzerGenTypography,
        shapes = CyzerGenShapes,
        content = content
    )
}
