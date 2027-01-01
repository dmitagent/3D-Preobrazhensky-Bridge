package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val BridgeColorScheme = darkColorScheme(
    primary = SunsetAmber,
    onPrimary = SlateVoid,
    primaryContainer = SunsetAmberContainer,
    onPrimaryContainer = SunsetAmberLight,
    secondary = DnieperCyan,
    onSecondary = SlateVoid,
    secondaryContainer = DnieperCyanContainer,
    onSecondaryContainer = DnieperCyan,
    tertiary = StressMedium,
    background = SlateVoid,
    onBackground = TextPrimary,
    surface = SlateSurface,
    onSurface = TextPrimary,
    surfaceVariant = SlateSurfaceHigh,
    onSurfaceVariant = TextSecondary,
    outline = GlassBorder,
    outlineVariant = GlassBorder,
)

private val BridgeShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun PreobrazhenskyBridgeTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = BridgeColorScheme,
        typography = Typography,
        shapes = BridgeShapes,
        content = content,
    )
}
