package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

enum class MembershipVisualMode {
    CORE_FUSION,
    FREE_RED_GLASS,
    PREMIUM_ROYAL_GOLD
}

data class NowGlideAccentPalette(
    val mode: MembershipVisualMode = MembershipVisualMode.CORE_FUSION,
    val primaryGlow: Color = ElectricBlue,
    val secondaryGlow: Color = DeepPurple,
    val goldAccent: Color = MetallicGold,
    val cardSurface: Color = GlassSurface,
    val cardBorder: Color = GlassCardBorder,
    val backgroundTop: Color = ObsidianBlack,
    val backgroundBottom: Color = DeepSpace
)

val LocalNowGlidePalette = staticCompositionLocalOf { NowGlideAccentPalette() }

private val CoreFusionScheme = darkColorScheme(
    primary = ElectricBlue,
    onPrimary = Color.White,
    primaryContainer = Color(0xFF102A63),
    onPrimaryContainer = TextPrimary,
    secondary = DeepPurple,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFF281959),
    onSecondaryContainer = NeonViolet,
    tertiary = MetallicGold,
    onTertiary = ObsidianBlack,
    background = ObsidianBlack,
    onBackground = TextPrimary,
    surface = DeepSpace,
    onSurface = TextPrimary,
    surfaceVariant = Color(0xFF151B30),
    onSurfaceVariant = TextSecondary,
    outline = Color(0x33A7B1CC),
    error = CoralError,
    onError = Color.White
)

private val FreeRedGlassScheme = darkColorScheme(
    primary = CrimsonRed,
    onPrimary = Color.White,
    primaryContainer = Color(0xFF4A101E),
    onPrimaryContainer = Color(0xFFFFD9E0),
    secondary = ElectricBlue,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFF192242),
    onSecondaryContainer = TextPrimary,
    tertiary = DeepPurple,
    onTertiary = Color.White,
    background = ObsidianBlack,
    onBackground = TextPrimary,
    surface = DarkCrimsonSurface,
    onSurface = TextPrimary,
    surfaceVariant = Color(0xFF1F1219),
    onSurfaceVariant = TextSecondary,
    outline = Color(0x3BFF2E55),
    error = CoralError,
    onError = Color.White
)

private val PremiumRoyalGoldScheme = darkColorScheme(
    primary = MetallicGold,
    onPrimary = ObsidianBlack,
    primaryContainer = Color(0xFF3A2D0B),
    onPrimaryContainer = Color(0xFFFFF3C4),
    secondary = ElectricBlue,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFF10244D),
    onSecondaryContainer = ElectricCyan,
    tertiary = DeepPurple,
    onTertiary = Color.White,
    background = ObsidianBlack,
    onBackground = TextPrimary,
    surface = GoldSurface,
    onSurface = TextPrimary,
    surfaceVariant = Color(0xFF1A160B),
    onSurfaceVariant = Color(0xFFE5D8B0),
    outline = Color(0x55FFD54F),
    error = CoralError,
    onError = Color.White
)

private val NowGlideShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(36.dp)
)

@Composable
fun NowGlideTheme(
    visualMode: MembershipVisualMode = MembershipVisualMode.CORE_FUSION,
    content: @Composable () -> Unit
) {
    val colorScheme = when (visualMode) {
        MembershipVisualMode.CORE_FUSION -> CoreFusionScheme
        MembershipVisualMode.FREE_RED_GLASS -> FreeRedGlassScheme
        MembershipVisualMode.PREMIUM_ROYAL_GOLD -> PremiumRoyalGoldScheme
    }

    val palette = when (visualMode) {
        MembershipVisualMode.CORE_FUSION -> NowGlideAccentPalette(
            mode = visualMode,
            primaryGlow = ElectricBlue,
            secondaryGlow = DeepPurple,
            goldAccent = MetallicGold,
            cardSurface = Color(0xCC111629),
            cardBorder = Color(0x382979FF),
            backgroundTop = ObsidianBlack,
            backgroundBottom = DeepSpace
        )
        MembershipVisualMode.FREE_RED_GLASS -> NowGlideAccentPalette(
            mode = visualMode,
            primaryGlow = CrimsonRed,
            secondaryGlow = DeepPurple,
            goldAccent = CrimsonGlow,
            cardSurface = Color(0xCC1B0D14),
            cardBorder = Color(0x44FF2E55),
            backgroundTop = ObsidianBlack,
            backgroundBottom = Color(0xFF14080E)
        )
        MembershipVisualMode.PREMIUM_ROYAL_GOLD -> NowGlideAccentPalette(
            mode = visualMode,
            primaryGlow = MetallicGold,
            secondaryGlow = ElectricBlue,
            goldAccent = BrushedGold,
            cardSurface = Color(0xCC141108),
            cardBorder = Color(0x55FFD54F),
            backgroundTop = ObsidianBlack,
            backgroundBottom = Color(0xFF110E05)
        )
    }

    CompositionLocalProvider(LocalNowGlidePalette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = NowGlideTypography,
            shapes = NowGlideShapes,
            content = content
        )
    }
}
