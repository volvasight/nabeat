/**
 * NABEAT (C) 2026 — Licensed under GPL-3.0
 *
 * Semantic colour/shape tokens for the Resona-style layout (player, lyrics, queue, sheets).
 * Every new NABEAT screen reads colours from here, never from hardcoded hex values, so the
 * upcoming theme redesign only has to touch this file (and Theme.kt's colour schemes).
 */

package com.sonara.music.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp

object NabeatTokens {
    /** Main accent: big play button, active tab pill, "Lyrics from …", queue "Clear". */
    @Composable
    @ReadOnlyComposable
    fun accent(): Color = MaterialTheme.colorScheme.primary

    /** Content drawn on top of [accent] (play icon, active tab label). */
    @Composable
    @ReadOnlyComposable
    fun onAccent(): Color = MaterialTheme.colorScheme.onPrimary

    /** Soft glow behind the play button. */
    @Composable
    @ReadOnlyComposable
    fun accentGlow(): Color = MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)

    /** Highlighted "now playing" row in the queue sheet. */
    @Composable
    @ReadOnlyComposable
    fun queueCurrentRow(): Color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)

    /** Floating pill (queue "Shuffle"). */
    @Composable
    @ReadOnlyComposable
    fun floatingPill(): Color = MaterialTheme.colorScheme.inverseSurface

    @Composable
    @ReadOnlyComposable
    fun onFloatingPill(): Color = MaterialTheme.colorScheme.inverseOnSurface

    /**
     * Tint for the translation under the *current* lyrics line (pinkish in the reference).
     * [base] is the lyrics text colour of the current background style.
     */
    @Composable
    @ReadOnlyComposable
    fun lyricsTranslationActive(base: Color): Color {
        val tertiary = MaterialTheme.colorScheme.tertiary
        // Light text on a dark/blurred artwork background: keep it bright, just tinted.
        return if (base.luminance() > 0.6f) lerp(base, tertiary, 0.45f) else tertiary
    }

    /** Alpha multiplier of a translation relative to its lyrics line. */
    const val LYRICS_TRANSLATION_ALPHA = 0.85f

    /** Translation font size relative to the lyrics font size. */
    const val LYRICS_TRANSLATION_SCALE = 0.62f

    val ArtworkShape = RoundedCornerShape(20.dp)
    val SmallArtworkShape = RoundedCornerShape(10.dp)
    val PillShape = RoundedCornerShape(50)
}
