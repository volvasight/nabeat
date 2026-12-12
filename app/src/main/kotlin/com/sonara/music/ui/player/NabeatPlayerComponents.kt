/**
 * NABEAT (C) 2026 — Licensed under GPL-3.0
 *
 * Resona-inspired player building blocks: bottom tab row (Lyrics · Queue · Sleep timer),
 * accent play button with a soft glow, the small accent line above the title, and the
 * sleep-timer sheet. Colours come from [NabeatTokens] so the theme can be swapped later.
 */

package com.sonara.music.ui.player

import com.sonara.music.ui.theme.LocalNabeatStyle
import com.sonara.music.ui.theme.clay
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.sonara.music.R
import com.sonara.music.ui.theme.NabeatTokens

/** Which bottom tab of the player is currently open. */
enum class PlayerTab { LYRICS, QUEUE, SLEEP_TIMER }

/** Preset durations of the sleep-timer sheet, in minutes. */
internal val SleepTimerPresetsMinutes = listOf(5, 10, 15, 30, 45, 60)

/**
 * Bottom row of the player: icon + label for Lyrics, Queue and Sleep timer.
 * The active entry becomes a filled accent pill.
 */
@Composable
internal fun PlayerTabBar(
    activeTab: PlayerTab?,
    sleepTimerActive: Boolean,
    sleepTimerLabel: String?,
    textColor: Color,
    onLyrics: () -> Unit,
    onQueue: () -> Unit,
    onSleepTimer: () -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PlayerTabItem(
            iconRes = R.drawable.lyrics,
            label = stringResource(R.string.lyrics),
            active = activeTab == PlayerTab.LYRICS,
            textColor = textColor,
            compact = compact,
            onClick = onLyrics,
        )
        PlayerTabItem(
            iconRes = R.drawable.queue_music,
            label = stringResource(R.string.queue),
            active = activeTab == PlayerTab.QUEUE,
            textColor = textColor,
            compact = compact,
            onClick = onQueue,
        )
        PlayerTabItem(
            iconRes = R.drawable.bedtime,
            label = sleepTimerLabel ?: stringResource(R.string.sleep_timer),
            active = activeTab == PlayerTab.SLEEP_TIMER || sleepTimerActive,
            textColor = textColor,
            compact = compact,
            onClick = onSleepTimer,
        )
    }
}

@Composable
private fun PlayerTabItem(
    iconRes: Int,
    label: String,
    active: Boolean,
    textColor: Color,
    compact: Boolean,
    onClick: () -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    val accent = NabeatTokens.accent()
    val onAccent = NabeatTokens.onAccent()
    val container by animateColorAsState(
        targetValue = if (active) accent else Color.Transparent,
        animationSpec = tween(200),
        label = "playerTabContainer",
    )
    val content by animateColorAsState(
        targetValue = if (active) onAccent else textColor.copy(alpha = 0.82f),
        animationSpec = tween(200),
        label = "playerTabContent",
    )
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier
            .clip(RoundedCornerShape(18.dp))
            .background(container)
            .clickable(role = Role.Tab) {
                haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
                onClick()
            }
            .padding(horizontal = 14.dp, vertical = if (compact) 6.dp else 8.dp),
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = null,
            tint = content,
            modifier = Modifier.size(if (compact) 20.dp else 24.dp),
        )
        Spacer(Modifier.height(3.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
            color = content,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** Large round accent play/pause button with a soft glow behind it. */
@Composable
internal fun NabeatPlayButton(
    isPlaying: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 72.dp,
    enabled: Boolean = true,
    contentDescription: String? = null,
) {
    val accent = NabeatTokens.accent()
    val onAccent = NabeatTokens.onAccent()
    val glow = NabeatTokens.accentGlow()
    val nabeatLook = LocalNabeatStyle.current
    val haptics = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled) 0.93f else 1f,
        animationSpec = spring(dampingRatio = 0.7f, stiffness = 500f),
        label = "nabeatPlayScale",
    )
    val description = contentDescription ?: stringResource(R.string.play_pause)
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .then(
                if (nabeatLook.depth) {
                    // NABEAT 1.3.0: puffy clay / neu play button filled with the theme's accent
                    // gradient; Neon Elegan adds a neon halo. Pressed = debossed.
                    Modifier
                        .clay(
                            shape = CircleShape,
                            elevation = if (isPressed && enabled) 2.dp else 9.dp,
                            pressed = isPressed && enabled,
                            glow = true,
                            brush = nabeatLook.accentBrush,
                        )
                        .clip(CircleShape)
                } else {
                    Modifier
                        .drawBehind {
                            // Soft glow, slightly below centre like a light shadow.
                            val radius = this.size.minDimension * 0.85f
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(glow, Color.Transparent),
                                    center = Offset(center.x, center.y + this.size.minDimension * 0.12f),
                                    radius = radius,
                                ),
                                radius = radius,
                                center = Offset(center.x, center.y + this.size.minDimension * 0.12f),
                            )
                        }
                        .clip(CircleShape)
                        .background(if (enabled) accent else accent.copy(alpha = 0.4f))
                },
            )
            .clickable(
                enabled = enabled,
                role = Role.Button,
                interactionSource = interactionSource,
                indication = null,
            ) {
                haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
                onClick()
            }
            .semantics { this.contentDescription = description },
    ) {
        AnimatedContent(
            targetState = isPlaying,
            transitionSpec = {
                (scaleIn(initialScale = 0.6f) + fadeIn(tween(110))) togetherWith
                    (scaleOut(targetScale = 0.6f) + fadeOut(tween(90)))
            },
            label = "nabeatPlayIcon",
        ) { playing ->
            Icon(
                painter = painterResource(if (playing) R.drawable.pause else R.drawable.play),
                contentDescription = null,
                tint = if (nabeatLook.depth) nabeatLook.onAccentGradient else onAccent,
                modifier = Modifier.size(size * 0.42f),
            )
        }
    }
}

/** Small accent bar + note glyph shown above the track title. */
@Composable
internal fun NowPlayingAccentLine(
    textColor: Color,
    modifier: Modifier = Modifier,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier,
    ) {
        Box(
            modifier = Modifier
                .width(3.dp)
                .height(16.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(NabeatTokens.accent()),
        )
        Spacer(Modifier.width(10.dp))
        Icon(
            painter = painterResource(R.drawable.music_note),
            contentDescription = null,
            tint = textColor.copy(alpha = 0.8f),
            modifier = Modifier.size(14.dp),
        )
    }
}

/**
 * Sleep-timer sheet body (shown through the app's menu bottom sheet):
 * 5 / 10 / 15 / 30 / 45 / 60 minutes, End of song, Custom…, and Turn off when active.
 */
@Composable
internal fun ColumnScope.SleepTimerSheet(
    isActive: Boolean,
    remainingLabel: String?,
    onSelectMinutes: (Int) -> Unit,
    onEndOfSong: () -> Unit,
    onCustom: () -> Unit,
    onTurnOff: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 16.dp),
    ) {
        Text(
            text = stringResource(R.string.sleep_timer),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp),
        )
        if (isActive && remainingLabel != null) {
            Text(
                text = stringResource(R.string.sleep_timer_remaining, remainingLabel),
                style = MaterialTheme.typography.bodyMedium,
                color = NabeatTokens.accent(),
                modifier = Modifier.padding(horizontal = 24.dp).padding(bottom = 8.dp),
            )
        }
        SleepTimerPresetsMinutes.forEach { minutes ->
            SleepTimerRow(
                text = pluralStringResource(R.plurals.minute, minutes, minutes),
                onClick = { onSelectMinutes(minutes) },
            )
        }
        SleepTimerRow(text = stringResource(R.string.end_of_song), onClick = onEndOfSong)
        SleepTimerRow(text = stringResource(R.string.sleep_timer_custom), onClick = onCustom)
        if (isActive) {
            HorizontalDivider(
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 4.dp),
                color = MaterialTheme.colorScheme.outlineVariant,
            )
            SleepTimerRow(
                text = stringResource(R.string.sleep_timer_turn_off),
                color = MaterialTheme.colorScheme.error,
                onClick = onTurnOff,
            )
        }
    }
}

@Composable
private fun SleepTimerRow(
    text: String,
    onClick: () -> Unit,
    color: Color = MaterialTheme.colorScheme.onSurface,
) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyLarge,
        color = color,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 24.dp, vertical = 14.dp),
    )
}
