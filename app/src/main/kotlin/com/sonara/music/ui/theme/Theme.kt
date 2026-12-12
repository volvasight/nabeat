/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.sonara.music.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.SaverScope
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

data class RegaColors(
    val background: Color,
    val surface: Color,
    val surfaceVariant: Color,
    val surfaceElevated: Color,
    val surfaceContainer: Color,
    val surfaceContainerHigh: Color,
    val surfaceContainerHighest: Color,
    val primaryAccent: Color,
    val onAccent: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val borderMuted: Color,
    val borderSubtle: Color,
    val border: Color,
    val ripple: Color,
    val glassBase: Color,
    val glassTint: Color,
    val glassBorder: Color,
    val glassHighlight: Color,
    val glassModal: Color,
    val isDark: Boolean,
)

/**
 * MONOCHROME SONIC palette.
 * Pure black-to-white hierarchy. Album artwork is the only place colour lives.
 */
val RegaDarkColors = RegaColors(
    background = Color(0xFF08090A),
    surface = Color(0xFF101113),
    surfaceVariant = Color(0xFF17181B),
    surfaceElevated = Color(0xFF17181B),
    surfaceContainer = Color(0xFF0C0D0F),
    surfaceContainerHigh = Color(0xFF14161A),
    surfaceContainerHighest = Color(0xFF1B1D22),
    primaryAccent = Color(0xFF5E6AD2),
    onAccent = Color(0xFFFFFFFF),
    textPrimary = Color(0xFFF7F8F8),
    textSecondary = Color(0xFF8A8F98),
    textMuted = Color(0xFF62666D),
    borderMuted = Color(0x24FFFFFF),
    borderSubtle = Color(0x14FFFFFF),
    border = Color(0x24FFFFFF),
    ripple = Color(0x24FFFFFF),
    glassBase = Color(0xFF101113),
    glassTint = Color(0xFF101113),
    glassBorder = Color(0x24FFFFFF),
    glassHighlight = Color(0x14FFFFFF),
    glassModal = Color(0xFF14161A),
    isDark = true,
)

val RegaLightColors = RegaColors(
    background = Color(0xFFF7F8FA),
    surface = Color(0xFFFFFFFF),
    surfaceVariant = Color(0xFFF0F2F5),
    surfaceElevated = Color(0xFFFFFFFF),
    surfaceContainer = Color(0xFFFFFFFF),
    surfaceContainerHigh = Color(0xFFF4F6F8),
    surfaceContainerHighest = Color(0xFFEBEEF2),
    primaryAccent = Color(0xFF5E6AD2),
    onAccent = Color(0xFFFFFFFF),
    textPrimary = Color(0xFF08090A),
    textSecondary = Color(0xFF5B616B),
    textMuted = Color(0xFF868C96),
    borderMuted = Color(0xFFE3E6EA),
    borderSubtle = Color(0xFFEDEFF2),
    border = Color(0xFFE3E6EA),
    ripple = Color(0x14000000),
    glassBase = Color(0xFFFFFFFF),
    glassTint = Color(0xFFFFFFFF),
    glassBorder = Color(0xFFE3E6EA),
    glassHighlight = Color(0x0A000000),
    glassModal = Color(0xFFFFFFFF),
    isDark = false,
)

/**
 * NABEAT 1.3.0: these used to be fixed MONOCHROME SONIC dark constants, which kept Settings and
 * the Equalizer dark in every theme. They now read the active palette so every screen follows
 * the selected NABEAT theme.
 */
object RegaColor {
    val Background: Color
        @Composable @ReadOnlyComposable get() = LocalRegaColors.current.background
    val Surface: Color
        @Composable @ReadOnlyComposable get() = LocalRegaColors.current.surface
    val SurfaceVariant: Color
        @Composable @ReadOnlyComposable get() = LocalRegaColors.current.surfaceVariant
    val SurfaceElevated: Color
        @Composable @ReadOnlyComposable get() = LocalRegaColors.current.surfaceElevated
    val SurfaceContainer: Color
        @Composable @ReadOnlyComposable get() = LocalRegaColors.current.surfaceContainer
    val SurfaceContainerHigh: Color
        @Composable @ReadOnlyComposable get() = LocalRegaColors.current.surfaceContainerHigh
    val SurfaceContainerHighest: Color
        @Composable @ReadOnlyComposable get() = LocalRegaColors.current.surfaceContainerHighest
    val PrimaryAccent: Color
        @Composable @ReadOnlyComposable get() = LocalRegaColors.current.primaryAccent
    val OnAccent: Color
        @Composable @ReadOnlyComposable get() = LocalRegaColors.current.onAccent
    val TextPrimary: Color
        @Composable @ReadOnlyComposable get() = LocalRegaColors.current.textPrimary
    val TextSecondary: Color
        @Composable @ReadOnlyComposable get() = LocalRegaColors.current.textSecondary
    val TextMuted: Color
        @Composable @ReadOnlyComposable get() = LocalRegaColors.current.textMuted
    val BorderMuted: Color
        @Composable @ReadOnlyComposable get() = LocalRegaColors.current.borderMuted
    val BorderSubtle: Color
        @Composable @ReadOnlyComposable get() = LocalRegaColors.current.borderSubtle
    val Border: Color
        @Composable @ReadOnlyComposable get() = LocalRegaColors.current.border
    val Ripple: Color
        @Composable @ReadOnlyComposable get() = LocalRegaColors.current.ripple
    val GlassBase: Color
        @Composable @ReadOnlyComposable get() = LocalRegaColors.current.glassBase
    val GlassTint: Color
        @Composable @ReadOnlyComposable get() = LocalRegaColors.current.glassTint
    val GlassBorder: Color
        @Composable @ReadOnlyComposable get() = LocalRegaColors.current.glassBorder
    val GlassHighlight: Color
        @Composable @ReadOnlyComposable get() = LocalRegaColors.current.glassHighlight
    val GlassModal: Color
        @Composable @ReadOnlyComposable get() = LocalRegaColors.current.glassModal
}

val LocalRegaColors = staticCompositionLocalOf { RegaDarkColors }
typealias SonaraColors = RegaColors
val SonaraDarkColors = RegaDarkColors
val SonaraLightColors = RegaLightColors
val SonaraColor = RegaColor
val LocalSonaraColors = LocalRegaColors
val LocalTabularTimeStyle = staticCompositionLocalOf { TabularTimeStyle }

val CinematicDarkColorScheme: ColorScheme = darkColorScheme(
    primary = RegaDarkColors.primaryAccent,
    onPrimary = RegaDarkColors.onAccent,
    primaryContainer = Color(0xFF23264A),
    onPrimaryContainer = Color(0xFFC9CDFF),
    secondary = RegaDarkColors.textSecondary,
    onSecondary = RegaDarkColors.background,
    secondaryContainer = Color(0xFF1B1D22),
    onSecondaryContainer = RegaDarkColors.textPrimary,
    tertiary = Color(0xFF4EA7FC),
    onTertiary = Color(0xFF04121F),
    background = RegaDarkColors.background,
    onBackground = RegaDarkColors.textPrimary,
    surface = RegaDarkColors.surface,
    onSurface = RegaDarkColors.textPrimary,
    surfaceVariant = RegaDarkColors.surfaceVariant,
    onSurfaceVariant = RegaDarkColors.textSecondary,
    surfaceContainer = RegaDarkColors.surfaceContainer,
    surfaceContainerHigh = RegaDarkColors.surfaceContainerHigh,
    surfaceContainerHighest = RegaDarkColors.surfaceContainerHighest,
    surfaceContainerLow = RegaDarkColors.surface,
    surfaceContainerLowest = RegaDarkColors.background,
    outline = Color(0x33FFFFFF),
    outlineVariant = Color(0x1AFFFFFF),
    surfaceTint = Color.Transparent,
    inverseSurface = Color(0xFFF7F8FA),
    inverseOnSurface = Color(0xFF08090A),
    inversePrimary = Color(0xFF4752B8),
    error = Color(0xFFE5484D),
    onError = Color.White,
)

val CinematicLightColorScheme: ColorScheme = lightColorScheme(
    primary = RegaLightColors.primaryAccent,
    onPrimary = RegaLightColors.onAccent,
    primaryContainer = Color(0xFFE7E9FB),
    onPrimaryContainer = Color(0xFF1F2470),
    secondary = RegaLightColors.textSecondary,
    onSecondary = RegaLightColors.background,
    secondaryContainer = RegaLightColors.surfaceVariant,
    onSecondaryContainer = RegaLightColors.textPrimary,
    tertiary = Color(0xFF2F7FE0),
    onTertiary = Color.White,
    background = RegaLightColors.background,
    onBackground = RegaLightColors.textPrimary,
    surface = RegaLightColors.surface,
    onSurface = RegaLightColors.textPrimary,
    surfaceVariant = RegaLightColors.surfaceVariant,
    onSurfaceVariant = RegaLightColors.textSecondary,
    surfaceContainer = RegaLightColors.surfaceContainer,
    surfaceContainerHigh = RegaLightColors.surfaceContainerHigh,
    surfaceContainerHighest = RegaLightColors.surfaceContainerHighest,
    surfaceContainerLow = RegaLightColors.surface,
    surfaceContainerLowest = RegaLightColors.background,
    outline = Color(0xFFCBD0D8),
    outlineVariant = Color(0xFFE3E6EA),
    surfaceTint = Color.Transparent,
    inverseSurface = Color(0xFF17181B),
    inverseOnSurface = Color(0xFFF7F8F8),
    inversePrimary = Color(0xFF9BA3F0),
    error = Color(0xFFD93A3F),
    onError = Color.White,
)

/**
 * NABEAT "Clay" palette: claymorphism + neumorphism, soft pastel lilac/peach/mint.
 * Deliberately has no white or near-white surfaces.
 */
val ClayColors = RegaColors(
    background = Color(0xFFE6DDF3),
    surface = Color(0xFFEBE3F4),
    surfaceVariant = Color(0xFFE0D5EE),
    surfaceElevated = Color(0xFFE8DFF2),
    surfaceContainer = Color(0xFFE8DFF2),
    surfaceContainerHigh = Color(0xFFE0D5EE),
    surfaceContainerHighest = Color(0xFFD5C8E6),
    primaryAccent = Color(0xFF6345C2),
    onAccent = Color(0xFFF1EAFB),
    textPrimary = Color(0xFF2B2340),
    textSecondary = Color(0xFF4A4062),
    textMuted = Color(0xFF564C6F),
    borderMuted = Color(0x292B2340),
    borderSubtle = Color(0x1A2B2340),
    border = Color(0x292B2340),
    ripple = Color(0x1F6345C2),
    glassBase = Color(0xFFEBE3F4),
    glassTint = Color(0xFFE8DFF2),
    glassBorder = Color(0x332B2340),
    glassHighlight = Color(0x14F7BCA6),
    glassModal = Color(0xFFE8DFF2),
    isDark = false,
)

val ClayPeach = Color(0xFFF7BCA6)
val ClayMint = Color(0xFFCFEADD)

val ClayColorScheme: ColorScheme = lightColorScheme(
    primary = ClayColors.primaryAccent,
    onPrimary = ClayColors.onAccent,
    primaryContainer = Color(0xFFD5C8E6),
    onPrimaryContainer = ClayColors.textPrimary,
    secondary = ClayColors.textSecondary,
    onSecondary = ClayColors.background,
    secondaryContainer = ClayPeach,
    onSecondaryContainer = ClayColors.textPrimary,
    tertiary = Color(0xFFC0475F),
    onTertiary = ClayColors.onAccent,
    tertiaryContainer = ClayMint,
    onTertiaryContainer = ClayColors.textPrimary,
    background = ClayColors.background,
    onBackground = ClayColors.textPrimary,
    surface = ClayColors.surface,
    onSurface = ClayColors.textPrimary,
    surfaceVariant = ClayColors.surfaceVariant,
    onSurfaceVariant = ClayColors.textSecondary,
    surfaceContainer = ClayColors.surfaceContainer,
    surfaceContainerHigh = ClayColors.surfaceContainerHigh,
    surfaceContainerHighest = ClayColors.surfaceContainerHighest,
    surfaceContainerLow = ClayColors.surface,
    surfaceContainerLowest = ClayColors.background,
    outline = Color(0xFF8A7FA3),
    outlineVariant = Color(0xFFCFC3E2),
    surfaceTint = Color.Transparent,
    inverseSurface = ClayColors.textPrimary,
    inverseOnSurface = ClayColors.surface,
    inversePrimary = Color(0xFFC9B8F5),
    error = Color(0xFFA8304C),
    onError = ClayColors.onAccent,
    errorContainer = Color(0xFFF2D0D8),
    onErrorContainer = Color(0xFF5A1023),
)

val DefaultThemeColor = Color(0xFF5E6AD2)
val LegacyAmberThemeColor = Color(0xFFE5A93C)
val SystemDynamicThemeColor = Color.Transparent

@Composable
fun SonaraTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    pureBlack: Boolean = false,
    themeColor: Color = DefaultThemeColor,
    nabeat: NabeatStyle? = null,
    content: @Composable () -> Unit,
) {
    val baseColorScheme = when {
        nabeat != null -> nabeat.colorScheme
        darkTheme -> CinematicDarkColorScheme
        else -> CinematicLightColorScheme
    }

    val colorScheme = remember(baseColorScheme, pureBlack, darkTheme, nabeat) {
        if (nabeat == null && darkTheme && pureBlack) {
            baseColorScheme.pureBlack(true)
        } else {
            baseColorScheme
        }
    }

    val regaColors = when {
        nabeat != null -> nabeat.regaColors
        darkTheme && pureBlack -> RegaDarkColors.copy(
            background = Color.Black,
            surface = Color.Black,
            surfaceContainer = Color.Black,
            glassBase = Color.Black,
            glassTint = Color.Black,
            glassModal = Color.Black,
        )
        darkTheme -> RegaDarkColors
        else -> RegaLightColors
    }

    val nabeatStyle = nabeat ?: NabeatStyles.Material.copy(isDark = darkTheme, regaColors = regaColors, colorScheme = colorScheme)

    CompositionLocalProvider(
        LocalRegaColors provides regaColors,
        LocalNabeatStyle provides nabeatStyle,
        LocalTabularTimeStyle provides TabularTimeStyle,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = RegaTypography,
            shapes = if (nabeat != null && nabeat.depth) nabeatShapes(nabeat.cornerScale) else SonaraShapes,
            content = content,
        )
    }
}

@Composable
fun RegaTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    pureBlack: Boolean = false,
    themeColor: Color = DefaultThemeColor,
    nabeat: NabeatStyle? = null,
    content: @Composable () -> Unit,
) = SonaraTheme(
    darkTheme = darkTheme,
    pureBlack = pureBlack,
    themeColor = themeColor,
    nabeat = nabeat,
    content = content,
)

fun ColorScheme.pureBlack(apply: Boolean) =
    if (apply) {
        copy(
            surface = Color.Black,
            background = Color.Black,
        )
    } else {
        this
    }

/**
 * NABEAT 1.3.0: softer, rounder Material shapes for the clay / neon themes, so dialogs, sheets,
 * menus and cards that use MaterialTheme.shapes pick up the puffy look (scaled per theme:
 * Pastel Imut rounder, Neon Elegan a little tighter).
 */
private fun nabeatShapes(scale: Float): Shapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp * scale),
    small = RoundedCornerShape(12.dp * scale),
    medium = RoundedCornerShape(16.dp * scale),
    large = RoundedCornerShape(22.dp * scale),
    extraLarge = RoundedCornerShape(28.dp * scale),
)
