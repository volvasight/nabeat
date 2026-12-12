/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.sonara.music.ui.component

import com.sonara.music.ui.theme.LocalNabeatStyle
import com.sonara.music.ui.theme.clay
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBarDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sonara.music.ui.component.glass.LocalLiquidGlassEnabled
import com.sonara.music.ui.component.glass.RegaGlassMaterial
import com.sonara.music.ui.component.glass.RegaGlassStyle
import com.sonara.music.ui.component.glass.RegaLiquidGlass
import com.sonara.music.ui.component.glass.regaGlassSpecular
import com.sonara.music.ui.screens.Screens
import com.sonara.music.ui.theme.LocalRegaColors
import com.sonara.music.ui.theme.SonaraLabelStyle
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlin.math.roundToInt

@Stable
private fun isRouteSelected(currentRoute: String?, screenRoute: String, navigationItems: List<Screens>): Boolean {
    if (currentRoute == null) return false
    if (currentRoute == screenRoute) return true
    if (navigationItems.any { it.route == screenRoute } &&
        currentRoute.startsWith("$screenRoute/")) return true

    if (screenRoute == "search_input" &&
        (currentRoute.startsWith("search/") || currentRoute == "search/{query}")) return true

    return false
}

/**
 * NABEAT 1.2.0: Resona-style bottom navigation. A plain, full-width bar docked to the bottom
 * edge (no floating capsule / glass dock). The selected tab shows its icon inside a small
 * filled pill with the label underneath. Colours come from the theme only.
 */
@Composable
fun AppNavigationBar(
    navigationItems: List<Screens>,
    currentRoute: String?,
    onItemClick: (Screens, Boolean) -> Unit,
    modifier: Modifier = Modifier,
    pureBlack: Boolean = false,
    slimNav: Boolean = false,
    onSearchLongClick: (() -> Unit)? = null,
    onHomeLongHold: (() -> Unit)? = null,
) {
    val haptics = LocalHapticFeedback.current
    val viewConfiguration = LocalViewConfiguration.current
    val currentOnItemClick by rememberUpdatedState(onItemClick)
    val nabeatStyle = LocalNabeatStyle.current
    val clayBar = nabeatStyle.depth && !pureBlack

    Box(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (clayBar) {
                    // NABEAT 1.3.0: raised clay/neu bar with rounded top corners.
                    Modifier.clay(
                        shape = RoundedCornerShape(topStart = 22.dp * nabeatStyle.cornerScale, topEnd = 22.dp * nabeatStyle.cornerScale),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        elevation = 8.dp,
                    )
                } else {
                    Modifier.background(if (pureBlack) Color.Black else MaterialTheme.colorScheme.surfaceContainer)
                },
            )
            .windowInsetsPadding(
                NavigationBarDefaults.windowInsets.only(
                    WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal,
                ),
            ),
        contentAlignment = Alignment.TopCenter,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(if (slimNav) com.sonara.music.constants.SlimNavBarHeight else com.sonara.music.constants.NavigationBarHeight),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            navigationItems.forEachIndexed { index, screen ->
                val isSelected = remember(currentRoute, screen.route) {
                    isRouteSelected(currentRoute, screen.route, navigationItems)
                }
                val currentIsSelected by rememberUpdatedState(isSelected)
                val iconRes = remember(isSelected, screen) {
                    if (isSelected) screen.iconIdActive else screen.iconIdInactive
                }

                val isSearchItem = screen == Screens.Search && onSearchLongClick != null
                val isHomeHoldItem = screen == Screens.Home && onHomeLongHold != null
                val interactionSource = remember { MutableInteractionSource() }

                if (isSearchItem || isHomeHoldItem) {
                    LaunchedEffect(interactionSource) {
                        var isLongClick = false
                        interactionSource.interactions.collectLatest { interaction ->
                            when (interaction) {
                                is PressInteraction.Press -> {
                                    isLongClick = false
                                    delay(if (isHomeHoldItem) 15_000L else viewConfiguration.longPressTimeoutMillis)
                                    isLongClick = true
                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    if (isHomeHoldItem) onHomeLongHold?.invoke() else onSearchLongClick?.invoke()
                                }
                                is PressInteraction.Release -> {
                                    if (!isLongClick) currentOnItemClick(screen, currentIsSelected)
                                }
                                is PressInteraction.Cancel -> isLongClick = false
                            }
                        }
                    }
                }

                val pillColor by animateColorAsState(
                    targetValue = if (isSelected) {
                        if (nabeatStyle.depth) nabeatStyle.pill(index) else MaterialTheme.colorScheme.secondaryContainer
                    } else {
                        Color.Transparent
                    },
                    animationSpec = tween(200),
                    label = "navPillColor",
                )
                val iconTint by animateColorAsState(
                    targetValue = if (isSelected) {
                        if (nabeatStyle.depth) nabeatStyle.onPill else MaterialTheme.colorScheme.onSecondaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    animationSpec = tween(200),
                    label = "navIconTint",
                )

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clickable(
                            interactionSource = interactionSource,
                            indication = null,
                            onClick = {
                                if (!isSearchItem && !isHomeHoldItem) {
                                    currentOnItemClick(screen, currentIsSelected)
                                }
                            },
                        ),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .width(60.dp)
                            .height(32.dp)
                            .then(
                                if (nabeatStyle.depth) {
                                    // NABEAT 1.4.0: every tab is its own 3D button. Clay: selected =
                                    // puffy coloured pill; Neon: selected = debossed well with glow icon.
                                    when {
                                        isSelected && nabeatStyle.neu -> Modifier.clay(CircleShape, color = MaterialTheme.colorScheme.surfaceContainer, elevation = 5.dp, pressed = true)
                                        isSelected -> Modifier.clay(CircleShape, color = pillColor, elevation = 6.dp)
                                        else -> Modifier.clay(CircleShape, color = MaterialTheme.colorScheme.surfaceContainerHigh, elevation = 4.dp)
                                    }
                                } else {
                                    Modifier
                                },
                            )
                            .clip(CircleShape)
                            .background(if (nabeatStyle.depth) Color.Transparent else pillColor)
                            .indication(interactionSource, ripple(bounded = true)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            painter = painterResource(id = iconRes),
                            contentDescription = stringResource(screen.titleId),
                            tint = iconTint,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                    if (!slimNav) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = stringResource(screen.titleId),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                            ),
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.onSurface
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun AppNavigationRail(
    navigationItems: List<Screens>,
    currentRoute: String?,
    onItemClick: (Screens, Boolean) -> Unit,
    modifier: Modifier = Modifier,
    pureBlack: Boolean = false,
    onSearchLongClick: (() -> Unit)? = null,
    onHomeLongHold: (() -> Unit)? = null,
) {
    val haptics = LocalHapticFeedback.current
    val viewConfiguration = LocalViewConfiguration.current
    val liquidGlassEnabled = LocalLiquidGlassEnabled.current
    val railItemShape = RoundedCornerShape(if (liquidGlassEnabled) 16.dp else 8.dp)

    val railItemsContent: @Composable () -> Unit = {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .padding(vertical = 12.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            navigationItems.forEach { screen ->
                val isSelected = remember(currentRoute, screen.route) {
                    isRouteSelected(currentRoute, screen.route, navigationItems)
                }
                val currentIsSelected by rememberUpdatedState(isSelected)
                val iconRes = remember(isSelected, screen) {
                    if (isSelected) screen.iconIdActive else screen.iconIdInactive
                }
                val interactionSource = remember { MutableInteractionSource() }
                val isSearchItem = screen == Screens.Search && onSearchLongClick != null
                val isHomeHoldItem = screen == Screens.Home && onHomeLongHold != null

                if (isSearchItem || isHomeHoldItem) {
                    LaunchedEffect(interactionSource) {
                        var isLongClick = false
                        interactionSource.interactions.collectLatest { interaction ->
                            when (interaction) {
                                is PressInteraction.Press -> {
                                    isLongClick = false
                                    delay(if (isHomeHoldItem) 15_000L else viewConfiguration.longPressTimeoutMillis)
                                    isLongClick = true
                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    if (isHomeHoldItem) onHomeLongHold.invoke() else onSearchLongClick?.invoke()
                                }
                                is PressInteraction.Release -> {
                                    if (!isLongClick) onItemClick(screen, currentIsSelected)
                                }
                                is PressInteraction.Cancel -> isLongClick = false
                            }
                        }
                    }
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(railItemShape)
                        .background(
                            if (isSelected) {
                                MaterialTheme.colorScheme.onSurface.copy(alpha = if (liquidGlassEnabled) 0.12f else 0.07f)
                            } else {
                                Color.Transparent
                            },
                            railItemShape,
                        )
                        .then(
                            if (isSelected && liquidGlassEnabled) {
                                Modifier.border(
                                    width = 0.75.dp,
                                    color = LocalRegaColors.current.glassBorder,
                                    shape = railItemShape,
                                )
                            } else {
                                Modifier
                            },
                        )
                        .clickable(
                            interactionSource = interactionSource,
                            indication = ripple(bounded = true),
                            onClick = {
                                if (!isSearchItem && !isHomeHoldItem) {
                                    onItemClick(screen, currentIsSelected)
                                }
                            },
                        )
                        .padding(vertical = 9.dp),
                ) {
                    Icon(
                        painter = painterResource(id = iconRes),
                        contentDescription = stringResource(screen.titleId),
                        tint = if (isSelected) {
                            MaterialTheme.colorScheme.onSurface
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.size(19.dp),
                    )
                    Spacer(Modifier.height(5.dp))
                    Text(
                        text = stringResource(screen.titleId),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = SonaraLabelStyle.copy(fontSize = 8.5.sp, letterSpacing = 0.2.sp),
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.onSurface
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    )
                }
            }
        }
    }

    if (liquidGlassEnabled) {
        Box(
            modifier = modifier
                .width(76.dp)
                .fillMaxHeight()
                .windowInsetsPadding(NavigationBarDefaults.windowInsets.only(WindowInsetsSides.Start))
                .padding(vertical = 8.dp, horizontal = 4.dp),
        ) {
            RegaLiquidGlass(
                modifier = Modifier.fillMaxHeight().fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                borderColor = LocalRegaColors.current.glassBorder,
                style = RegaGlassStyle.preset(
                    material = RegaGlassMaterial.Clear,
                    tint = LocalRegaColors.current.glassTint,
                    borderRadius = 24.dp,
                    elevation = 8.dp,
                ),
                contentAlignment = Alignment.TopCenter,
            ) {
                railItemsContent()
            }
        }
    } else {
        Box(
            modifier = modifier
                .width(76.dp)
                .fillMaxHeight()
                .background(if (pureBlack) Color.Black else MaterialTheme.colorScheme.background)
                .windowInsetsPadding(NavigationBarDefaults.windowInsets.only(WindowInsetsSides.Start)),
        ) {
            railItemsContent()
        }
    }
}
