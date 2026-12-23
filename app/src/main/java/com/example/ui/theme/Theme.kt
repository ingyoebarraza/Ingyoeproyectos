package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val Lovex2ColorScheme = darkColorScheme(
    primary = Lovex2Coral,
    onPrimary = Lovex2Bg,
    primaryContainer = Lovex2RoseDeep,
    onPrimaryContainer = Lovex2Ivory,
    secondary = Lovex2Peach,
    onSecondary = Lovex2Bg,
    secondaryContainer = Lovex2CardHigh,
    onSecondaryContainer = Lovex2Blush,
    tertiary = Lovex2Orchid,
    onTertiary = Lovex2Bg,
    background = Lovex2Bg,
    onBackground = Lovex2Ivory,
    surface = Lovex2Surface,
    onSurface = Lovex2Ivory,
    surfaceVariant = Lovex2Card,
    onSurfaceVariant = Lovex2Mauve,
    surfaceContainerLowest = Lovex2BgDeep,
    surfaceContainerLow = Lovex2Bg,
    surfaceContainer = Lovex2Surface,
    surfaceContainerHigh = Lovex2Card,
    surfaceContainerHighest = Lovex2CardHigh,
    outline = Lovex2Outline,
    outlineVariant = Lovex2CardHigh,
    error = Lovex2Error,
    onError = Lovex2Bg,
)

val Lovex2Shapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp),
)

@Composable
fun Lovex2Theme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = Lovex2ColorScheme,
        typography = Lovex2Typography,
        shapes = Lovex2Shapes,
        content = content,
    )
}
