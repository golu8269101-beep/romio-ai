package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class RomioExtendedColors(
    val isDark: Boolean,
    val bgTop: Color,
    val bgMid: Color,
    val bgBottom: Color,
    val cardSurface: Color,
    val cardBorder: Color,
    val cardBevel: Color,
    val cardShadow: Color,
    val glossHighlight: Color,
    val primaryGradStart: Color,
    val primaryGradEnd: Color,
    val primaryBevel: Color,
    val pinkGradStart: Color,
    val pinkGradEnd: Color,
    val pinkBevel: Color,
    val modelBubble: Color,
    val modelBubbleBevel: Color,
    val orbPurple: Color,
    val orbPink: Color,
    val mutedText: Color,
    val shimmerBase: Color,
    val navBarSurface: Color
)

private val LightExtendedColors = RomioExtendedColors(
    isDark = false,
    bgTop = LightBgTop,
    bgMid = LightBgMid,
    bgBottom = LightBgBottom,
    cardSurface = LightSurface,
    cardBorder = LightSurfaceBorder,
    cardBevel = LightCardBevel,
    cardShadow = LightCardShadow,
    glossHighlight = Color.White.copy(alpha = 0.65f),
    primaryGradStart = Color(0xFF9333EA),
    primaryGradEnd = Color(0xFFEC4899),
    primaryBevel = Color(0xFF6D28D9),
    pinkGradStart = Color(0xFFF472B6),
    pinkGradEnd = Color(0xFFA855F7),
    pinkBevel = Color(0xFFBE185D),
    modelBubble = LightBubbleModel,
    modelBubbleBevel = LightBubbleModelBevel,
    orbPurple = Color(0xFFD8B4FE).copy(alpha = 0.55f),
    orbPink = Color(0xFFFBCFE8).copy(alpha = 0.65f),
    mutedText = LightOnSurfaceMuted,
    shimmerBase = Color(0xFFEDE2FF),
    navBarSurface = Color(0xFFFFFFFF).copy(alpha = 0.92f)
)

private val DarkExtendedColors = RomioExtendedColors(
    isDark = true,
    bgTop = DarkBgTop,
    bgMid = DarkBgMid,
    bgBottom = DarkBgBottom,
    cardSurface = DarkSurface,
    cardBorder = DarkSurfaceBorder,
    cardBevel = DarkCardBevel,
    cardShadow = DarkCardShadow,
    glossHighlight = Color.White.copy(alpha = 0.14f),
    primaryGradStart = Color(0xFF9333EA),
    primaryGradEnd = Color(0xFFDB2777),
    primaryBevel = Color(0xFF4C1D95),
    pinkGradStart = Color(0xFFEC4899),
    pinkGradEnd = Color(0xFF7E22CE),
    pinkBevel = Color(0xFF831843),
    modelBubble = DarkBubbleModel,
    modelBubbleBevel = DarkBubbleModelBevel,
    orbPurple = Color(0xFF7E22CE).copy(alpha = 0.34f),
    orbPink = Color(0xFFDB2777).copy(alpha = 0.28f),
    mutedText = DarkOnSurfaceMuted,
    shimmerBase = Color(0xFF3A1F63),
    navBarSurface = Color(0xFF211138).copy(alpha = 0.94f)
)

val LocalRomioColors = staticCompositionLocalOf { LightExtendedColors }

private val LightColorScheme = lightColorScheme(
    primary = RomioViolet,
    onPrimary = Color.White,
    primaryContainer = RomioLavender,
    onPrimaryContainer = RomioVioletDeep,
    secondary = RomioPink,
    onSecondary = Color.White,
    secondaryContainer = RomioBlush,
    onSecondaryContainer = RomioPinkDeep,
    tertiary = RomioOrchid,
    onTertiary = Color.White,
    background = LightBgTop,
    onBackground = LightOnBg,
    surface = LightSurface,
    onSurface = LightOnBg,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightOnSurfaceMuted,
    outline = LightSurfaceBorder,
    error = ErrorLight,
    onError = Color.White,
    errorContainer = ErrorContainerLight,
    onErrorContainer = Color(0xFF7F1D1D)
)

private val DarkColorScheme = darkColorScheme(
    primary = RomioOrchid,
    onPrimary = Color(0xFF240B42),
    primaryContainer = Color(0xFF4C1D95),
    onPrimaryContainer = RomioLavender,
    secondary = RomioPinkSoft,
    onSecondary = Color(0xFF4A0D2B),
    secondaryContainer = Color(0xFF831843),
    onSecondaryContainer = RomioBlush,
    tertiary = RomioVioletSoft,
    onTertiary = Color(0xFF240B42),
    background = DarkBgTop,
    onBackground = DarkOnBg,
    surface = DarkSurface,
    onSurface = DarkOnBg,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceMuted,
    outline = DarkSurfaceBorder,
    error = ErrorDark,
    onError = Color(0xFF450A0A),
    errorContainer = ErrorContainerDark,
    onErrorContainer = Color(0xFFFEE2E2)
)

val RomioShapes = Shapes(
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(22.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(34.dp)
)

enum class ThemeMode {
    SYSTEM, LIGHT, DARK
}

@Composable
fun RomioTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val isDark = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val colorScheme = if (isDark) DarkColorScheme else LightColorScheme
    val extendedColors = if (isDark) DarkExtendedColors else LightExtendedColors

    CompositionLocalProvider(LocalRomioColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = RomioTypography,
            shapes = RomioShapes,
            content = content
        )
    }
}

object RomioThemeTokens {
    val colors: RomioExtendedColors
        @Composable get() = LocalRomioColors.current
}
