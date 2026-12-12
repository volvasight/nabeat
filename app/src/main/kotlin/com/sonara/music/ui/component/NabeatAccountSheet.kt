/**
 * NABEAT (C) 2026 — Licensed under GPL-3.0
 *
 * Resona-style account menu. Opened from the avatar in the Home top bar; replaces the old
 * Profile tab (whose dark cards were unreadable on light/Clay themes). All colours come from
 * the active MaterialTheme colour scheme.
 */

package com.sonara.music.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.sonara.music.BuildConfig
import com.sonara.music.R
import com.sonara.music.ui.theme.LocalNabeatStyle
import com.sonara.music.ui.theme.clay

/** Round account avatar: the account picture, or the first letter of the name. */
@Composable
fun NabeatAvatar(
    name: String,
    imageUrl: String?,
    size: Dp,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primary)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        contentAlignment = Alignment.Center,
    ) {
        val initial = name.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "?"
        Text(
            text = initial,
            color = MaterialTheme.colorScheme.onPrimary,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
        )
        if (!imageUrl.isNullOrBlank()) {
            AsyncImage(
                model = imageUrl,
                contentDescription = name,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(size)
                    .clip(CircleShape),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NabeatAccountSheet(
    accountName: String,
    accountImageUrl: String?,
    isLoggedIn: Boolean,
    updateAvailable: Boolean,
    onDismiss: () -> Unit,
    onManageAccount: () -> Unit,
    onConnect: () -> Unit,
    onNavigate: (String) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val nabeatLook = LocalNabeatStyle.current
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        contentColor = MaterialTheme.colorScheme.onSurface,
        shape = RoundedCornerShape(topStart = 28.dp * nabeatLook.cornerScale, topEnd = 28.dp * nabeatLook.cornerScale),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                // NABEAT 1.4.1: scrollable so the last rows are reachable on short screens.
                .verticalScroll(rememberScrollState())
                .padding(bottom = 12.dp),
        ) {
            // Account header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        // NABEAT 1.3.0: the account header becomes a raised clay / neu card.
                        if (nabeatLook.depth) {
                            val headerShape = RoundedCornerShape(22.dp * nabeatLook.cornerScale)
                            Modifier
                                .padding(horizontal = 16.dp, vertical = 6.dp)
                                .clay(headerShape, color = MaterialTheme.colorScheme.surfaceContainerHigh, elevation = 6.dp)
                                .clip(headerShape)
                        } else {
                            Modifier
                        },
                    )
                    .clickable { if (isLoggedIn) onManageAccount() else onConnect() }
                    .padding(horizontal = 20.dp, vertical = 12.dp),
            ) {
                NabeatAvatar(
                    name = accountName,
                    imageUrl = accountImageUrl.takeIf { isLoggedIn },
                    size = 52.dp,
                )
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = accountName.ifBlank { stringResource(R.string.sonara_profile_guest) },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = if (isLoggedIn) {
                            stringResource(R.string.sonara_profile_manage_account_signed_in)
                        } else {
                            stringResource(R.string.sonara_profile_manage_account_guest)
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            HorizontalDivider(
                modifier = Modifier.padding(vertical = 6.dp),
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
            )

            AccountSheetItem(
                iconId = R.drawable.account,
                title = if (isLoggedIn) {
                    stringResource(R.string.sonara_profile_manage_account)
                } else {
                    stringResource(R.string.sonara_guest_notice_action)
                },
                onClick = { if (isLoggedIn) onManageAccount() else onConnect() },
            )
            AccountSheetItem(R.drawable.history, stringResource(R.string.history)) { onNavigate("history") }
            AccountSheetItem(R.drawable.stats, stringResource(R.string.stats)) { onNavigate("stats") }
            AccountSheetItem(R.drawable.equalizer, stringResource(R.string.equalizer)) { onNavigate("equalizer") }
            AccountSheetItem(R.drawable.explore_outlined, stringResource(R.string.mood_and_genres)) {
                onNavigate("mood_and_genres")
            }
            AccountSheetItem(R.drawable.settings, stringResource(R.string.settings)) { onNavigate("settings") }
            AccountSheetItem(
                iconId = R.drawable.info,
                title = stringResource(R.string.about),
                subtitle = "${stringResource(R.string.app_name)} ${BuildConfig.VERSION_NAME}",
                badge = if (updateAvailable) stringResource(R.string.sonara_profile_update) else null,
                onClick = { onNavigate(if (updateAvailable) "settings/updater" else "settings/about") },
            )
        }
    }
}

@Composable
private fun AccountSheetItem(
    iconId: Int,
    title: String,
    subtitle: String? = null,
    badge: String? = null,
    onClick: () -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 24.dp, vertical = 14.dp),
    ) {
        val nabeatLook = LocalNabeatStyle.current
        if (nabeatLook.depth) {
            // NABEAT 1.3.0: small clay icon chip (7 fixed rows, not a lazy list).
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(36.dp)
                    .clay(CircleShape, color = MaterialTheme.colorScheme.surfaceContainerHigh, elevation = 3.dp),
            ) {
                Icon(
                    painter = painterResource(iconId),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp),
                )
            }
        } else {
            Icon(
                painter = painterResource(iconId),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(22.dp),
            )
        }
        Column(Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            if (subtitle != null) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        if (badge != null) {
            Text(
                text = badge,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}
