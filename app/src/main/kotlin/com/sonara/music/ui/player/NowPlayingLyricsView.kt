/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.sonara.music.ui.player

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.sonara.music.LocalDatabase
import com.sonara.music.LocalPlayerConnection
import com.sonara.music.R
import com.sonara.music.constants.ExperimentalLyricsKey
import com.sonara.music.db.entities.LyricsEntity
import com.sonara.music.models.MediaMetadata
import com.sonara.music.ui.component.LocalMenuState
import com.sonara.music.ui.component.glass.RegaGlassMaterial
import com.sonara.music.ui.component.glass.RegaGlassStyle
import com.sonara.music.ui.component.glass.RegaIconButton
import com.sonara.music.ui.component.glass.RegaLiquidGlass
import com.sonara.music.ui.component.glass.RegaPlayButton
import com.sonara.music.ui.menu.LyricsMenu
import com.sonara.music.ui.theme.LocalRegaColors
import com.sonara.music.ui.theme.NabeatTokens
import com.sonara.music.ui.theme.LocalTabularTimeStyle
import com.sonara.music.utils.rememberPreference
import kotlinx.coroutines.delay

@Composable
internal fun NowPlayingLyricsView(
    mediaMetadata: MediaMetadata?,
    lyricsEntity: LyricsEntity?,
    sliderPositionProvider: () -> Long?,
    isPlaying: Boolean,
    isListenTogetherGuest: Boolean,
    textColor: Color,
    primaryButtonColor: Color,
    primaryIconColor: Color,
    onBackToMain: () -> Unit,
    onOpenQueue: () -> Unit,
    onShowOffsetDialog: () -> Unit,
    onPrev: () -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    canSkipPrev: Boolean,
    canSkipNext: Boolean,
    modifier: Modifier = Modifier,
    isFavorite: Boolean = false,
    onToggleLike: () -> Unit = {},
    bottomControls: (@Composable ColumnScope.() -> Unit)? = null,
) {
    val playerConnection = LocalPlayerConnection.current ?: return
    val database = LocalDatabase.current
    val menuState = LocalMenuState.current
    val regaColors = LocalRegaColors.current

    val currentSong by playerConnection.currentSong.collectAsStateWithLifecycle(initialValue = null)
    val lyricsOffset = currentSong?.song?.lyricsOffset ?: 0
    val (experimentalLyrics) = rememberPreference(ExperimentalLyricsKey, defaultValue = true)

    var showOffsetBar by rememberSaveable { mutableStateOf(false) }
    val adjustOffset: (Int) -> Unit = remember(currentSong, lyricsOffset) {
        { deltaMs ->
            currentSong?.song?.let { song ->
                val nextOffset = (song.lyricsOffset + deltaMs).coerceIn(-5000, 5000)
                database.query {
                    upsert(song.copy(lyricsOffset = nextOffset))
                }
            }
        }
    }

    val resetOffset: () -> Unit = remember(currentSong) {
        {
            currentSong?.song?.let { song ->
                database.query {
                    upsert(song.copy(lyricsOffset = 0))
                }
            }
        }
    }

    // NABEAT (Resona layout): fixed header row, lyrics in the middle, and the same slider +
    // controls + Lyrics/Queue/Sleep timer tabs as the main player pinned at the bottom.
    Column(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .windowInsetsPadding(WindowInsets.systemBars.only(WindowInsetsSides.Horizontal)),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
        ) {
            RegaIconButton(
                onClick = onBackToMain,
                size = 40.dp,
                containerColor = Color.Transparent,
                borderColor = Color.Transparent,
                contentColor = textColor,
                contentDescription = stringResource(R.string.back_to_player),
            ) {
                Icon(
                    painter = painterResource(R.drawable.expand_more),
                    contentDescription = null,
                    modifier = Modifier.size(22.dp),
                )
            }

            if (!mediaMetadata?.thumbnailUrl.isNullOrBlank()) {
                AsyncImage(
                    model = mediaMetadata.thumbnailUrl,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(NabeatTokens.SmallArtworkShape)
                        .clickable { onBackToMain() },
                )
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { onBackToMain() }
                    .padding(horizontal = 4.dp, vertical = 2.dp),
            ) {
                Text(
                    text = mediaMetadata?.title.orEmpty(),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = textColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.basicMarquee(iterations = 1, initialDelayMillis = 2000),
                )
                Text(
                    text = mediaMetadata?.artists?.joinToString(", ") { it.name }.orEmpty(),
                    style = MaterialTheme.typography.bodyMedium,
                    color = textColor.copy(alpha = 0.66f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            RegaIconButton(
                onClick = onToggleLike,
                size = 40.dp,
                containerColor = Color.Transparent,
                borderColor = Color.Transparent,
                contentColor = if (isFavorite) NabeatTokens.accent() else textColor,
                contentDescription = stringResource(if (isFavorite) R.string.action_remove_like else R.string.like),
            ) {
                Icon(
                    painter = painterResource(if (isFavorite) R.drawable.favorite else R.drawable.favorite_border),
                    contentDescription = null,
                    modifier = Modifier.size(22.dp),
                )
            }

            // Sync offset (kept from Sonara): tap to show the quick -100/-50/reset/+50/+100 bar.
            RegaIconButton(
                onClick = { showOffsetBar = !showOffsetBar },
                size = 40.dp,
                containerColor = Color.Transparent, // NABEAT 1.2.0: plain icon, accent tint when open
                borderColor = Color.Transparent,
                contentColor = if (showOffsetBar) MaterialTheme.colorScheme.primary else textColor,
                contentDescription = stringResource(R.string.lyrics_offset),
            ) {
                Icon(
                    painter = painterResource(R.drawable.timer),
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                )
            }

            RegaIconButton(
                onClick = {
                    mediaMetadata?.let { meta ->
                        menuState.show {
                            LyricsMenu(
                                lyricsProvider = { lyricsEntity },
                                songProvider = { currentSong?.song },
                                mediaMetadataProvider = { meta },
                                onDismiss = menuState::dismiss,
                                onShowOffsetDialog = onShowOffsetDialog,
                            )
                        }
                    }
                },
                size = 40.dp,
                containerColor = Color.Transparent,
                borderColor = Color.Transparent,
                contentColor = textColor,
                contentDescription = stringResource(R.string.more_options),
            ) {
                Icon(
                    painter = painterResource(R.drawable.more_vert),
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                )
            }
        }

        AnimatedVisibility(visible = showOffsetBar) {
            RegaLiquidGlass(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                shape = RoundedCornerShape(8.dp),
                borderColor = regaColors.glassBorder,
                style = RegaGlassStyle.preset(
                    material = RegaGlassMaterial.Thin,
                    tint = regaColors.glassTint,
                    borderRadius = 18.dp,
                    elevation = 6.dp,
                ),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                ) {
                    OffsetAdjustPill(label = "-100", textColor = textColor) { adjustOffset(-100) }
                    OffsetAdjustPill(label = "-50", textColor = textColor) { adjustOffset(-50) }
                    OffsetAdjustPill(
                        label = "${stringResource(R.string.lyrics_offset_reset)} (${if (lyricsOffset >= 0) "+" else ""}${lyricsOffset}ms)",
                        textColor = textColor,
                        onClick = resetOffset,
                    )
                    OffsetAdjustPill(label = "+50", textColor = textColor) { adjustOffset(50) }
                    OffsetAdjustPill(label = "+100", textColor = textColor) { adjustOffset(100) }
                }
            }
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
        ) {
            InlineLyricsView(
                mediaMetadata = mediaMetadata,
                showLyrics = true,
                sliderPositionProvider = sliderPositionProvider,
                useExperimentalLyrics = experimentalLyrics,
                onUserInteraction = {},
            )
        }

        if (bottomControls != null) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp, bottom = 10.dp),
            ) {
                bottomControls()
            }
        } else {
            // Fallback (no shared controls supplied): compact transport row.
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceEvenly,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 12.dp),
            ) {
                RegaIconButton(
                    onClick = onPrev,
                    enabled = canSkipPrev && !isListenTogetherGuest,
                    size = 44.dp,
                    containerColor = Color.Transparent,
                    borderColor = Color.Transparent,
                    contentColor = textColor,
                    contentDescription = stringResource(R.string.previous),
                ) {
                    Icon(painterResource(R.drawable.skip_previous), null, Modifier.size(24.dp))
                }
                NabeatPlayButton(
                    isPlaying = isPlaying,
                    onClick = onPlayPause,
                    size = 56.dp,
                )
                RegaIconButton(
                    onClick = onNext,
                    enabled = canSkipNext && !isListenTogetherGuest,
                    size = 44.dp,
                    containerColor = Color.Transparent,
                    borderColor = Color.Transparent,
                    contentColor = textColor,
                    contentDescription = stringResource(R.string.next),
                ) {
                    Icon(painterResource(R.drawable.skip_next), null, Modifier.size(24.dp))
                }
                RegaIconButton(
                    onClick = onOpenQueue,
                    size = 44.dp,
                    containerColor = Color.Transparent,
                    borderColor = Color.Transparent,
                    contentColor = textColor,
                    contentDescription = stringResource(R.string.queue),
                ) {
                    Icon(painterResource(R.drawable.queue_music), null, Modifier.size(22.dp))
                }
            }
        }
    }
}

@Composable
private fun OffsetAdjustPill(
    label: String,
    textColor: Color,
    onClick: () -> Unit,
) {
    Text(
        text = label,
        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
        color = textColor,
        modifier = Modifier
            .clip(CircleShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp),
    )
}
