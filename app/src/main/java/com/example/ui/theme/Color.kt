package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Website-Matched Palette: Vibrant Magenta (#EC0F65 / #C4004C), Soft Ice-Blue (#EDF3FC), & Warm Peach-Cream-Blush Canvas
val SkyCanvasTop = Color(0xFFFFF5E6)
val SkyCanvasMid = Color(0xFFFFF0F4)
val SkyCanvasBottom = Color(0xFFFCE7EF)

val ObsidianBlack = Color(0xFFEC0F65)
val MidnightSurface = Color(0xFFFFFFFF)
val CardSurface = Color(0xFFFFFFFF)
val CardSurfaceElevated = Color(0xFFEDF3FC)
val SoftIceBlueCard = Color(0xFFEDF3FC)
val SoftHeaderBlue = Color(0xFFEEF4FF)
val SoftBlushBg = Color(0xFFFFE8F1)
val BorderStroke = Color(0xFFE2E8F5)

val RoyalPurple = Color(0xFF1D5BF5)
val VioletGlow = Color(0xFF4B0724)
val DeepPurpleContainer = Color(0xFFFFE8F1)

val ElectricBlue = Color(0xFF1D5BF5)
val CyanAccent = Color(0xFFEC0F65)
val DeepBlueContainer = Color(0xFFEDF3FC)

val TextPrimary = Color(0xFF0F172A)
val TextSecondary = Color(0xFF475569)
val TextMuted = Color(0xFF64748B)

val EmeraldSuccess = Color(0xFF169853)
val EmeraldContainer = Color(0xFFDCFCE7)

val AmberPending = Color(0xFFEA580C)
val AmberContainer = Color(0xFFFFF7ED)
val AmberFabGold = Color(0xFFEC0F65)

val CrimsonError = Color(0xFFC4004C)
val CrimsonContainer = Color(0xFFFFE8F1)
val NavActiveCrimson = Color(0xFFEC0F65)

val MenuBlue = Color(0xFF1D5BF5)
val MenuTeal = Color(0xFFEC0F65)
val MenuGreen = Color(0xFF169853)
val MenuOrange = Color(0xFFEA580C)
val MenuPurple = Color(0xFF7C3AED)
val MenuRed = Color(0xFFC4004C)
val TelegramBlue = Color(0xFF0088CC)

val PastelPinkCard = Color(0xFFFFE8F1)
val PastelBlueCard = Color(0xFFEDF3FC)
val PastelMintCard = Color(0xFFE8F9EF)

val BkashPink = Color(0xFFE2136E)
val NagadOrange = Color(0xFFEA580C)

// Core Website-Matched Palette Tokens
val PackagePink = Color(0xFFEC0F65)
val PackagePinkHalo = Color(0xFFFFE8F1)
val PackagePinkHaloBorder = Color(0xFFF8BBD0)
val PackageProfitGreen = Color(0xFF169853)

data class BrandPalette(
    val primaryHex: String = "#EC0F65",
    val primary: Color = Color(0xFFEC0F65),
    val primaryDark: Color = Color(0xFFC4004C),
    val primarySoft: Color = Color(0xFFFFE8F1),
    val primaryBorder: Color = Color(0xFFF8BBD0),
    val primaryGlow: Color = Color(0x47EC0F65)
)

fun parseBrandPalette(rawHex: String?): BrandPalette {
    val clean = rawHex?.trim().orEmpty()
    val validHex = if (Regex("^#[0-9a-fA-F]{6}$").matches(clean)) clean.uppercase() else "#EC0F65"
    val r = validHex.substring(1, 3).toInt(16)
    val g = validHex.substring(3, 5).toInt(16)
    val b = validHex.substring(5, 7).toInt(16)
    val primary = Color(r, g, b)
    val dark = Color((r * 0.78f).toInt().coerceIn(0, 255), (g * 0.78f).toInt().coerceIn(0, 255), (b * 0.78f).toInt().coerceIn(0, 255))
    val soft = Color(
        red = (r * 0.11f + 255f * 0.89f).toInt().coerceIn(0, 255),
        green = (g * 0.11f + 255f * 0.89f).toInt().coerceIn(0, 255),
        blue = (b * 0.11f + 255f * 0.89f).toInt().coerceIn(0, 255)
    )
    val border = Color(
        red = (r * 0.28f + 255f * 0.72f).toInt().coerceIn(0, 255),
        green = (g * 0.28f + 255f * 0.72f).toInt().coerceIn(0, 255),
        blue = (b * 0.28f + 255f * 0.72f).toInt().coerceIn(0, 255)
    )
    val glow = primary.copy(alpha = 0.28f)
    return BrandPalette(
        primaryHex = validHex,
        primary = primary,
        primaryDark = dark,
        primarySoft = soft,
        primaryBorder = border,
        primaryGlow = glow
    )
}
