/*
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.sonara.music.api

import com.sonara.music.constants.OpenRouterDefaultBaseUrl
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.add
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import com.sonara.music.utils.SharedHttpPool
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.concurrent.TimeUnit

private val translationJson = Json { ignoreUnknownKeys = true }

object OpenRouterService {
    private val client =
        SharedHttpPool
            .newClientBuilder()
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(90, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .build()
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    suspend fun translate(
        text: String,
        targetLanguage: String,
        apiKey: String,
        baseUrl: String,
        model: String,
        mode: String,
        maxRetries: Int = 3,
        customSystemPrompt: String = "",
    ): Result<List<String>> =
        withContext(Dispatchers.IO) {
            if (text.isBlank()) return@withContext Result.failure(Exception("Input text is empty"))

            repeat(maxRetries) { attempt ->
                try {
                    val body =
                        buildTranslationRequest(
                            text = text,
                            targetLanguage = targetLanguage,
                            model = model,
                            mode = mode,
                            customSystemPrompt = customSystemPrompt,
                            baseUrl = baseUrl.ifBlank { OpenRouterDefaultBaseUrl },
                        )
                    val request =
                        Request
                            .Builder()
                            .url(baseUrl.ifBlank { OpenRouterDefaultBaseUrl })
                            .apply {
                                if (apiKey.isNotBlank()) addHeader("Authorization", "Bearer ${apiKey.trim()}")
                            }.addHeader("Content-Type", "application/json")
                            .apply {
                                // OpenRouter attribution headers only; KIE.ai and others get a plain request.
                                if (baseUrl.ifBlank { OpenRouterDefaultBaseUrl }.contains("openrouter.ai")) {
                                    addHeader("HTTP-Referer", "https://github.com/volvasight/nabeat")
                                    addHeader("X-Title", "NABEAT")
                                }
                            }
                            .post(body.toString().toRequestBody(jsonMediaType))
                            .build()

                    client.newCall(request).execute().use { response ->
                        val responseBody = response.body.string()
                        if (!response.isSuccessful) {
                            val error = apiErrorMessage(responseBody, response.code, response.message)
                            if (response.code >= 500) throw Exception(error)
                            return@withContext Result.failure(Exception("Translation failed: $error"))
                        }

                        val content =
                            translationJson
                                .parseToJsonElement(responseBody.orEmpty())
                                .jsonObject["choices"]
                                ?.jsonArray
                                ?.getOrNull(0)
                                ?.jsonObject
                                ?.get("message")
                                ?.jsonObject
                                ?.get("content")
                                ?.jsonPrimitive
                                ?.contentOrNull
                                .orEmpty()
                        return@withContext parseTranslationContent(content, text.lines().size)
                    }
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (error: Exception) {
                    if (attempt == maxRetries - 1) return@withContext Result.failure(error)
                    delay(1000L * (attempt + 1))
                }
            }

            Result.failure(Exception("Max retries exceeded"))
        }
}

internal fun buildTranslationRequest(
    text: String,
    targetLanguage: String,
    model: String,
    mode: String,
    customSystemPrompt: String,
    baseUrl: String = OpenRouterDefaultBaseUrl,
    stream: Boolean = false,
): JsonObject {
    val lineCount = text.lines().size
    val systemPrompt =
        customSystemPrompt.takeIf(String::isNotBlank)?.replace("{lineCount}", lineCount.toString())
            ?: """You translate song lyrics so they read like lyrics written by a native speaker, not like a dictionary.
Your output must ALWAYS be a valid JSON object of the form {"lines": ["line1", "line2", "line3"]}.

CRITICAL RULES:
1. Output ONLY the JSON object, NO explanations, NO notes, NO questions
2. Each input line maps to exactly one entry in the "lines" array, in the same order
3. The "lines" array must contain EXACTLY $lineCount items
4. Never merge or split lines; if a line is a fragment, translate it as a fragment
5. If uncertain, give your best natural guess but keep the line count"""
    val userPrompt =
        when (mode) {
            "Romanized" -> {
                """Romanize/transliterate the following $lineCount lines into simple Latin script using ONLY basic English letters (a-z, A-Z).

CRITICAL REQUIREMENTS:
- Use ONLY simple ASCII characters (a-z, A-Z, 0-9, basic punctuation)
- NO special characters like ā, ī, ū, ñ, ç, etc.
- NO diacritics or accent marks
- If text is already in Latin script, return it UNCHANGED
- For non-Latin scripts (Hindi, Chinese, Japanese, Korean, Cyrillic, etc.), provide simple romanization
- DO NOT translate meaning, only convert script to simple English letters
- Keep all punctuation and formatting
- Preserve line-by-line structure exactly

Examples of correct simple romanization:
- Sanskrit/Hindi "आ" → "aa" (not "ā")
- Japanese "東京" → "toukyou" or "tokyo" (not "tōkyō")
- Korean "서울" → "seoul" (not "sŏul")

Input ($lineCount lines):
$text

Output MUST be a JSON object {"lines": [...]} with EXACTLY $lineCount strings using ONLY simple ASCII characters."""
            }

            "Transcribed" -> {
                """Transcribe/transliterate the following $lineCount lines phonetically into $targetLanguage script.

CRITICAL REQUIREMENTS:
- Convert the SOUND/PRONUNCIATION of the original text into $targetLanguage script
- DO NOT translate the meaning - only represent how the original words SOUND
- Use the native script of $targetLanguage (e.g., Devanagari for Hindi, Hangul for Korean, etc.)
- Preserve the original pronunciation as closely as possible in the target script
- Keep punctuation and formatting
- Preserve line-by-line structure exactly
- If text is already in $targetLanguage script, return it UNCHANGED

Examples:
- Japanese "こんにちは" to Hindi → "कोन्निचिवा" (phonetic, not translation)
- English "Hello" to Hindi → "हेलो" (phonetic)
- Korean "안녕하세요" to Hindi → "अन्न्योंग हासेयो" (phonetic)

Input ($lineCount lines):
$text

Output MUST be a JSON object {"lines": [...]} with EXACTLY $lineCount strings in $targetLanguage script."""
            }

            else -> {
                val indonesianStyle =
                    if (targetLanguage.equals("Indonesian", ignoreCase = true) || targetLanguage.equals("id", ignoreCase = true)) {
                        """
- Use casual, everyday Indonesian like a local songwriter: "aku"/"kau" (or "kamu"), never "saya"/"Anda"
- Prefer natural spoken forms ("nggak", "udah", "aja", "banget") when they fit the mood, but keep it tasteful
- Examples of the expected feel: "So come rain on my parade" -> "Jadi hancurkan saja hariku"; "I guess we were doomed from the start" -> "Kurasa kita sudah ditakdirkan hancur sejak awal"
"""
                    } else {
                        ""
                    }
                """Translate these song lyrics ($lineCount lines) into $targetLanguage. Read ALL lines first so you understand the story, then translate each line.

STYLE:
- Natural, emotional and singable, the way a native speaker would actually write the lyric
- Translate idioms and slang by their MEANING, never word-for-word ("rain on my parade" = ruin my day, "out of my mind" = crazy)
- Keep the tone (sad, angry, playful, romantic) and keep pronouns consistent across the song
- Short lines stay short; repeated lines (chorus) get the same translation every time
- Keep names, brand names and pure vocal sounds ("oh", "yeah", "la la") as they are$indonesianStyle
Input ($lineCount lines):
$text

Output MUST be a JSON object {"lines": [...]} with EXACTLY $lineCount strings, one per input line, nothing else."""
            }
        }

    return buildJsonObject {
        put(
            "messages",
            buildJsonArray {
                add(
                    buildJsonObject {
                        put("role", "system")
                        put("content", systemPrompt)
                    },
                )
                add(
                    buildJsonObject {
                        put("role", "user")
                        put("content", userPrompt)
                    },
                )
            },
        )
        if (model.isNotBlank()) put("model", model)
        // KIE.ai (https://api.kie.ai/{model}/v1/chat/completions) routes by URL and may front GPT-5 or
        // Gemini, so send a plain OpenAI chat-completions body: no sampling caps, no response_format.
        val isKie = baseUrl.contains("api.kie.ai")
        // OpenAI's GPT-5 models reject max_tokens and non-default temperatures, and reasoning tokens
        // count against any output cap, so let them use their defaults.
        if (!baseUrl.contains("api.openai.com") && !isKie) {
            put("temperature", 0.5)
            put("max_tokens", lineCount * 120)
        }
        if (!isKie) put(
            "response_format",
            buildJsonObject {
                put("type", "json_schema")
                put(
                    "json_schema",
                    buildJsonObject {
                        put("name", "translated_lyrics")
                        put("strict", true)
                        put(
                            "schema",
                            buildJsonObject {
                                put("type", "object")
                                put(
                                    "properties",
                                    buildJsonObject {
                                        put(
                                            "lines",
                                            buildJsonObject {
                                                put("type", "array")
                                                put(
                                                    "description",
                                                    "Translated lines, one per input line, empty lines preserved as empty strings",
                                                )
                                                put(
                                                    "items",
                                                    buildJsonObject {
                                                        put("type", "string")
                                                    },
                                                )
                                            },
                                        )
                                    },
                                )
                                put(
                                    "required",
                                    buildJsonArray {
                                        add("lines")
                                    },
                                )
                                put("additionalProperties", false)
                            },
                        )
                    },
                )
            },
        )
        // NABEAT 1.2.0: no OpenRouter "require_parameters": free models (e.g. Gemma) lack strict
        // structured outputs and would be filtered out; parseTranslationContent is lenient instead.
        put("stream", stream)
    }
}

internal fun parseTranslationContent(
    content: String,
    expectedLineCount: Int,
): Result<List<String>> =
    runCatching {
        val cleaned = content.replace("```json", "").replace("```", "").trim()
        val bracketed =
            cleaned
                .substringAfter('[', "")
                .substringBeforeLast(']', "")
                .takeIf(String::isNotEmpty)
                ?.let { "[$it]" }
        val translatedLines =
            sequenceOf(content.trim(), cleaned, bracketed)
                .filterNotNull()
                .mapNotNull { candidate ->
                    runCatching { extractLines(translationJson.parseToJsonElement(candidate)) }.getOrNull()
                }.firstOrNull()
                ?: cleaned
                    .lines()
                    .filter(String::isNotBlank)
                    .map { it.trim().removeSurrounding("\"").removeSurrounding("'") }
                    .takeIf(List<String>::isNotEmpty)
                ?: error("Failed to parse translation")

        translatedLines.take(expectedLineCount) + List((expectedLineCount - translatedLines.size).coerceAtLeast(0)) { "" }
    }

private fun extractLines(element: JsonElement): List<String>? =
    when (element) {
        // structured-output schema shape
        is JsonObject -> (element["lines"] as? JsonArray)?.map { it.jsonPrimitive.content }
        // legacy lenient path: bare arrays from models/providers that ignore the schema
        is JsonArray -> element.map { it.jsonPrimitive.content }
        else -> null
    }

internal fun apiErrorMessage(
    body: String?,
    code: Int,
    message: String,
): String =
    runCatching {
        translationJson
            .parseToJsonElement(body.orEmpty())
            .jsonObject["error"]
            ?.jsonObject
            ?.get("message")
            ?.jsonPrimitive
            ?.contentOrNull
    }.getOrNull()
        .takeUnless { it.isNullOrBlank() }
        ?: "HTTP $code: $message"
