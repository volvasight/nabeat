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
