/**
 * NABEAT (C) 2026 — Licensed under GPL-3.0
 *
 * Footer shown after the last lyrics line (Resona-style):
 *   Lyrics from <provider>            (accent)
 *   Translated automatically, it may not be exact
 *   Lyrics belong to their songwriters and are shown for personal use.
 */

package com.sonara.music.ui.component

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sonara.music.R
import com.sonara.music.lyrics.LrcRedLyricsProvider
import com.sonara.music.ui.screens.settings.LyricsPosition
import com.sonara.music.ui.theme.NabeatTokens

@Composable
internal fun LyricsFooter(
    provider: String?,
    showTranslatedNote: Boolean,
    textColor: Color,
    lyricsTextPosition: LyricsPosition,
    modifier: Modifier = Modifier,
) {
    val align = when (lyricsTextPosition) {
        LyricsPosition.LEFT -> TextAlign.Start
        LyricsPosition.CENTER -> TextAlign.Center
        LyricsPosition.RIGHT -> TextAlign.End
    }
    val horizontalPadding = if (lyricsTextPosition == LyricsPosition.CENTER) 24.dp else 11.dp
    // On blurred/gradient backgrounds the lyrics colour is white; keep the provider readable
    // there, and use the theme accent on the plain background.
    val providerColor = if (textColor == Color.White) textColor.copy(alpha = 0.9f) else NabeatTokens.accent()

    Column(
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = modifier.padding(horizontal = horizontalPadding, vertical = 8.dp),
    ) {
        if (!provider.isNullOrBlank()) {
            // lrc.red asks for a link back wherever its lyrics are shown.
            val uriHandler = LocalUriHandler.current
            val isLrcRed = provider.equals(LrcRedLyricsProvider.NAME, ignoreCase = true)
            Text(
                text = stringResource(R.string.lyrics_from_provider, provider),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = providerColor,
                textAlign = align,
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        if (isLrcRed) {
                            Modifier.clickable {
                                runCatching { uriHandler.openUri(LrcRedLyricsProvider.SITE_URL) }
                            }
                        } else {
                            Modifier
                        },
                    ),
            )
        }
        if (showTranslatedNote) {
            Text(
                text = stringResource(R.string.lyrics_translated_automatically),
                style = MaterialTheme.typography.bodySmall,
                fontSize = 13.sp,
                color = textColor.copy(alpha = 0.6f),
                textAlign = align,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        Text(
            text = stringResource(R.string.lyrics_rights_note),
            style = MaterialTheme.typography.bodySmall,
            fontSize = 12.sp,
            color = textColor.copy(alpha = 0.45f),
            textAlign = align,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
