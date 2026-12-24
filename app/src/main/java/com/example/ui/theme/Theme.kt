package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val OnlineEarningLightColorScheme = lightColorScheme(
    primary = NavActiveCrimson,
    onPrimary = Color.White,
    primaryContainer = DeepPurpleContainer,
    onPrimaryContainer = VioletGlow,
    secondary = RoyalPurple,
    onSecondary = Color.White,
    secondaryContainer = CrimsonContainer,
    onSecondaryContainer = CrimsonError,
    tertiary = RoyalPurple,
    onTertiary = Color.White,
    background = SkyCanvasMid,
    onBackground = TextPrimary,
    surface = MidnightSurface,
    onSurface = TextPrimary,
    surfaceVariant = CardSurfaceElevated,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = CardSurface,
    surfaceContainer = CardSurfaceElevated,
    surfaceContainerHigh = Color(0xFFFCE7F0),
    outline = BorderStroke,
    outlineVariant = BorderStroke.copy(alpha = 0.65f),
    error = CrimsonError,
    onError = Color.White,
    errorContainer = CrimsonContainer,
    onErrorContainer = CrimsonError
)

val AppShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun TamimEarningTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = OnlineEarningLightColorScheme,
        typography = AppTypography,
        shapes = AppShapes,
        content = content
    )
}
