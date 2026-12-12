/**
 * NABEAT — keyless lyrics translation.
 *
 * Adapted from Metrolist's LyricsTranslationClient
 * (https://github.com/MetrolistGroup/Metrolist, shared/.../api/lyrics/LyricsTranslationClient.kt),
 * Copyright (C) Metrolist contributors, licensed under GPL-3.0.
 * Rewritten for OkHttp + org.json in NABEAT. Licensed under GPL-3.0.
 *
 * Uses the public Google Translate web endpoint ("client=gtx"), which needs no API key.
 * It is unofficial: it may be rate-limited or change without notice, so callers must
 * treat failures as non-fatal (lyrics simply show without a translation).
 */

package com.sonara.music.api

import com.sonara.music.utils.SharedHttpPool
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.FormBody
import okhttp3.Request
import org.json.JSONArray
import java.util.concurrent.TimeUnit

object GoogleTranslateService {
    private const val ENDPOINT = "https://translate.googleapis.com/translate_a/single"
    // NABEAT 1.2.0: big enough for a whole song in one request (gtx accepts ~5000 chars via POST),
    // so Google sees the surrounding lines instead of translating each line in isolation.
    private const val MAX_BATCH_CHARS = 4500
    private const val MARKER_PREFIX = "__NABEAT_LINE_"
    private const val MARKER_SUFFIX = "__"

    private val client = SharedHttpPool.newClientBuilder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(20, TimeUnit.SECONDS)
        .build()

    /**
     * Translates [text] line by line into [targetLanguage] (ISO code such as "id", "en", "zh-TW").
     * Returns exactly one translated string per input line (blank input lines stay blank).
     */
    suspend fun translate(
        text: String,
        targetLanguage: String,
    ): Result<List<String>> = withContext(Dispatchers.IO) {
        runCatching {
            require(text.isNotBlank()) { "Input text is empty" }
            val lines = text.lines()
            val target = normalizeTarget(targetLanguage)
            val output = MutableList(lines.size) { "" }

            // Group non-blank lines into batches of at most MAX_BATCH_CHARS characters.
            val batch = mutableListOf<Int>()
            var batchChars = 0
            fun flush() {
                if (batch.isEmpty()) return
                val translated = translateBatch(batch.map { lines[it] }, target)
                batch.forEachIndexed { i, lineIndex -> output[lineIndex] = translated[i] }
                batch.clear()
                batchChars = 0
            }
            lines.forEachIndexed { index, line ->
                if (line.isBlank()) return@forEachIndexed
                if (batchChars + line.length > MAX_BATCH_CHARS) flush()
                batch += index
                batchChars += line.length + 1
            }
            flush()
            output
        }
    }

    /** Google expects "id" (not the legacy Java "in"), and region only for Chinese/Portuguese. */
    private fun normalizeTarget(code: String): String {
        val lower = code.trim().replace('_', '-').lowercase()
        return when {
            lower.isBlank() -> "en"
            lower == "in" || lower.startsWith("in-") -> "id"
            lower == "iw" || lower.startsWith("iw-") -> "he"
            lower == "zh-tw" || lower == "zh-hant" || lower == "zh-hk" -> "zh-TW"
            lower.startsWith("zh") -> "zh-CN"
            lower == "pt-pt" -> "pt-PT"
            else -> lower.substringBefore('-')
        }
    }

    private fun translateBatch(batch: List<String>, target: String): List<String> {
        if (batch.size == 1) return listOf(requestTranslation(batch[0], target).trim())
        // 1) Whole block with plain newlines: best context, and gtx keeps one output line per input line.
        val plain = requestTranslation(batch.joinToString("\n"), target).trimEnd('\n')
        val plainLines = plain.split("\n")
        if (plainLines.size == batch.size) return plainLines.map { it.trim() }
        // 2) Line markers, 3) one request per line.
        val joined = batch.mapIndexed { i, line -> "$MARKER_PREFIX$i$MARKER_SUFFIX\n$line" }
            .joinToString("\n")
        val translated = runCatching { requestTranslation(joined, target) }.getOrNull()
        return translated?.let { splitByMarkers(it, batch.size) }
            ?: batch.map { requestTranslation(it, target).trim() } // fallback: one request per line
    }

    private fun splitByMarkers(translated: String, expected: Int): List<String>? {
        val regex = Regex("_{1,2}\\s*NABEAT_LINE_\\s*(\\d+)\\s*_{1,2}", RegexOption.IGNORE_CASE)
        val matches = regex.findAll(translated).toList()
        if (matches.size != expected) return null
        val result = MutableList(expected) { "" }
        matches.forEachIndexed { i, match ->
            val idx = match.groupValues[1].toIntOrNull() ?: return null
            if (idx !in 0 until expected) return null
            val start = match.range.last + 1
            val end = if (i + 1 < matches.size) matches[i + 1].range.first else translated.length
            result[idx] = translated.substring(start, end).trim()
        }
        return result
    }

    private fun requestTranslation(text: String, target: String): String {
        val body = FormBody.Builder()
            .add("client", "gtx")
            .add("sl", "auto")
            .add("tl", target)
            .add("dt", "t")
            .add("q", text)
            .build()
        val request = Request.Builder()
            .url(ENDPOINT)
            .post(body)
            .header("User-Agent", "Mozilla/5.0 (Linux; Android 14) NABEAT")
            .build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IllegalStateException("Translate HTTP ${response.code}")
            }
            val raw = response.body?.string().orEmpty()
            val root = JSONArray(raw)
            val segments = root.optJSONArray(0) ?: return ""
            val sb = StringBuilder()
            for (i in 0 until segments.length()) {
                val seg = segments.optJSONArray(i) ?: continue
                if (!seg.isNull(0)) sb.append(seg.optString(0))
            }
            return sb.toString()
        }
    }
}
