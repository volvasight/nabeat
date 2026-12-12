/**
 * NABEAT (C) 2026 — Licensed under GPL-3.0
 *
 * Settings › Appearance › Theme: picker for the four NABEAT looks with a live mini preview
 * of each (drawn with that theme's own tokens and clay shadows), plus the neon accent picker.
 */

package com.sonara.music.ui.screens.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.sonara.music.R
import com.sonara.music.constants.NabeatThemeKey
import com.sonara.music.constants.NeonAccentKey
import com.sonara.music.ui.theme.LocalNabeatStyle
import com.sonara.music.ui.theme.NabeatStyle
import com.sonara.music.ui.theme.NabeatStyles
import com.sonara.music.ui.theme.NabeatThemeId
import com.sonara.music.ui.theme.NeonAccent
import com.sonara.music.ui.theme.clay
import com.sonara.music.ui.theme.neonGlow
import com.sonara.music.utils.rememberPreference

private val PickerThemes = listOf(
    NabeatThemeId.CLAY_LIGHT to R.string.nabeat_theme_clay_light,
    NabeatThemeId.CLAY_DARK to R.string.nabeat_theme_clay_dark,
    NabeatThemeId.CLAY_PASTEL to R.string.nabeat_theme_clay_pastel,
    NabeatThemeId.NEON to R.string.nabeat_theme_neon,
)

@Composable
fun NabeatThemePicker(modifier: Modifier = Modifier) {
    var themeKey by rememberPreference(NabeatThemeKey, NabeatThemeId.Default.key)
    var accentKey by rememberPreference(NeonAccentKey, NeonAccent.BLUE.key)
    val selected = NabeatThemeId.fromKey(themeKey)
    val accent = NeonAccent.fromKey(accentKey)

    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            text = stringResource(R.string.nabeat_theme_title),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = stringResource(
                if (selected == NabeatThemeId.MATERIAL) R.string.nabeat_theme_material_active else R.string.nabeat_theme_desc,
            ),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        PickerThemes.chunked(2).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                row.forEach { (id, label) ->
                    val style = NabeatStyles.resolve(id, accent) ?: NabeatStyles.Material
                    ThemeSwatch(
                        style = style,
                        label = stringResource(label),
                        selected = selected == id,
                        onClick = { themeKey = id.key },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
        if (selected == NabeatThemeId.NEON) {
            Text(
                text = stringResource(R.string.nabeat_neon_accent),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                listOf(
                    NeonAccent.BLUE to R.string.nabeat_neon_blue,
                    NeonAccent.ORANGE to R.string.nabeat_neon_orange,
                    NeonAccent.RED to R.string.nabeat_neon_red,
                ).forEach { (a, label) ->
                    val isOn = a == accent
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .border(
                                width = if (isOn) 2.dp else 1.dp,
                                color = if (isOn) a.color else MaterialTheme.colorScheme.outlineVariant,
                                shape = RoundedCornerShape(50),
                            )
                            .clickable { accentKey = a.key }
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(Modifier.size(14.dp).background(a.color, CircleShape))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = stringResource(label),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }
        }
    }
}

/** Mini now-playing preview drawn with [style]'s own colours and clay shadows. */
@Composable
private fun ThemeSwatch(
    style: NabeatStyle,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val outer = RoundedCornerShape(16.dp)
    val ringColor = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
    Column(
        modifier = modifier
            .clip(outer)
            .border(if (selected) 3.dp else 1.dp, ringColor, outer)
            .clickable(onClick = onClick),
    ) {
        CompositionLocalProvider(LocalNabeatStyle provides style) {
            val c = style.regaColors
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(0.78f)
                    .background(c.background)
                    .padding(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                // Artwork card
                Box(
                    Modifier
                        .fillMaxWidth(0.72f)
                        .aspectRatio(1f)
                        .clay(RoundedCornerShape(12.dp * style.cornerScale), color = style.pill(1), elevation = 4.dp),
                )
                // Progress bar
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clay(RoundedCornerShape(50), color = c.surfaceContainerHighest, elevation = 0.dp, pressed = true),
                ) {
                    Box(
                        Modifier
                            .fillMaxWidth(0.45f)
                            .height(6.dp)
                            .neonGlow(RoundedCornerShape(50), radius = 6.dp)
                            .background(style.accentBrush, RoundedCornerShape(50)),
                    )
                }
                // Controls: small clay dots + big play
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(Modifier.size(14.dp).clay(CircleShape, color = c.surfaceContainerHigh, elevation = 2.dp))
                    Box(
                        Modifier
                            .size(30.dp)
                            .neonGlow(CircleShape, radius = 10.dp)
                            .clay(CircleShape, elevation = 4.dp, brush = style.accentBrush),
                    )
                    Box(Modifier.size(14.dp).clay(CircleShape, color = c.surfaceContainerHigh, elevation = 2.dp))
                }
            }
            Text(
                text = label,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(c.surfaceContainerHigh)
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium),
                color = c.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
