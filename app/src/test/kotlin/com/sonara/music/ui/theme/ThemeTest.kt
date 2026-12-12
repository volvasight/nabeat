package com.sonara.music.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.TextUnitType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ThemeTest {

    private fun calculateContrastRatio(foreground: Color, background: Color): Float {
        val lum1 = foreground.luminance()
        val lum2 = background.luminance()
        val lighter = maxOf(lum1, lum2)
        val darker = minOf(lum1, lum2)
        return (lighter + 0.05f) / (darker + 0.05f)
    }

    @Test
    fun defaultThemeColorIsLinearIndigo() {
        assertEquals(Color(0xFF5E6AD2), DefaultThemeColor)
        assertEquals(DefaultThemeColor, RegaDarkColors.primaryAccent)
    }

    @Test
    fun regaColorMonochromeDarkPaletteValues() {
        assertEquals(Color(0xFF08090A), RegaDarkColors.background)
        assertEquals(Color(0xFF101113), RegaDarkColors.surface)
        assertEquals(Color(0xFF17181B), RegaDarkColors.surfaceVariant)
        assertEquals(Color(0xFF17181B), RegaDarkColors.surfaceElevated)
        assertEquals(Color(0xFF101113), RegaDarkColors.glassBase)
        assertEquals(Color(0xFFF7F8F8), RegaDarkColors.textPrimary)
        assertEquals(Color(0xFF8A8F98), RegaDarkColors.textSecondary)
        assertEquals(Color(0xFF62666D), RegaDarkColors.textMuted)
        assertEquals(Color(0x24FFFFFF), RegaDarkColors.borderMuted)
        assertEquals(Color(0x24FFFFFF), RegaDarkColors.border)
    }

    @Test
    fun surfacesAreOpaqueMonochrome() {
        assertEquals(1f, RegaDarkColors.glassTint.alpha)
        assertEquals(1f, RegaLightColors.glassTint.alpha)
        assertEquals(RegaDarkColors.surface, RegaDarkColors.glassTint)
        assertEquals(RegaDarkColors.border, RegaDarkColors.glassBorder)
        assertEquals(1f, RegaDarkColors.glassModal.alpha)
        assertEquals(1f, RegaLightColors.glassModal.alpha)
    }

    @Test
    fun regaLightPaletteValues() {
        assertEquals(Color(0xFFF7F8FA), RegaLightColors.background)
        assertEquals(Color(0xFFFFFFFF), RegaLightColors.surface)
        assertEquals(Color(0xFFFFFFFF), RegaLightColors.surfaceElevated)
        assertEquals(Color(0xFFFFFFFF), RegaLightColors.glassBase)
        assertEquals(Color(0xFF08090A), RegaLightColors.textPrimary)
        assertEquals(Color(0xFF5B616B), RegaLightColors.textSecondary)
        assertEquals(Color(0xFF868C96), RegaLightColors.textMuted)
        assertEquals(Color(0xFFE3E6EA), RegaLightColors.borderMuted)
        assertEquals(Color(0xFF5E6AD2), RegaLightColors.primaryAccent)
    }

    @Test
    fun cinematicDarkColorSchemeIntegration() {
        assertEquals(RegaDarkColors.primaryAccent, CinematicDarkColorScheme.primary)
        assertEquals(RegaDarkColors.onAccent, CinematicDarkColorScheme.onPrimary)
        assertEquals(RegaDarkColors.background, CinematicDarkColorScheme.background)
        assertEquals(RegaDarkColors.surface, CinematicDarkColorScheme.surface)
        assertEquals(RegaDarkColors.textPrimary, CinematicDarkColorScheme.onSurface)
        assertEquals(RegaDarkColors.surfaceVariant, CinematicDarkColorScheme.surfaceVariant)
        assertEquals(RegaDarkColors.textSecondary, CinematicDarkColorScheme.onSurfaceVariant)
    }

    @Test
    fun cinematicLightColorSchemeIntegration() {
        assertEquals(RegaLightColors.primaryAccent, CinematicLightColorScheme.primary)
        assertEquals(RegaLightColors.onAccent, CinematicLightColorScheme.onPrimary)
        assertEquals(RegaLightColors.background, CinematicLightColorScheme.background)
        assertEquals(RegaLightColors.surface, CinematicLightColorScheme.surface)
        assertEquals(RegaLightColors.textPrimary, CinematicLightColorScheme.onSurface)
        assertEquals(RegaLightColors.surfaceVariant, CinematicLightColorScheme.surfaceVariant)
        assertEquals(RegaLightColors.textSecondary, CinematicLightColorScheme.onSurfaceVariant)
    }

    @Test
    fun colorContrastMeetsWcagStandards() {
        val primaryTextContrast = calculateContrastRatio(RegaDarkColors.textPrimary, RegaDarkColors.background)
        assertTrue(primaryTextContrast >= 7.0f)

        val secondaryTextContrast = calculateContrastRatio(RegaDarkColors.textSecondary, RegaDarkColors.background)
        assertTrue(secondaryTextContrast >= 4.5f)

        val accentContrast = calculateContrastRatio(RegaDarkColors.primaryAccent, RegaDarkColors.background)
        assertTrue(accentContrast >= 3.0f)

        val onAccentContrast = calculateContrastRatio(RegaDarkColors.onAccent, RegaDarkColors.primaryAccent)
        assertTrue(onAccentContrast >= 4.5f)
    }

    @Test
    fun typographyScalesUseSpUnits() {
        assertTrue(RegaTypography.displayLarge.fontSize.type == TextUnitType.Sp)
        assertTrue(RegaTypography.displayMedium.fontSize.type == TextUnitType.Sp)
        assertTrue(RegaTypography.displaySmall.fontSize.type == TextUnitType.Sp)
        assertTrue(RegaTypography.headlineLarge.fontSize.type == TextUnitType.Sp)
        assertTrue(RegaTypography.headlineMedium.fontSize.type == TextUnitType.Sp)
        assertTrue(RegaTypography.headlineSmall.fontSize.type == TextUnitType.Sp)
        assertTrue(RegaTypography.titleLarge.fontSize.type == TextUnitType.Sp)
        assertTrue(RegaTypography.titleMedium.fontSize.type == TextUnitType.Sp)
        assertTrue(RegaTypography.titleSmall.fontSize.type == TextUnitType.Sp)
        assertTrue(RegaTypography.bodyLarge.fontSize.type == TextUnitType.Sp)
        assertTrue(RegaTypography.bodyMedium.fontSize.type == TextUnitType.Sp)
        assertTrue(RegaTypography.bodySmall.fontSize.type == TextUnitType.Sp)
        assertTrue(RegaTypography.labelLarge.fontSize.type == TextUnitType.Sp)
        assertTrue(RegaTypography.labelMedium.fontSize.type == TextUnitType.Sp)
        assertTrue(RegaTypography.labelSmall.fontSize.type == TextUnitType.Sp)

        assertTrue(TabularTimeStyle.fontSize.type == TextUnitType.Sp)
        assertEquals("tnum", TabularTimeStyle.fontFeatureSettings)
        assertTrue(ActiveLyricStyle.fontSize.type == TextUnitType.Sp)
        assertTrue(InactiveLyricStyle.fontSize.type == TextUnitType.Sp)
    }
}
