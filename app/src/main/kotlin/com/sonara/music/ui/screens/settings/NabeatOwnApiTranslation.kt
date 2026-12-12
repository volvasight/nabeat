/**
 * NABEAT (C) 2026 — Licensed under GPL-3.0
 *
 * Settings > Lyrics: "Better translation (use your own API)".
 * Google gtx stays the free default for everyone. Users who paste their own key
 * (OpenRouter / KIE.ai / DeepL / Custom OpenAI-compatible endpoint) get AI translation;
 * any AI error silently falls back to Google for that song (see LyricsTranslationHelper).
 * Keys are stored only in the app's local preferences, never in the repo.
 */

package com.sonara.music.ui.screens.settings

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.TextFieldValue
import com.sonara.music.R
import com.sonara.music.api.DeepLService
import com.sonara.music.api.GoogleTranslateService
import com.sonara.music.api.OpenRouterService
import com.sonara.music.api.TranslationApiException
import com.sonara.music.constants.AiProviderKey
import com.sonara.music.constants.DeeplApiKey
import com.sonara.music.constants.KieApiKey
import com.sonara.music.constants.LanguageCodeToName
import com.sonara.music.constants.OpenRouterApiKey
import com.sonara.music.constants.OpenRouterBaseUrlKey
import com.sonara.music.constants.OpenRouterDefaultModel
import com.sonara.music.constants.OpenRouterModelKey
import com.sonara.music.constants.TranslateLanguageKey
import com.sonara.music.lyrics.TranslationDefaults
import com.sonara.music.ui.component.EnumDialog
import com.sonara.music.ui.component.Material3SettingsGroup
import com.sonara.music.ui.component.Material3SettingsItem
import com.sonara.music.ui.component.TextFieldDialog
import com.sonara.music.utils.rememberPreference
import kotlinx.coroutines.launch

private const val PROVIDER_CUSTOM = "Custom"
private const val CUSTOM_MODEL_INPUT = "custom_input"
private const val SAMPLE_LINE = "So come rain on my parade"

private val OwnApiProviders = listOf(
    TranslationDefaults.PROVIDER_GOOGLE,
    TranslationDefaults.PROVIDER_OPENROUTER,
    TranslationDefaults.PROVIDER_KIE,
    TranslationDefaults.PROVIDER_DEEPL,
    PROVIDER_CUSTOM,
)

private val OpenRouterSuggestedModels = TranslationDefaults.OPENROUTER_FREE_MODELS + listOf(
    "~google/gemini-flash-latest",
    "~openai/gpt-mini-latest",
)

private fun maskKey(key: String): String =
    if (key.length <= 4) "••••" else "••••••••" + key.takeLast(4)

@Composable
fun NabeatOwnApiTranslationGroup() {
    var aiProvider by rememberPreference(AiProviderKey, TranslationDefaults.DEFAULT_PROVIDER)
    var openRouterApiKey by rememberPreference(OpenRouterApiKey, "")
    var openRouterBaseUrl by rememberPreference(OpenRouterBaseUrlKey, TranslationDefaults.OPENROUTER_URL)
    var openRouterModel by rememberPreference(OpenRouterModelKey, OpenRouterDefaultModel)
    var deeplApiKey by rememberPreference(DeeplApiKey, "")
    var kieApiKey by rememberPreference(KieApiKey, "")
    val translateLanguage by rememberPreference(TranslateLanguageKey, TranslationDefaults.deviceLanguage())

    // Providers outside this simple list (OpenAI, Claude, … from the advanced screen) count as Custom here.
    val shownProvider = if (aiProvider in OwnApiProviders) aiProvider else PROVIDER_CUSTOM
    val isGoogle = aiProvider == TranslationDefaults.PROVIDER_GOOGLE
    val currentKey = when (aiProvider) {
        TranslationDefaults.PROVIDER_KIE -> kieApiKey
        TranslationDefaults.PROVIDER_DEEPL -> deeplApiKey
        else -> openRouterApiKey
    }
    val active = TranslationDefaults.resolve(
        provider = aiProvider,
        apiKey = openRouterApiKey,
        baseUrl = openRouterBaseUrl,
        model = openRouterModel,
        deeplApiKey = deeplApiKey,
        kieApiKey = kieApiKey,
    )
    val modelChoices = when (aiProvider) {
        TranslationDefaults.PROVIDER_OPENROUTER -> OpenRouterSuggestedModels
        TranslationDefaults.PROVIDER_KIE -> TranslationDefaults.KIE_MODELS
        else -> emptyList()
    }

    var showProviderDialog by rememberSaveable { mutableStateOf(false) }
    var showKeyDialog by rememberSaveable { mutableStateOf(false) }
    var showBaseUrlDialog by rememberSaveable { mutableStateOf(false) }
    var showModelDialog by rememberSaveable { mutableStateOf(false) }
    var showCustomModelDialog by rememberSaveable { mutableStateOf(false) }
    var testing by remember { mutableStateOf(false) }
    var testResult by remember { mutableStateOf<Pair<Boolean, String>?>(null) }

    val scope = rememberCoroutineScope()
    val uriHandler = LocalUriHandler.current
    val googleName = stringResource(R.string.nabeat_own_api_google_free)
    val noKeyText = stringResource(R.string.nabeat_own_api_no_key)
    val errAuth = stringResource(R.string.nabeat_tr_err_auth)
    val errCredits = stringResource(R.string.nabeat_tr_err_credits)
    val errBusy = stringResource(R.string.nabeat_tr_err_busy)
    val errModel = stringResource(R.string.nabeat_tr_err_model)
    val errProvider = stringResource(R.string.nabeat_tr_err_provider)
    val errParse = stringResource(R.string.nabeat_tr_err_parse)
    val errNetwork = stringResource(R.string.nabeat_tr_err_network)

    if (showProviderDialog) {
        EnumDialog(
            onDismiss = { showProviderDialog = false },
            onSelect = { selected ->
                aiProvider = selected
                when (selected) {
                    TranslationDefaults.PROVIDER_OPENROUTER -> {
                        openRouterBaseUrl = TranslationDefaults.OPENROUTER_URL
                        if (!openRouterModel.contains('/')) openRouterModel = TranslationDefaults.OPENROUTER_FREE_MODEL
                    }
                    TranslationDefaults.PROVIDER_KIE -> {
                        if (openRouterModel !in TranslationDefaults.KIE_MODELS) {
                            openRouterModel = TranslationDefaults.KIE_DEFAULT_MODEL
                        }
                        openRouterBaseUrl = TranslationDefaults.kieUrl(openRouterModel)
                    }
                    PROVIDER_CUSTOM -> {
                        if (openRouterBaseUrl.contains("openrouter.ai") || TranslationDefaults.isKieUrl(openRouterBaseUrl)) {
                            openRouterBaseUrl = ""
                        }
                    }
                    else -> Unit
                }
                testResult = null
                showProviderDialog = false
            },
            title = stringResource(R.string.nabeat_own_api_provider),
            current = shownProvider,
            values = OwnApiProviders,
            valueText = { if (it == TranslationDefaults.PROVIDER_GOOGLE) googleName else it },
        )
    }

    if (showKeyDialog) {
        TextFieldDialog(
            title = { Text(stringResource(R.string.nabeat_own_api_key_paste)) },
            initialTextFieldValue = TextFieldValue(text = currentKey),
            isInputValid = { true },
            onDone = { value ->
                val trimmed = value.trim()
                when (aiProvider) {
                    TranslationDefaults.PROVIDER_KIE -> kieApiKey = trimmed
                    TranslationDefaults.PROVIDER_DEEPL -> deeplApiKey = trimmed
                    else -> openRouterApiKey = trimmed
                }
                testResult = null
                showKeyDialog = false
            },
            onDismiss = { showKeyDialog = false },
        )
    }

    if (showBaseUrlDialog) {
        TextFieldDialog(
            title = { Text(stringResource(R.string.ai_base_url)) },
            initialTextFieldValue = TextFieldValue(text = openRouterBaseUrl),
            isInputValid = { it.isBlank() || it.trim().startsWith("https://") },
            onDone = {
                openRouterBaseUrl = it.trim()
                showBaseUrlDialog = false
            },
            onDismiss = { showBaseUrlDialog = false },
        )
    }

    if (showModelDialog) {
        EnumDialog(
            onDismiss = { showModelDialog = false },
            onSelect = { selected ->
                if (selected == CUSTOM_MODEL_INPUT) {
                    showCustomModelDialog = true
                } else {
                    openRouterModel = selected
                    if (aiProvider == TranslationDefaults.PROVIDER_KIE) {
                        openRouterBaseUrl = TranslationDefaults.kieUrl(selected)
                    }
                }
                testResult = null
                showModelDialog = false
            },
            title = stringResource(R.string.ai_model),
            current = if (openRouterModel in modelChoices) openRouterModel else CUSTOM_MODEL_INPUT,
            values = modelChoices + CUSTOM_MODEL_INPUT,
            valueText = { if (it == CUSTOM_MODEL_INPUT) "Custom" else it },
        )
    }

    if (showCustomModelDialog) {
        TextFieldDialog(
            title = { Text(stringResource(R.string.ai_model)) },
            initialTextFieldValue = TextFieldValue(text = openRouterModel),
            onDone = {
                openRouterModel = it.trim()
                if (aiProvider == TranslationDefaults.PROVIDER_KIE) {
                    openRouterBaseUrl = TranslationDefaults.kieUrl(it)
                }
                testResult = null
                showCustomModelDialog = false
            },
            onDismiss = { showCustomModelDialog = false },
        )
    }

    testResult?.let { (ok, message) ->
        AlertDialog(
            onDismissRequest = { testResult = null },
            confirmButton = {
                TextButton(onClick = { testResult = null }) {
                    Text(stringResource(android.R.string.ok))
                }
            },
            title = {
                Text(stringResource(if (ok) R.string.nabeat_own_api_test_ok else R.string.nabeat_own_api_test_failed))
            },
            text = { Text(if (ok) "\"$SAMPLE_LINE\"\n→ $message" else message) },
        )
    }

    val runTest: () -> Unit = {
        if (!isGoogle && currentKey.isBlank()) {
            testResult = false to noKeyText
        } else if (!testing) {
            testing = true
            scope.launch {
                val languageName = LanguageCodeToName[translateLanguage] ?: translateLanguage
                // No Google fallback here: the test must show whether the chosen provider itself works.
                val result = when (active.provider) {
                    TranslationDefaults.PROVIDER_GOOGLE ->
                        GoogleTranslateService.translate(SAMPLE_LINE, translateLanguage)
                    TranslationDefaults.PROVIDER_DEEPL ->
                        DeepLService.translate(
                            text = SAMPLE_LINE,
                            targetLanguage = translateLanguage,
                            apiKey = active.apiKey,
                            maxRetries = 1,
                        )
                    else ->
                        OpenRouterService.translate(
                            text = SAMPLE_LINE,
                            targetLanguage = languageName,
                            apiKey = active.apiKey,
                            baseUrl = active.baseUrl,
                            model = active.model,
                            mode = "Literal",
                            maxRetries = 1,
                        )
                }
                testResult = result.fold(
                    onSuccess = { lines -> true to (lines.firstOrNull { it.isNotBlank() } ?: "—") },
                    onFailure = { error ->
                        // NABEAT 1.4.1: a readable hint first, the provider's raw reason below it.
                        val hint = when ((error as? TranslationApiException)?.kind) {
                            TranslationApiException.Kind.AUTH -> errAuth
                            TranslationApiException.Kind.CREDITS -> errCredits
                            TranslationApiException.Kind.RATE_LIMIT -> errBusy
                            TranslationApiException.Kind.MODEL_NOT_FOUND -> errModel
                            TranslationApiException.Kind.PROVIDER, TranslationApiException.Kind.BAD_REQUEST -> errProvider
                            TranslationApiException.Kind.PARSE -> errParse
                            TranslationApiException.Kind.NETWORK -> errNetwork
                            else -> null
                        }
                        val raw = error.message ?: error.javaClass.simpleName
                        false to (if (hint != null) "$hint\n\n$raw" else raw)
                    },
                )
                testing = false
            }
        }
    }

    Material3SettingsGroup(
        title = stringResource(R.string.nabeat_own_api_title),
        items = buildList {
            add(
                Material3SettingsItem(
                    icon = painterResource(R.drawable.translate),
                    title = { Text(stringResource(R.string.nabeat_own_api_provider)) },
                    description = {
                        Text(
                            if (active.provider == TranslationDefaults.PROVIDER_GOOGLE) {
                                stringResource(R.string.nabeat_translator_active_value, googleName) +
                                    (if (isGoogle) "\n" + stringResource(R.string.nabeat_translator_hint) else "")
                            } else {
                                stringResource(R.string.nabeat_translator_active_value, active.label)
                            },
                        )
                    },
                    onClick = { showProviderDialog = true },
                ),
            )
            if (!isGoogle) {
                add(
                    Material3SettingsItem(
                        icon = painterResource(R.drawable.key),
                        title = { Text(stringResource(R.string.nabeat_own_api_key)) },
                        description = {
                            Text(if (currentKey.isNotBlank()) maskKey(currentKey) else stringResource(R.string.not_set))
                        },
                        onClick = { showKeyDialog = true },
                    ),
                )
                if (shownProvider == PROVIDER_CUSTOM) {
                    add(
                        Material3SettingsItem(
                            icon = painterResource(R.drawable.link),
                            title = { Text(stringResource(R.string.ai_base_url)) },
                            description = { Text(openRouterBaseUrl.ifBlank { stringResource(R.string.not_set) }) },
                            onClick = { showBaseUrlDialog = true },
                        ),
                    )
                }
                if (aiProvider != TranslationDefaults.PROVIDER_DEEPL) {
                    add(
                        Material3SettingsItem(
                            icon = painterResource(R.drawable.discover_tune),
                            title = { Text(stringResource(R.string.ai_model)) },
                            description = {
                                Text(
                                    active.model.ifBlank { openRouterModel }.ifBlank { stringResource(R.string.not_set) },
                                )
                            },
                            onClick = {
                                if (modelChoices.isEmpty()) showCustomModelDialog = true else showModelDialog = true
                            },
                        ),
                    )
                }
            }
            add(
                Material3SettingsItem(
                    icon = painterResource(R.drawable.check),
                    title = {
                        Text(stringResource(if (testing) R.string.nabeat_own_api_testing else R.string.nabeat_own_api_test))
                    },
                    description = { Text(stringResource(R.string.nabeat_own_api_test_desc)) },
                    enabled = !testing,
                    onClick = runTest,
                ),
            )
            add(
                Material3SettingsItem(
                    icon = painterResource(R.drawable.info),
                    title = { Text(stringResource(R.string.nabeat_own_api_help_title)) },
                    description = { Text(stringResource(R.string.nabeat_own_api_help)) },
                    onClick = {
                        val url = if (aiProvider == TranslationDefaults.PROVIDER_KIE) "https://kie.ai" else "https://openrouter.ai/keys"
                        runCatching { uriHandler.openUri(url) }
                    },
                ),
            )
        },
    )
}
