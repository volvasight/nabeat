/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.sonara.music.ui.screens.settings

import android.content.ActivityNotFoundException
import android.content.Intent
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.painter.Painter
import com.sonara.music.constants.AccountNameKey
import com.sonara.music.constants.AudioNormalizationKey
import com.sonara.music.constants.AudioQuality
import com.sonara.music.constants.AudioQualityKey
import com.sonara.music.constants.AutoTranslateLyricsKey
import com.sonara.music.constants.AutoplayKey
import com.sonara.music.constants.CrossfadeEnabledKey
import com.sonara.music.constants.HideExplicitKey
import com.sonara.music.constants.HideVideoSongsKey
import com.sonara.music.constants.KeepScreenOn
import com.sonara.music.constants.LanguageCodeToName
import com.sonara.music.constants.LyricsRomanizeAsMainKey
import com.sonara.music.constants.TranslateLanguageKey
import com.sonara.music.lyrics.TranslationDefaults
import com.sonara.music.ui.component.EnumDialog
import com.sonara.music.ui.component.glass.SonaraSwitch
import com.sonara.music.utils.rememberEnumPreference
import com.sonara.music.utils.rememberPreference
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.navigation.NavController
import com.sonara.music.BuildConfig
import com.sonara.music.LocalPlayerAwareWindowInsets
import com.sonara.music.R
import com.sonara.music.ui.component.IconButton
import com.sonara.music.ui.component.Material3SettingsGroup
import com.sonara.music.ui.component.Material3SettingsItem
import com.sonara.music.ui.component.ReleaseNotesCard
import com.sonara.music.ui.theme.RegaColor
import com.sonara.music.ui.utils.backToMain
import com.sonara.music.utils.Updater
import com.sonara.music.ui.component.glass.regaTopAppBarGlass
import com.sonara.music.ui.component.glass.regaTopAppBarColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    navController: NavController,
    latestVersionName: String,
) {
    val uriHandler = LocalUriHandler.current
    val context = LocalContext.current
    val showChangelog = com.sonara.music.LocalChangelogState.current
    val isAndroid12OrLater = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val hasAndroidAuto = remember {
        try {
            context.packageManager.getPackageInfo(
                "com.google.android.projection.gearhead", 0
            )
            true
        } catch (e: Exception) {
            false
        }
    }

    val accountName by rememberPreference(AccountNameKey, "")
    var romanizeAsMain by rememberPreference(LyricsRomanizeAsMainKey, false)
    var autoTranslateLyrics by rememberPreference(AutoTranslateLyricsKey, true)
    var translateLanguage by rememberPreference(TranslateLanguageKey, TranslationDefaults.deviceLanguage())
    var crossfadeEnabled by rememberPreference(CrossfadeEnabledKey, false)
    var audioNormalization by rememberPreference(AudioNormalizationKey, true)
    var autoplay by rememberPreference(AutoplayKey, true)
    var hideExplicit by rememberPreference(HideExplicitKey, false)
    var hideVideoSongs by rememberPreference(HideVideoSongsKey, false)
    var keepScreenOn by rememberPreference(KeepScreenOn, false)
    var audioQuality by rememberEnumPreference(AudioQualityKey, AudioQuality.AUTO)
    var showLanguageDialog by rememberSaveable { mutableStateOf(false) }
    var showQualityDialog by rememberSaveable { mutableStateOf(false) }

    Scaffold(
        containerColor = RegaColor.Background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.settings),
                        style = MaterialTheme.typography.titleLarge,
                        color = RegaColor.TextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = navController::navigateUp,
                        onLongClick = navController::backToMain
                    ) {
                        Icon(
                            painterResource(R.drawable.arrow_back),
                            contentDescription = null,
                            tint = RegaColor.TextPrimary
                        )
                    }
                },
                colors = regaTopAppBarColors(TopAppBarDefaults.topAppBarColors(
                    containerColor = RegaColor.Background,
                    titleContentColor = RegaColor.TextPrimary
                )),
                modifier = Modifier.regaTopAppBarGlass(),
            )
        }
    ) { paddingValues ->
        Column(
            Modifier
                .fillMaxSize()
                .background(RegaColor.Background)
                .padding(paddingValues)
                .windowInsetsPadding(
                    LocalPlayerAwareWindowInsets.current.only(
                        WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom
                    )
                )
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            // NABEAT (Resona layout): one flat list — account, general, Appearance, Lyrics,
            // Playback, Audio quality, Storage, Updates, About. Every Sonara sub-screen is still
            // reachable from here ("More …" rows), nothing was removed.
            if (showLanguageDialog) {
                EnumDialog(
                    onDismiss = { showLanguageDialog = false },
                    onSelect = {
                        translateLanguage = it
                        showLanguageDialog = false
                    },
                    title = stringResource(R.string.lyrics_translate_into),
                    current = translateLanguage,
                    values = LanguageCodeToName.keys.sortedBy { LanguageCodeToName[it] },
                    valueText = { LanguageCodeToName[it] ?: it },
                )
            }
            if (showQualityDialog) {
                EnumDialog(
                    onDismiss = { showQualityDialog = false },
                    onSelect = {
                        audioQuality = it
                        showQualityDialog = false
                    },
                    title = stringResource(R.string.audio_quality),
                    current = audioQuality,
                    values = AudioQuality.entries.toList(),
                    valueText = { audioQualityLabel(it) },
                )
            }

            Material3SettingsGroup(
                items = listOf(
                    if (accountName.isNotBlank()) {
                        Material3SettingsItem(
                            icon = painterResource(R.drawable.account),
                            title = { Text(accountName) },
                            description = { Text(stringResource(R.string.settings_account_desc)) },
                            onClick = { navController.navigate("account") },
                        )
                    } else {
                        Material3SettingsItem(
                            icon = painterResource(R.drawable.account),
                            title = { Text(stringResource(R.string.settings_sign_in)) },
                            description = { Text(stringResource(R.string.settings_sign_in_desc)) },
                            onClick = { navController.navigate("login") },
                        )
                    },
                ),
            )

            Spacer(modifier = Modifier.height(14.dp))

            Material3SettingsGroup(
                items = buildList {
                    add(
                        Material3SettingsItem(
                            icon = painterResource(R.drawable.notification),
                            title = { Text(stringResource(R.string.settings_section_notifications)) },
                            description = { Text(stringResource(R.string.notifications_settings_desc)) },
                            onClick = { navController.navigate("settings/privacy") },
                        ),
                    )
                    add(
                        Material3SettingsItem(
                            icon = painterResource(R.drawable.library_music),
                            title = { Text(stringResource(R.string.content)) },
                            description = { Text(stringResource(R.string.library_settings_desc)) },
                            onClick = { navController.navigate("settings/content") },
                        ),
                    )
                    add(
                        Material3SettingsItem(
                            icon = painterResource(R.drawable.link),
                            title = { Text(stringResource(R.string.integrations)) },
                            onClick = { navController.navigate("settings/integrations") },
                        ),
                    )
                    if (hasAndroidAuto) {
                        add(
                            Material3SettingsItem(
                                icon = painterResource(R.drawable.ic_android_auto),
                                title = { Text(stringResource(R.string.android_auto)) },
                                onClick = { navController.navigate("settings/android_auto") },
                            ),
                        )
                    }
                },
            )

            Spacer(modifier = Modifier.height(14.dp))

            Material3SettingsGroup(
                title = stringResource(R.string.settings_section_appearance),
                items = listOf(
                    Material3SettingsItem(
                        icon = painterResource(R.drawable.palette),
                        title = { Text(stringResource(R.string.theme)) },
                        onClick = { navController.navigate("settings/appearance/theme") },
                    ),
                    Material3SettingsItem(
                        icon = painterResource(R.drawable.tune),
                        title = { Text(stringResource(R.string.appearance)) },
                        onClick = { navController.navigate("settings/appearance") },
                    ),
                ),
            )

            Spacer(modifier = Modifier.height(14.dp))

            Material3SettingsGroup(
                title = stringResource(R.string.settings_section_lyrics),
                items = listOf(
                    Material3SettingsItem(
                        icon = painterResource(R.drawable.language),
                        title = { Text(stringResource(R.string.lyrics_romanize_title)) },
                        onClick = { navController.navigate("settings/content/romanization") },
                    ),
                    settingsSwitchItem(
                        icon = painterResource(R.drawable.lyrics),
                        title = stringResource(R.string.lyrics_romanize_as_main),
                        checked = romanizeAsMain,
                        onCheckedChange = { romanizeAsMain = it },
                    ),
                    settingsSwitchItem(
                        icon = painterResource(R.drawable.translate),
                        title = stringResource(R.string.lyrics_auto_translate),
                        description = stringResource(R.string.lyrics_auto_translate_desc),
                        checked = autoTranslateLyrics,
                        onCheckedChange = { autoTranslateLyrics = it },
                    ),
                    Material3SettingsItem(
                        icon = painterResource(R.drawable.language),
                        title = { Text(stringResource(R.string.lyrics_translate_into)) },
                        description = { Text(LanguageCodeToName[translateLanguage] ?: translateLanguage) },
                        onClick = { showLanguageDialog = true },
                    ),
                    Material3SettingsItem(
                        icon = painterResource(R.drawable.tune),
                        title = { Text(stringResource(R.string.ai_lyrics_translation)) },
                        description = { Text(stringResource(R.string.settings_translation_provider_desc)) },
                        onClick = { navController.navigate("settings/ai") },
                    ),
                ),
            )

            // NABEAT 1.2.0: optional own API key for natural AI translation (Google stays the default).
            Spacer(modifier = Modifier.height(14.dp))
            NabeatOwnApiTranslationGroup()

            Spacer(modifier = Modifier.height(14.dp))

            Material3SettingsGroup(
                title = stringResource(R.string.settings_section_playback),
                items = listOf(
                    settingsSwitchItem(
                        icon = painterResource(R.drawable.play),
                        title = stringResource(R.string.crossfade),
                        checked = crossfadeEnabled,
                        onCheckedChange = { crossfadeEnabled = it },
                    ),
                    settingsSwitchItem(
                        icon = painterResource(R.drawable.graphic_eq),
                        title = stringResource(R.string.audio_normalization),
                        checked = audioNormalization,
                        onCheckedChange = { audioNormalization = it },
                    ),
                    settingsSwitchItem(
                        icon = painterResource(R.drawable.queue_music),
                        title = stringResource(R.string.autoplay),
                        checked = autoplay,
                        onCheckedChange = { autoplay = it },
                    ),
                    settingsSwitchItem(
                        icon = painterResource(R.drawable.explicit),
                        title = stringResource(R.string.hide_explicit),
                        checked = hideExplicit,
                        onCheckedChange = { hideExplicit = it },
                    ),
                    settingsSwitchItem(
                        icon = painterResource(R.drawable.slow_motion_video),
                        title = stringResource(R.string.hide_video_songs),
                        checked = hideVideoSongs,
                        onCheckedChange = { hideVideoSongs = it },
                    ),
                    settingsSwitchItem(
                        icon = painterResource(R.drawable.screenshot),
                        title = stringResource(R.string.keep_screen_on_when_player_is_expanded),
                        checked = keepScreenOn,
                        onCheckedChange = { keepScreenOn = it },
                    ),
                    Material3SettingsItem(
                        icon = painterResource(R.drawable.equalizer),
                        title = { Text(stringResource(R.string.equalizer)) },
                        onClick = { navController.navigate("equalizer") },
                    ),
                    Material3SettingsItem(
                        icon = painterResource(R.drawable.tune),
                        title = { Text(stringResource(R.string.player_and_audio)) },
                        description = { Text(stringResource(R.string.settings_more_player_desc)) },
                        onClick = { navController.navigate("settings/player") },
                    ),
                ),
            )

            Spacer(modifier = Modifier.height(14.dp))

            Material3SettingsGroup(
                title = stringResource(R.string.audio_quality),
                items = listOf(
                    Material3SettingsItem(
                        icon = painterResource(R.drawable.graphic_eq),
                        title = { Text(stringResource(R.string.settings_streaming_quality)) },
                        description = { Text(audioQualityLabel(audioQuality)) },
                        onClick = { showQualityDialog = true },
                    ),
                ),
            )

            Spacer(modifier = Modifier.height(14.dp))

            Material3SettingsGroup(
                title = stringResource(R.string.settings_section_storage),
                items = listOf(
                    Material3SettingsItem(
                        icon = painterResource(R.drawable.download),
                        title = { Text(stringResource(R.string.storage)) },
                        description = { Text(stringResource(R.string.downloads_settings_desc)) },
                        onClick = { navController.navigate("settings/storage") },
                    ),
                    Material3SettingsItem(
                        icon = painterResource(R.drawable.restore),
                        title = { Text(stringResource(R.string.backup_restore)) },
                        onClick = { navController.navigate("settings/backup_restore") },
                    ),
                ),
            )

            Spacer(modifier = Modifier.height(14.dp))

            Material3SettingsGroup(
                title = stringResource(R.string.settings_section_updates),
                items = buildList {
                    if (BuildConfig.UPDATER_AVAILABLE) {
                        add(
                            Material3SettingsItem(
                                icon = painterResource(R.drawable.update),
                                title = { Text(stringResource(R.string.updater)) },
                                description = { Text("Software updates and release channels") },
                                onClick = { navController.navigate("settings/updater") }
                            )
                        )
                    }
                    add(
                        Material3SettingsItem(
                            icon = painterResource(R.drawable.newspaper),
                            title = { Text(stringResource(R.string.changelog)) },
                            description = { Text("What\'s new in NABEAT") },
                            onClick = { showChangelog.value = true }
                        )
                    )
                    if (BuildConfig.UPDATER_AVAILABLE && latestVersionName != BuildConfig.BASE_VERSION_NAME) {
                        val releaseInfo = Updater.getCachedLatestRelease()
                        val downloadUrl = releaseInfo?.let { Updater.getDownloadUrlForCurrentVariant(it) }

                        if (downloadUrl != null) {
                            add(
                                Material3SettingsItem(
                                    icon = painterResource(R.drawable.update),
                                    title = {
                                        Text(text = stringResource(R.string.new_version_available))
                                    },
                                    description = {
                                        Text(
                                            text = latestVersionName,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    },
                                    showBadge = true,
                                    onClick = { uriHandler.openUri(downloadUrl) }
                                )
                            )
                        }
                    }
                }
            )

            if (BuildConfig.UPDATER_AVAILABLE && latestVersionName != BuildConfig.BASE_VERSION_NAME) {
                Spacer(modifier = Modifier.height(14.dp))
                ReleaseNotesCard()
            }

            Spacer(modifier = Modifier.height(14.dp))

            Material3SettingsGroup(
                title = stringResource(R.string.settings_section_about),
                items = buildList {
                    add(
                        Material3SettingsItem(
                            icon = painterResource(R.drawable.info),
                            title = { Text(stringResource(R.string.settings_about_licenses)) },
                            description = { Text("NABEAT v${BuildConfig.VERSION_NAME} • Open-source licenses") },
                            onClick = { navController.navigate("settings/about") }
                        )
                    )
                    if (isAndroid12OrLater) {
                        add(
                            Material3SettingsItem(
                                icon = painterResource(R.drawable.link),
                                title = { Text(stringResource(R.string.default_links)) },
                                description = { Text("Open YouTube Music links directly in NABEAT") },
                                onClick = {
                                    try {
                                        val intent = Intent(
                                            Settings.ACTION_APP_OPEN_BY_DEFAULT_SETTINGS,
                                            "package:${context.packageName}".toUri()
                                        )
                                        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        context.startActivity(intent)
                                    } catch (e: Exception) {
                                        Toast.makeText(
                                            context,
                                            R.string.open_app_settings_error,
                                            Toast.LENGTH_LONG
                                        ).show()
                                    }
                                }
                            )
                        )
                    }
                }
            )

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

/** Settings row with a trailing switch; tapping the row toggles it too. */
@Composable
private fun settingsSwitchItem(
    icon: Painter,
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    description: String? = null,
): Material3SettingsItem = Material3SettingsItem(
    icon = icon,
    title = { Text(title) },
    description = if (description != null) (@Composable { Text(description) }) else null,
    trailingContent = {
        SonaraSwitch(
            checked = checked,
            onCheckedChange = onCheckedChange,
        )
    },
    onClick = { onCheckedChange(!checked) },
)

@Composable
private fun audioQualityLabel(quality: AudioQuality): String = when (quality) {
    AudioQuality.AUTO -> stringResource(R.string.audio_quality_auto)
    AudioQuality.HIGH -> stringResource(R.string.audio_quality_high)
    AudioQuality.LOW -> stringResource(R.string.audio_quality_low)
}
