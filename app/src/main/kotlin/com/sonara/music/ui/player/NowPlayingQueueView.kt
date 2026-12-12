/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.sonara.music.ui.player

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.toMutableStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.Player
import coil3.compose.AsyncImage
import com.sonara.music.LocalPlayerConnection
import com.sonara.music.R
import com.sonara.music.constants.QueueEditLockKey
import com.sonara.music.extensions.metadata
import com.sonara.music.extensions.toggleRepeatMode
import com.sonara.music.models.MediaMetadata
import com.sonara.music.ui.component.BottomSheetState
import com.sonara.music.ui.component.glass.RegaGlassMaterial
import com.sonara.music.ui.component.glass.RegaGlassStyle
import com.sonara.music.ui.component.glass.RegaIconButton
import com.sonara.music.ui.component.glass.RegaLiquidGlass
import com.sonara.music.ui.component.glass.RegaPlayButton
import com.sonara.music.ui.theme.LocalRegaColors
import com.sonara.music.ui.theme.NabeatTokens
import com.sonara.music.utils.makeTimeString
import com.sonara.music.utils.rememberPreference

@Composable
internal fun NowPlayingQueueView(
    playerBottomSheetState: BottomSheetState,
    mediaMetadata: MediaMetadata?,
    pureBlack: Boolean,
    isPlaying: Boolean,
    isListenTogetherGuest: Boolean,
    textColor: Color,
    primaryButtonColor: Color,
    primaryIconColor: Color,
    canSkipPrev: Boolean,
    canSkipNext: Boolean,
    onBackToMain: () -> Unit,
    onOpenLyrics: () -> Unit,
    onPrev: () -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val playerConnection = LocalPlayerConnection.current ?: return
    val regaColors = LocalRegaColors.current
    val queueWindows by playerConnection.queueWindows.collectAsStateWithLifecycle()
    val queueTitle by playerConnection.queueTitle.collectAsStateWithLifecycle()
    val shuffleModeEnabled by playerConnection.shuffleModeEnabled.collectAsStateWithLifecycle()
    val repeatMode by playerConnection.repeatMode.collectAsStateWithLifecycle()

    var locked by rememberPreference(QueueEditLockKey, defaultValue = true)
    var inSelectMode by rememberSaveable { mutableStateOf(false) }
    val selection = rememberSaveable(
        saver = listSaver<MutableList<String>, String>(
            save = { it.toList() },
            restore = { it.toMutableStateList() },
        ),
    ) { mutableStateListOf() }
    val snackbarHostState = remember { SnackbarHostState() }

    val queueLength = remember(queueWindows) {
        queueWindows.sumOf { it.mediaItem.metadata?.duration ?: 0 }
    }

    if (inSelectMode) {
        BackHandler {
            inSelectMode = false
            selection.clear()
        }
    }

    CompositionLocalProvider(LocalContentColor provides textColor) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .windowInsetsPadding(WindowInsets.systemBars.only(WindowInsetsSides.Horizontal)),
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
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
                            modifier = Modifier.size(20.dp),
                        )
                    }

                    // NABEAT (Resona): "Up next" + "Playing from <source>", Clear on the right.
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(vertical = 2.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.up_next),
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = textColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        val source = queueTitle?.takeIf { it.isNotBlank() }
                        Text(
                            text = if (source != null) {
                                stringResource(R.string.playing_from, source)
                            } else {
                                "${pluralStringResource(R.plurals.n_song, queueWindows.size, queueWindows.size)} • ${makeTimeString(queueLength * 1000L)}"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = textColor.copy(alpha = 0.66f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.basicMarquee(iterations = 1, initialDelayMillis = 2000),
                        )
                    }

                    Text(
                        text = stringResource(R.string.clear),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = if (isListenTogetherGuest) textColor.copy(alpha = 0.35f) else NabeatTokens.accent(),
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(enabled = !isListenTogetherGuest) {
                                val player = playerConnection.player
                                val from = player.currentMediaItemIndex + 1
                                val to = player.mediaItemCount
                                if (from in 1 until to) player.removeMediaItems(from, to)
                            }
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                    )

                    RegaIconButton(
                        onClick = { locked = !locked },
                        size = 40.dp,
                        containerColor = Color.Transparent,
                        borderColor = Color.Transparent,
                        contentColor = textColor,
                    ) {
                        Icon(
                            painter = painterResource(if (locked) R.drawable.lock else R.drawable.lock_open),
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }

                QueueInnerContent(
                    playerBottomSheetState = playerBottomSheetState,
                    sheetState = null,
                    background = Color.Transparent,
                    pureBlack = pureBlack,
                    locked = locked,
                    onToggleLock = { locked = !locked },
                    inSelectMode = inSelectMode,
                    selection = selection,
                    onEnterSelectionMode = { mediaId ->
                        inSelectMode = true
                        if (mediaId !in selection) selection.add(mediaId)
                    },
                    onExitSelectionMode = {
                        inSelectMode = false
                        selection.clear()
                    },
                    snackbarHostState = snackbarHostState,
                    showTopBar = false,
                    showBottomBar = false,
                    contentTopPadding = 8.dp,
                    contentBottomPadding = 88.dp,
                    modifier = Modifier.weight(1f),
                )
            }

            // NABEAT (Resona): floating "Shuffle" pill; the rest of the transport lives on
            // the player screen (one tap back). Lyrics stays reachable from here too.
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 20.dp, vertical = 16.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .clip(NabeatTokens.PillShape)
                        .background(
                            if (shuffleModeEnabled) NabeatTokens.accent() else NabeatTokens.floatingPill(),
                        )
                        .clickable(enabled = !isListenTogetherGuest) {
                            playerConnection.player.shuffleModeEnabled = !shuffleModeEnabled
                        }
                        .padding(horizontal = 22.dp, vertical = 14.dp),
                ) {
                    val pillContent = if (shuffleModeEnabled) NabeatTokens.onAccent() else NabeatTokens.onFloatingPill()
                    Icon(
                        painter = painterResource(if (shuffleModeEnabled) R.drawable.shuffle_on else R.drawable.shuffle),
                        contentDescription = null,
                        tint = pillContent,
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        text = stringResource(R.string.shuffle),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = pillContent,
                    )
                }

                RegaIconButton(
                    onClick = onOpenLyrics,
                    size = 48.dp,
                    containerColor = NabeatTokens.floatingPill(),
                    borderColor = Color.Transparent,
                    contentColor = NabeatTokens.onFloatingPill(),
                    contentDescription = stringResource(R.string.lyrics),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.lyrics),
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
    }
}
