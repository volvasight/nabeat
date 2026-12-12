/**
 * NABEAT (C) 2026 — Licensed under GPL-3.0
 *
 * Reads the selected NABEAT theme from preferences. Every screen that used to compute
 * "dark?" from the old clayTheme switch uses [rememberUseDarkTheme] now.
 */

package com.sonara.music.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import com.sonara.music.constants.DarkModeKey
import com.sonara.music.constants.NabeatThemeKey
import com.sonara.music.constants.NeonAccentKey
import com.sonara.music.ui.screens.settings.DarkMode
import com.sonara.music.utils.rememberEnumPreference
import com.sonara.music.utils.rememberPreference

/** Active NABEAT style, or null when the user picked the Material light/dark/system look. */
@Composable
fun rememberNabeatStyle(): NabeatStyle? {
    val themeKey by rememberPreference(NabeatThemeKey, NabeatThemeId.Default.key)
    val accentKey by rememberPreference(NeonAccentKey, NeonAccent.BLUE.key)
    return remember(themeKey, accentKey) {
        NabeatStyles.resolve(NabeatThemeId.fromKey(themeKey), NeonAccent.fromKey(accentKey))
    }
}

/** Dark UI? NABEAT themes decide themselves; Material follows the Dark mode setting. */
@Composable
fun rememberUseDarkTheme(): Boolean {
    val style = rememberNabeatStyle()
    val darkTheme by rememberEnumPreference(DarkModeKey, defaultValue = DarkMode.AUTO)
    val isSystemInDarkTheme = isSystemInDarkTheme()
    return remember(style, darkTheme, isSystemInDarkTheme) {
        style?.isDark ?: if (darkTheme == DarkMode.AUTO) isSystemInDarkTheme else darkTheme == DarkMode.ON
    }
}
