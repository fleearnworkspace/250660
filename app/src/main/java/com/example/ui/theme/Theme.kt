package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp

enum class AppGraphicsTheme(
    val key: String,
    val label: String,
    val previewAccent: Color,
    val previewBg: Color
) {
    OBSIDIAN("Obsidian", "Obsidian (Default)", FleearnMagenta, ObsidianBg),
    CRIMSON_GOLD("Crimson Gold", "Crimson Gold", Color(0xFFE11D48), Color(0xFF16090C)),
    ROYAL_SILK("Royal Silk", "Royal Silk", Color(0xFF8B5CF6), Color(0xFF0E0B1A)),
    EMERALD_VELVET("Emerald Velvet", "Emerald Velvet", Color(0xFF10B981), Color(0xFF071410)),
    MIDNIGHT_SAPPHIRE("Midnight Sapphire", "Midnight Sapphire", Color(0xFF38BDF8), Color(0xFF07101D));

    companion object {
        fun fromKey(key: String?): AppGraphicsTheme =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: OBSIDIAN
    }
}

@Immutable
data class FleearnExtendedColors(
    val isDark: Boolean,
    val glassSurface: Color,
    val glassBorder: Color,
    val cardElevated: Color,
    val segmentedActivePill: Color,
    val softAccentBg: Color,
    val heroGlow: Color,
    val dashedBorder: Color,
    val goldAccent: Color,
    val profitGreen: Color,
    val warningAmber: Color,
    val verifyBadge: Color,
    val buttonFill: Color,
    val buttonText: Color
)

private val DarkExtended = FleearnExtendedColors(
    isDark = true,
    glassSurface = Color(0xF5171014),
    glassBorder = ObsidianBorder,
    cardElevated = ObsidianCardElevated,
    segmentedActivePill = ObsidianSegmentedPill,
    softAccentBg = FleearnMagentaSoftBg,
    heroGlow = FleearnMagentaGlow,
    dashedBorder = ObsidianDashedBorder,
    goldAccent = ChampagneGold,
    profitGreen = ProfitGreen,
    warningAmber = WarningAmber,
    verifyBadge = FleearnMagenta,
    buttonFill = FleearnMagenta,
    buttonText = Color.White
)

private val LightExtended = FleearnExtendedColors(
    isDark = false,
    glassSurface = Color(0xF2FFFFFF),
    glassBorder = AlabasterBorder,
    cardElevated = AlabasterCardElevated,
    segmentedActivePill = Color.White,
    softAccentBg = Color(0xFFFCE7F0),
    heroGlow = Color(0xFFF6D7E5),
    dashedBorder = Color(0xFFCFA7BA),
    goldAccent = ChampagneGoldMuted,
    profitGreen = ProfitGreen,
    warningAmber = WarningAmber,
    verifyBadge = FleearnMagenta,
    buttonFill = FleearnMagenta,
    buttonText = Color.White
)

val LocalFleearnColors = staticCompositionLocalOf { DarkExtended }

private val FleearnDarkColorScheme = darkColorScheme(
    primary = FleearnMagenta,
    onPrimary = Color.White,
    primaryContainer = FleearnMagentaDark,
    onPrimaryContainer = Color.White,
    secondary = ChampagneGold,
    onSecondary = ObsidianBg,
    secondaryContainer = ObsidianCardElevated,
    onSecondaryContainer = ChampagneGold,
    tertiary = FleearnMagentaBright,
    onTertiary = Color.White,
    background = ObsidianBg,
    onBackground = ObsidianTextPrimary,
    surface = ObsidianSurface,
    onSurface = ObsidianTextPrimary,
    surfaceVariant = ObsidianCard,
    onSurfaceVariant = ObsidianTextSecondary,
    outline = ObsidianBorder,
    error = AlertRed,
    onError = Color.White
)

private val FleearnLightColorScheme = lightColorScheme(
    primary = FleearnMagenta,
    onPrimary = Color.White,
    primaryContainer = FleearnMagentaDark,
    onPrimaryContainer = Color.White,
    secondary = ChampagneGoldMuted,
    onSecondary = Color.White,
    secondaryContainer = AlabasterCardElevated,
    onSecondaryContainer = AlabasterTextPrimary,
    tertiary = FleearnMagentaBright,
    onTertiary = Color.White,
    background = AlabasterBg,
    onBackground = AlabasterTextPrimary,
    surface = AlabasterSurface,
    onSurface = AlabasterTextPrimary,
    surfaceVariant = AlabasterCard,
    onSurfaceVariant = AlabasterTextSecondary,
    outline = AlabasterBorder,
    error = AlertRed,
    onError = Color.White
)

private fun buildThemeColors(darkTheme: Boolean, graphics: AppGraphicsTheme): Pair<ColorScheme, FleearnExtendedColors> {
    return when (graphics) {
        AppGraphicsTheme.OBSIDIAN -> if (darkTheme) FleearnDarkColorScheme to DarkExtended else FleearnLightColorScheme to LightExtended
        AppGraphicsTheme.CRIMSON_GOLD -> {
            val primary = Color(0xFFE11D48)
            val primaryBright = Color(0xFFFB7185)
            val secondary = Color(0xFFF59E0B)
            if (darkTheme) {
                darkColorScheme(
                    primary = primary,
                    onPrimary = Color.White,
                    primaryContainer = Color(0xFF9F1239),
                    onPrimaryContainer = Color.White,
                    secondary = secondary,
                    onSecondary = Color(0xFF16090C),
                    secondaryContainer = Color(0xFF281217),
                    onSecondaryContainer = secondary,
                    tertiary = primaryBright,
                    onTertiary = Color.White,
                    background = Color(0xFF13080B),
                    onBackground = Color(0xFFFAF1F3),
                    surface = Color(0xFF180C10),
                    onSurface = Color(0xFFFAF1F3),
                    surfaceVariant = Color(0xFF1F1015),
                    onSurfaceVariant = Color(0xFFA68B92),
                    outline = Color(0xFF331B22),
                    error = AlertRed,
                    onError = Color.White
                ) to DarkExtended.copy(
                    glassSurface = Color(0xF51F1015),
                    glassBorder = Color(0xFF331B22),
                    cardElevated = Color(0xFF28141A),
                    segmentedActivePill = Color(0xFF0E0508),
                    softAccentBg = Color(0xFF2D1019),
                    heroGlow = Color(0xFF471222),
                    dashedBorder = Color(0xFF5E2232),
                    goldAccent = secondary,
                    verifyBadge = primary,
                    buttonFill = primary
                )
            } else {
                FleearnLightColorScheme.copy(
                    primary = primary,
                    tertiary = primaryBright,
                    secondary = Color(0xFFD97706)
                ) to LightExtended.copy(
                    softAccentBg = Color(0xFFFFE4E6),
                    heroGlow = Color(0xFFFECDD3),
                    verifyBadge = primary,
                    buttonFill = primary
                )
            }
        }
        AppGraphicsTheme.ROYAL_SILK -> {
            val primary = Color(0xFF8B5CF6)
            val primaryBright = Color(0xFFA78BFA)
            val secondary = Color(0xFFEAB308)
            if (darkTheme) {
                darkColorScheme(
                    primary = primary,
                    onPrimary = Color.White,
                    primaryContainer = Color(0xFF6D28D9),
                    onPrimaryContainer = Color.White,
                    secondary = secondary,
                    onSecondary = Color(0xFF0E0B1A),
                    secondaryContainer = Color(0xFF1C1633),
                    onSecondaryContainer = secondary,
                    tertiary = primaryBright,
                    onTertiary = Color.White,
                    background = Color(0xFF0D0A17),
                    onBackground = Color(0xFFF2EFFA),
                    surface = Color(0xFF120E20),
                    onSurface = Color(0xFFF2EFFA),
                    surfaceVariant = Color(0xFF171229),
                    onSurfaceVariant = Color(0xFF968EB0),
                    outline = Color(0xFF292242),
                    error = AlertRed,
                    onError = Color.White
                ) to DarkExtended.copy(
                    glassSurface = Color(0xF5171229),
                    glassBorder = Color(0xFF292242),
                    cardElevated = Color(0xFF201938),
                    segmentedActivePill = Color(0xFF090711),
                    softAccentBg = Color(0xFF211740),
                    heroGlow = Color(0xFF33215E),
                    dashedBorder = Color(0xFF4A337A),
                    goldAccent = secondary,
                    verifyBadge = primary,
                    buttonFill = primary
                )
            } else {
                FleearnLightColorScheme.copy(
                    primary = primary,
                    tertiary = primaryBright,
                    secondary = Color(0xFFCA8A04)
                ) to LightExtended.copy(
                    softAccentBg = Color(0xFFEDE9FE),
                    heroGlow = Color(0xFFDDD6FE),
                    verifyBadge = primary,
                    buttonFill = primary
                )
            }
        }
        AppGraphicsTheme.EMERALD_VELVET -> {
            val primary = Color(0xFF10B981)
            val primaryBright = Color(0xFF34D399)
            val secondary = ChampagneGold
            if (darkTheme) {
                darkColorScheme(
                    primary = primary,
                    onPrimary = Color.White,
                    primaryContainer = Color(0xFF047857),
                    onPrimaryContainer = Color.White,
                    secondary = secondary,
                    onSecondary = Color(0xFF071410),
                    secondaryContainer = Color(0xFF102820),
                    onSecondaryContainer = secondary,
                    tertiary = primaryBright,
                    onTertiary = Color.White,
                    background = Color(0xFF07120E),
                    onBackground = Color(0xFFECFDF5),
                    surface = Color(0xFF0B1914),
                    onSurface = Color(0xFFECFDF5),
                    surfaceVariant = Color(0xFF0F211A),
                    onSurfaceVariant = Color(0xFF84A597),
                    outline = Color(0xFF1B382D),
                    error = AlertRed,
                    onError = Color.White
                ) to DarkExtended.copy(
                    glassSurface = Color(0xF50F211A),
                    glassBorder = Color(0xFF1B382D),
                    cardElevated = Color(0xFF142B22),
                    segmentedActivePill = Color(0xFF050D0A),
                    softAccentBg = Color(0xFF0F2E22),
                    heroGlow = Color(0xFF144533),
                    dashedBorder = Color(0xFF245E48),
                    goldAccent = secondary,
                    verifyBadge = primary,
                    buttonFill = primary
                )
            } else {
                FleearnLightColorScheme.copy(
                    primary = primary,
                    tertiary = primaryBright
                ) to LightExtended.copy(
                    softAccentBg = Color(0xFFD1FAE5),
                    heroGlow = Color(0xFFA7F3D0),
                    verifyBadge = primary,
                    buttonFill = primary
                )
            }
        }
        AppGraphicsTheme.MIDNIGHT_SAPPHIRE -> {
            val primary = Color(0xFF0EA5E9)
            val primaryBright = Color(0xFF38BDF8)
            val secondary = Color(0xFFFBBF24)
            if (darkTheme) {
                darkColorScheme(
                    primary = primary,
                    onPrimary = Color.White,
                    primaryContainer = Color(0xFF0369A1),
                    onPrimaryContainer = Color.White,
                    secondary = secondary,
                    onSecondary = Color(0xFF07101D),
                    secondaryContainer = Color(0xFF102036),
                    onSecondaryContainer = secondary,
                    tertiary = primaryBright,
                    onTertiary = Color.White,
                    background = Color(0xFF070F1A),
                    onBackground = Color(0xFFF0F9FF),
                    surface = Color(0xFF0B1524),
                    onSurface = Color(0xFFF0F9FF),
                    surfaceVariant = Color(0xFF101D30),
                    onSurfaceVariant = Color(0xFF8CA4C0),
                    outline = Color(0xFF1C304D),
                    error = AlertRed,
                    onError = Color.White
                ) to DarkExtended.copy(
                    glassSurface = Color(0xF5101D30),
                    glassBorder = Color(0xFF1C304D),
                    cardElevated = Color(0xFF15263E),
                    segmentedActivePill = Color(0xFF050A12),
                    softAccentBg = Color(0xFF0E253D),
                    heroGlow = Color(0xFF153759),
                    dashedBorder = Color(0xFF244E78),
                    goldAccent = secondary,
                    verifyBadge = primary,
                    buttonFill = primary
                )
            } else {
                FleearnLightColorScheme.copy(
                    primary = primary,
                    tertiary = primaryBright
                ) to LightExtended.copy(
                    softAccentBg = Color(0xFFE0F2FE),
                    heroGlow = Color(0xFFBAE6FD),
                    verifyBadge = primary,
                    buttonFill = primary
                )
            }
        }
    }
}

val FleearnShapes = Shapes(
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun FleearnTheme(
    darkTheme: Boolean = true,
    graphicsMode: String = "Obsidian",
    fontStyleKey: String = "Roboto",
    content: @Composable () -> Unit
) {
    val activeGraphics = AppGraphicsTheme.fromKey(graphicsMode)
    val (colorScheme, extended) = buildThemeColors(darkTheme, activeGraphics)
    val activeFont = remember(fontStyleKey) { AppFontOption.fromKey(fontStyleKey) }
    val activeTypography = remember(activeFont) { buildFleearnTypography(activeFont.fontFamily) }
    val currentDensity = LocalDensity.current
    // Keep card/box geometry and typography balanced across OEM phones with tiny or oversized display/font scaling.
    val normalizedDensity = remember(currentDensity.density, currentDensity.fontScale) {
        Density(
            density = currentDensity.density,
            fontScale = currentDensity.fontScale.coerceIn(0.95f, 1.05f)
        )
    }

    CompositionLocalProvider(
        LocalFleearnColors provides extended,
        LocalFleearnFontFamily provides activeFont.fontFamily,
        LocalDensity provides normalizedDensity
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = activeTypography,
            shapes = FleearnShapes
        ) {
            ProvideTextStyle(value = activeTypography.bodyMedium, content = content)
        }
    }
}
