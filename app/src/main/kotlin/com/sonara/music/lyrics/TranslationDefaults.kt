/**
 * NABEAT (C) 2026 — Licensed under GPL-3.0
 *
 * Single source of truth for lyrics-translation defaults, so every screen
 * (lyrics view, lyrics menu, settings) agrees on the provider and language.
 */

package com.sonara.music.lyrics

import java.util.Locale

object TranslationDefaults {
    /** Keyless provider backed by [com.sonara.music.api.GoogleTranslateService]. */
    const val PROVIDER_GOOGLE = "Google"

    /** Default provider: works out of the box, no API key. */
    const val DEFAULT_PROVIDER = PROVIDER_GOOGLE

    /** Providers that can translate without any API key. */
    fun isKeyless(provider: String): Boolean = provider == PROVIDER_GOOGLE

    // ---------------------------------------------------------------------------------------
    // NABEAT 1.2.0: AI-first lyrics translation.
    // ---------------------------------------------------------------------------------------

    const val PROVIDER_OPENROUTER = "OpenRouter"
    const val PROVIDER_KIE = "KIE.ai"
    const val PROVIDER_DEEPL = "DeepL"

    const val OPENROUTER_URL = "https://openrouter.ai/api/v1/chat/completions"

    /**
     * Free OpenRouter instruct model used when the user has a key but never picked a model.
     * Checked against https://openrouter.ai/api/v1/models on 2026-12-12 (":free" suffix).
     * NABEAT 1.4.1: Meta Muse Ember (two upstream providers, accepts a system prompt, strong
     * multilingual) replaces Gemma, whose Google AI Studio endpoint rejected our request.
     * The user's own model choice in AI settings always wins.
     */
    const val OPENROUTER_FREE_MODEL = "meta/muse-ember-1.1:free"

    /**
     * Free presets shown in the model picker; also the auto-retry order in OpenRouterService.
     * NABEAT 1.4.2: Nemotron comes before the Gemmas — Gemma's Google AI Studio endpoint was the
     * one that errored on Kyra's phone, so it should not be the only fallback when Ember ends.
     * All four were still listed as free on openrouter.ai/api/v1/models on 2026-12-14.
     */
    val OPENROUTER_FREE_MODELS = listOf(
        OPENROUTER_FREE_MODEL,
        "nvidia/nemotron-3-ultra-550b-a55b:free",
        "google/gemma-4-31b-it:free",
        "google/gemma-4-26b-a4b-it:free",
    )

    /** KIE.ai routes the model by URL path; the "model" field in the body is ignored. */
    const val KIE_DEFAULT_MODEL = "gemini-4-hydrogen-openai"
    val KIE_MODELS = listOf(KIE_DEFAULT_MODEL, "gemini-3.1-pro", "gpt-5-2")

    /** https://api.kie.ai/{model}/v1/chat/completions (OpenAI-compatible, Bearer auth). */
    fun kieUrl(model: String): String {
        val id = model.trim().trim('/').ifBlank { KIE_DEFAULT_MODEL }
        return "https://api.kie.ai/$id/v1/chat/completions"
    }

    fun isKieUrl(url: String): Boolean = url.contains("api.kie.ai")

    /** True when [model] looks like a KIE path id (no "vendor/" prefix). */
    private fun isKieModelId(model: String): Boolean =
        model.isNotBlank() && !model.contains('/') && !model.contains(' ')

    /** The translator that will actually run, after applying NABEAT's AI-first rules. */
    data class Resolved(
        val provider: String,
        val apiKey: String,
        val baseUrl: String,
        val model: String,
    ) {
        val isAi: Boolean get() = provider != PROVIDER_GOOGLE && provider != PROVIDER_DEEPL
        val label: String get() = if (isAi && model.isNotBlank()) "$provider · $model" else provider
    }

    /**
     * Picks the translator (Kyra's rule, 2026-12-12): Google gtx is the default for everyone.
     * Only when the user picked another provider AND saved its key does AI (or DeepL) run;
     * the caller falls back to Google silently if that request fails.
     * KIE.ai has its own key slot so an OpenRouter key and a KIE.ai key can both be kept.
     */
    fun resolve(
        provider: String,
        apiKey: String,
        baseUrl: String,
        model: String,
        deeplApiKey: String,
        kieApiKey: String,
    ): Resolved {
        val key = apiKey.trim()
        val kieKey = kieApiKey.trim()
        when (provider) {
            PROVIDER_GOOGLE -> Unit
            PROVIDER_KIE -> if (kieKey.isNotBlank()) {
                val kieModel = if (isKieModelId(model)) model.trim() else KIE_DEFAULT_MODEL
                return Resolved(PROVIDER_KIE, kieKey, kieUrl(kieModel), kieModel)
            }
            PROVIDER_DEEPL -> if (deeplApiKey.isNotBlank()) {
                return Resolved(PROVIDER_DEEPL, deeplApiKey.trim(), "", "")
            }
            else -> if (key.isNotBlank()) {
                val url = when {
                    provider == PROVIDER_OPENROUTER -> baseUrl.takeIf { it.contains("openrouter.ai") } ?: OPENROUTER_URL
                    else -> baseUrl
                }
                if (url.isNotBlank()) {
                    val m = if (provider == PROVIDER_OPENROUTER && (model.isBlank() || !model.contains('/'))) OPENROUTER_FREE_MODEL else model
                    return Resolved(provider, key, url, m)
                }
            }
        }
        return Resolved(PROVIDER_GOOGLE, "", "", "")
    }

    /**
     * Device language as a modern ISO code ("id" for Indonesian, never the legacy "in").
     * Chinese keeps its script/region ("zh-TW"/"zh-CN") because translations differ.
     */
    fun deviceLanguage(): String {
        val tag = Locale.getDefault().toLanguageTag() // e.g. "id-ID", "en-US", "zh-Hant-TW"
        val lang = tag.substringBefore('-').lowercase()
        return when {
            lang.isBlank() || lang == "und" -> "en"
            lang == "in" -> "id"
            lang == "zh" && (tag.contains("Hant") || tag.endsWith("-TW") || tag.endsWith("-HK")) -> "zh-TW"
            lang == "zh" -> "zh-CN"
            else -> lang
        }
    }
}
