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
            val url = baseUrl.ifBlank { OpenRouterDefaultBaseUrl }

            // NABEAT 1.4.2: free OpenRouter models fail often ("Provider returned error", 429),
            // and a free route can end altogether (Ember's free period). Try the chosen model,
            // then every other free preset in order, before the caller falls back to Google.
            val models = translationModelChain(url, model)
            var lastError: Throwable = Exception("Max retries exceeded")
            for (candidate in models) {
                // First the normal request; if the provider rejects it (400/422/provider error), retry
                // once in compatibility mode: system prompt merged into the user turn, no extra params.
                var compat = false
                var attempt = 0
                val attempts = maxRetries.coerceAtLeast(1) + 1
                while (attempt < attempts) {
                    attempt++
                    val outcome =
                        try {
                            requestOnce(text, targetLanguage, apiKey, url, candidate, mode, customSystemPrompt, compat)
                        } catch (cancelled: CancellationException) {
                            throw cancelled
                        } catch (error: Exception) {
                            Result.failure(TranslationApiException(TranslationApiException.Kind.NETWORK, error.message.orEmpty(), candidate))
                        }
                    if (outcome.isSuccess) return@withContext outcome
                    val error = outcome.exceptionOrNull() ?: Exception("Translation failed")
                    lastError = error
                    val kind = (error as? TranslationApiException)?.kind
                    when (kind) {
                        // The key or the balance is wrong: another model or retry will not help.
                        TranslationApiException.Kind.AUTH, TranslationApiException.Kind.CREDITS ->
                            return@withContext Result.failure(error)
                        TranslationApiException.Kind.PROVIDER, TranslationApiException.Kind.BAD_REQUEST, TranslationApiException.Kind.PARSE ->
                            if (!compat) compat = true else break
                        TranslationApiException.Kind.RATE_LIMIT, TranslationApiException.Kind.MODEL_NOT_FOUND -> break
                        else -> if (attempt < attempts) delay(800L * attempt)
                    }
                }
            }
            Result.failure(lastError)
        }

    private fun requestOnce(
        text: String,
        targetLanguage: String,
        apiKey: String,
        url: String,
        model: String,
        mode: String,
        customSystemPrompt: String,
        compat: Boolean,
    ): Result<List<String>> {
        val body =
            buildTranslationRequest(
                text = text,
                targetLanguage = targetLanguage,
                model = model,
                mode = mode,
                customSystemPrompt = customSystemPrompt,
                baseUrl = url,
                compat = compat,
            )
        val request =
            Request
                .Builder()
                .url(url)
                .apply {
                    if (apiKey.isNotBlank()) addHeader("Authorization", "Bearer ${apiKey.trim()}")
                }.addHeader("Content-Type", "application/json")
                .apply {
                    // OpenRouter attribution headers only; KIE.ai and others get a plain request.
                    if (url.contains("openrouter.ai")) {
                        addHeader("HTTP-Referer", "https://github.com/volvasight/nabeat")
                        addHeader("X-Title", "NABEAT")
                    }
                }
                .post(body.toString().toRequestBody(jsonMediaType))
                .build()

        client.newCall(request).execute().use { response ->
            val responseBody = response.body.string()
            // OpenRouter can also answer 200 with an {"error": …} body when the upstream provider fails.
            val bodyError = if (response.isSuccessful) embeddedError(responseBody) else null
            if (!response.isSuccessful || bodyError != null) {
                return Result.failure(classifyApiError(responseBody, response.code, response.message, model))
            }
            val content = extractMessageContent(responseBody)
            // KIE.ai style gateways answer HTTP 200 with {"code": 401, "msg": "..."} on errors.
            kieStyleError(responseBody)?.let { (kieCode, kieMsg) ->
                if (content.isBlank()) {
                    return Result.failure(classifyApiError("""{"error":{"message":${kotlinx.serialization.json.JsonPrimitive(kieMsg)}}}""", kieCode, kieMsg, model))
                }
            }
            if (content.isBlank()) {
                return Result.failure(TranslationApiException(TranslationApiException.Kind.PARSE, "empty reply", model))
            }
            return parseTranslationContent(content, text.lines().size).recoverCatching { error ->
                throw TranslationApiException(TranslationApiException.Kind.PARSE, error.message.orEmpty(), model)
            }
        }
    }
}

/** Free OpenRouter presets tried in order when a free model fails (checked 2026-12-12). */
internal val OpenRouterFreeFallbackModels: List<String>
    get() = com.sonara.music.lyrics.TranslationDefaults.OPENROUTER_FREE_MODELS

/** The chosen model plus, for free OpenRouter models only, every other free preset in order. */
internal fun translationModelChain(url: String, model: String): List<String> {
    if (!url.contains("openrouter.ai") || !model.endsWith(":free")) return listOf(model)
    return (listOf(model) + OpenRouterFreeFallbackModels.filter { it != model }).distinct()
}

/** Readable translation error; [kind] lets the UI show a translated hint. */
class TranslationApiException(
    val kind: Kind,
    val detail: String,
    val model: String = "",
    val provider: String = "",
) : Exception(buildString {
    append(
        when (kind) {
            Kind.AUTH -> "API key rejected"
            Kind.CREDITS -> "No credits left on this account"
            Kind.RATE_LIMIT -> "Model is busy or rate-limited"
            Kind.MODEL_NOT_FOUND -> "Model not available"
            Kind.PROVIDER -> "The model provider returned an error"
            Kind.BAD_REQUEST -> "Request rejected"
            Kind.PARSE -> "Could not read the model reply"
            Kind.NETWORK -> "Network error"
            Kind.OTHER -> "Translation failed"
        },
    )
    if (model.isNotBlank()) append(" ($model)")
    if (detail.isNotBlank()) append(": ").append(detail.take(240))
}) {
    enum class Kind { AUTH, CREDITS, RATE_LIMIT, MODEL_NOT_FOUND, PROVIDER, BAD_REQUEST, PARSE, NETWORK, OTHER }
}

private fun extractMessageContent(responseBody: String?): String =
    runCatching {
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
    }.getOrNull().orEmpty()

private fun kieStyleError(body: String?): Pair<Int, String>? =
    runCatching {
        val obj = translationJson.parseToJsonElement(body.orEmpty()).jsonObject
        if (obj.containsKey("choices")) return@runCatching null
        val code = obj["code"]?.jsonPrimitive?.contentOrNull?.toIntOrNull() ?: return@runCatching null
        if (code == 200 || code == 0) return@runCatching null
        code to (obj["msg"] ?: obj["message"])?.jsonPrimitive?.contentOrNull.orEmpty()
    }.getOrNull()

private fun embeddedError(body: String?): JsonObject? =
    runCatching { translationJson.parseToJsonElement(body.orEmpty()).jsonObject["error"] as? JsonObject }.getOrNull()

/**
 * Turns an OpenRouter / OpenAI-style error body into a [TranslationApiException].
 * OpenRouter's generic "Provider returned error" hides the real reason in error.metadata.raw.
 */
internal fun classifyApiError(
    body: String?,
    code: Int,
    message: String,
    model: String = "",
): TranslationApiException {
    val error = embeddedError(body)
    val errorCode = runCatching { error?.get("code")?.jsonPrimitive?.contentOrNull?.toIntOrNull() }.getOrNull()
    val effective = if (code in 200..299) errorCode ?: 502 else code
    val metadata = error?.get("metadata") as? JsonObject
    val provider = runCatching { metadata?.get("provider_name")?.jsonPrimitive?.contentOrNull }.getOrNull().orEmpty()
    val raw = runCatching {
        val r = metadata?.get("raw") ?: return@runCatching null
        val rawText = (r as? kotlinx.serialization.json.JsonPrimitive)?.contentOrNull ?: r.toString()
        // raw is often the upstream JSON; pull its message out when possible.
        runCatching {
            val inner = translationJson.parseToJsonElement(rawText)
            val innerErr = (inner as? JsonObject)?.get("error")
            ((innerErr as? JsonObject)?.get("message") ?: (innerErr as? kotlinx.serialization.json.JsonPrimitive))
                ?.jsonPrimitive?.contentOrNull
        }.getOrNull() ?: rawText
    }.getOrNull()
    val baseMessage = apiErrorMessage(body, effective, message)
    val detail = listOfNotNull(
        provider.takeIf(String::isNotBlank),
        raw?.takeIf(String::isNotBlank) ?: baseMessage,
    ).joinToString(": ")
    val lower = (baseMessage + " " + raw.orEmpty()).lowercase()
    val kind = when {
        effective == 401 || effective == 403 && !lower.contains("rate") -> TranslationApiException.Kind.AUTH
        effective == 402 || lower.contains("insufficient credits") || lower.contains("insufficient balance") -> TranslationApiException.Kind.CREDITS
        effective == 429 || lower.contains("rate limit") || lower.contains("rate-limit") || lower.contains("quota") -> TranslationApiException.Kind.RATE_LIMIT
        effective == 404 || lower.contains("no endpoints found") || lower.contains("not a valid model") -> TranslationApiException.Kind.MODEL_NOT_FOUND
        lower.contains("provider returned error") || effective == 502 || effective == 503 -> TranslationApiException.Kind.PROVIDER
        effective == 400 || effective == 422 -> TranslationApiException.Kind.BAD_REQUEST
        effective >= 500 -> TranslationApiException.Kind.PROVIDER
        else -> TranslationApiException.Kind.OTHER
    }
    return TranslationApiException(kind, detail, model, provider)
}

internal fun buildTranslationRequest(
    text: String,
    targetLanguage: String,
    model: String,
    mode: String,
    customSystemPrompt: String,
    baseUrl: String = OpenRouterDefaultBaseUrl,
    stream: Boolean = false,
    compat: Boolean = false,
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

    // NABEAT 1.4.1: Gemma on Google AI Studio rejects the system role ("Developer instruction is
    // not enabled"), which OpenRouter reports only as "Provider returned error". Merge the
    // instructions into the user turn for Gemma and for the compatibility retry.
    val mergeSystem = compat || model.contains("gemma", ignoreCase = true)
    val isKie = baseUrl.contains("api.kie.ai")
    val isOpenRouter = baseUrl.contains("openrouter.ai")
    val isOpenAi = baseUrl.contains("api.openai.com")
    return buildJsonObject {
        put(
            "messages",
            buildJsonArray {
                if (mergeSystem) {
                    add(
                        buildJsonObject {
                            put("role", "user")
                            put("content", systemPrompt + "\n\n" + userPrompt)
                        },
                    )
                } else {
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
                }
            },
        )
        if (model.isNotBlank()) put("model", model)
        // KIE.ai (https://api.kie.ai/{model}/v1/chat/completions) routes by URL and may front GPT-5 or
        // Gemini, so send a plain OpenAI chat-completions body: no sampling caps, no response_format.
        // OpenAI's GPT-5 models reject max_tokens and non-default temperatures, and reasoning tokens
        // count against any output cap, so let them use their defaults.
        if (!compat && !isOpenAi && !isKie) {
            put("temperature", 0.5)
            put("max_tokens", maxOf(1024, lineCount * 160))
        }
        // Strict json_schema is only sent to direct providers. Through OpenRouter, free upstreams
        // (Google AI Studio etc.) reject parts of the schema (additionalProperties/strict) with a bare
        // "Provider returned error"; the prompt asks for JSON and parseTranslationContent is lenient.
        if (!compat && !isKie && !isOpenRouter) put(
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
