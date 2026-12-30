package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

val LocalBrandPalette = staticCompositionLocalOf { BrandPalette() }

private fun buildLightColorScheme(brand: BrandPalette) = lightColorScheme(
    primary = brand.primary,
    onPrimary = Color.White,
    primaryContainer = brand.primarySoft,
    onPrimaryContainer = brand.primaryDark,
    secondary = RoyalPurple,
    onSecondary = Color.White,
    secondaryContainer = brand.primarySoft,
    onSecondaryContainer = brand.primaryDark,
    tertiary = EmeraldSuccess,
    onTertiary = Color.White,
    background = SkyCanvasMid,
    onBackground = TextPrimary,
    surface = MidnightSurface,
    onSurface = TextPrimary,
    surfaceVariant = SoftIceBlueCard,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = CardSurface,
    surfaceContainer = SoftIceBlueCard,
    surfaceContainerHigh = brand.primarySoft,
    outline = BorderStroke,
    outlineVariant = BorderStroke.copy(alpha = 0.7f),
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
    primaryHex: String? = "#EC0F65",
    content: @Composable () -> Unit
) {
    val brandPalette = remember(primaryHex) { parseBrandPalette(primaryHex) }
    val colorScheme = remember(brandPalette) { buildLightColorScheme(brandPalette) }
    CompositionLocalProvider(LocalBrandPalette provides brandPalette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
            shapes = AppShapes,
            content = content
        )
    }
}
