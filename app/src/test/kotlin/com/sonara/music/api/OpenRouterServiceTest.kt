package com.sonara.music.api

import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class OpenRouterServiceTest {
    @Test
    fun `translation parsing handles fenced and short responses`() {
        assertEquals(
            listOf("uno", ""),
            parseTranslationContent("```json\n[\"uno\"]\n```", 2).getOrThrow(),
        )
    }

    @Test
    fun `translation parsing handles the structured output object shape`() {
        assertEquals(
            listOf("uno", "dos"),
            parseTranslationContent("""{"lines": ["uno", "dos"]}""", 2).getOrThrow(),
        )
    }

    @Test
    fun `request uses structured outputs with a lines schema without strict parameter routing`() {
        val request =
            buildTranslationRequest(
                text = "one\ntwo",
                targetLanguage = "Spanish",
                model = "model",
                mode = "Translated",
                customSystemPrompt = "",
                baseUrl = "https://api.inceptionlabs.ai/v1/chat/completions",
            )

        val responseFormat = request.getValue("response_format").jsonObject
        assertEquals("json_schema", responseFormat.getValue("type").jsonPrimitive.content)
        val schema = responseFormat.getValue("json_schema").jsonObject.getValue("schema").jsonObject
        assertEquals("object", schema.getValue("type").jsonPrimitive.content)
        val lines = schema.getValue("properties").jsonObject.getValue("lines").jsonObject
        assertEquals("array", lines.getValue("type").jsonPrimitive.content)
        assertEquals("string", lines.getValue("items").jsonObject.getValue("type").jsonPrimitive.content)
        // NABEAT 1.2.0: no require_parameters, so free OpenRouter models stay routable.
        assertTrue("provider" !in request)
        assertTrue(!request.getValue("stream").jsonPrimitive.boolean)
    }

    @Test
    fun `kie requests are plain openai chat completions`() {
        val request =
            buildTranslationRequest(
                text = "one",
                targetLanguage = "Indonesian",
                model = "gemini-4-hydrogen-openai",
                mode = "Translated",
                customSystemPrompt = "",
                baseUrl = "https://api.kie.ai/gemini-4-hydrogen-openai/v1/chat/completions",
            )

        assertTrue("response_format" !in request)
        assertTrue("max_tokens" !in request)
        assertTrue("temperature" !in request)
        assertTrue("provider" !in request)
        assertTrue(!request.getValue("stream").jsonPrimitive.boolean)
    }

    @Test
    fun `openrouter-only provider routing is omitted for direct providers`() {
        val request =
            buildTranslationRequest(
                text = "one",
                targetLanguage = "Spanish",
                model = "mercury-2",
                mode = "Translated",
                customSystemPrompt = "",
                baseUrl = "https://api.inceptionlabs.ai/v1/chat/completions",
            )

        assertTrue("provider" !in request)
        assertTrue(request.containsKey("response_format"))
    }

    @Test
    fun `openai requests omit parameters gpt-5 models reject`() {
        val request =
            buildTranslationRequest(
                text = "one",
                targetLanguage = "Spanish",
                model = "gpt-5.6-luna",
                mode = "Translated",
                customSystemPrompt = "",
                baseUrl = "https://api.openai.com/v1/chat/completions",
            )

        assertTrue("max_tokens" !in request)
        assertTrue("temperature" !in request)
    }

    @Test
    fun `streaming romanization uses the romanization prompt`() {
        val request =
            buildTranslationRequest(
                text = "東京",
                targetLanguage = "English",
                model = "model",
                mode = "Romanized",
                customSystemPrompt = "",
                stream = true,
            )

        assertTrue(request.getValue("stream").jsonPrimitive.boolean)
        assertTrue(
            request
                .getValue("messages")
                .jsonArray[1]
                .jsonObject
                .getValue("content")
                .jsonPrimitive
                .content
                .startsWith("Romanize"),
        )
    }

    @Test
    fun `openrouter requests skip the strict schema that free upstreams reject`() {
        val request =
            buildTranslationRequest(
                text = "one",
                targetLanguage = "Indonesian",
                model = "meta/muse-ember-1.1:free",
                mode = "Translated",
                customSystemPrompt = "",
            )
        assertTrue("response_format" !in request)
        assertEquals(2, request.getValue("messages").jsonArray.size)
        assertEquals("system", request.getValue("messages").jsonArray[0].jsonObject.getValue("role").jsonPrimitive.content)
    }

    @Test
    fun `gemma gets the instructions merged into a single user turn`() {
        val request =
            buildTranslationRequest(
                text = "one",
                targetLanguage = "Indonesian",
                model = "google/gemma-4-31b-it:free",
                mode = "Translated",
                customSystemPrompt = "",
            )
        val messages = request.getValue("messages").jsonArray
        assertEquals(1, messages.size)
        assertEquals("user", messages[0].jsonObject.getValue("role").jsonPrimitive.content)
        assertTrue(messages[0].jsonObject.getValue("content").jsonPrimitive.content.contains("Translate these song lyrics"))
    }

    @Test
    fun `compat retry sends a bare request`() {
        val request =
            buildTranslationRequest(
                text = "one",
                targetLanguage = "Indonesian",
                model = "some/model",
                mode = "Translated",
                customSystemPrompt = "",
                compat = true,
            )
        assertEquals(1, request.getValue("messages").jsonArray.size)
        assertTrue("response_format" !in request)
        assertTrue("max_tokens" !in request)
        assertTrue("temperature" !in request)
    }

    @Test
    fun `provider returned error exposes the upstream reason`() {
        val body = """{"error":{"message":"Provider returned error","code":400,"metadata":{"raw":"{\"error\":{\"code\":400,\"message\":\"Developer instruction is not enabled for models/gemma\"}}","provider_name":"Google AI Studio"}}}"""
        val error = classifyApiError(body, 400, "Bad Request", "google/gemma-4-31b-it:free")
        assertEquals(TranslationApiException.Kind.PROVIDER, error.kind)
        assertTrue(error.message!!.contains("Google AI Studio"))
        assertTrue(error.message!!.contains("Developer instruction is not enabled"))
    }

    @Test
    fun `error kinds are classified`() {
        assertEquals(TranslationApiException.Kind.AUTH, classifyApiError("""{"error":{"message":"No auth credentials found","code":401}}""", 401, "").kind)
        assertEquals(TranslationApiException.Kind.CREDITS, classifyApiError("""{"error":{"message":"Insufficient credits","code":402}}""", 402, "").kind)
        assertEquals(TranslationApiException.Kind.RATE_LIMIT, classifyApiError("""{"error":{"message":"Rate limit exceeded: free-models-per-day","code":429}}""", 429, "").kind)
        assertEquals(TranslationApiException.Kind.MODEL_NOT_FOUND, classifyApiError("""{"error":{"message":"No endpoints found for x","code":404}}""", 404, "").kind)
        // OpenRouter can report upstream failures inside an HTTP 200 body.
        assertEquals(TranslationApiException.Kind.PROVIDER, classifyApiError("""{"error":{"message":"Provider returned error","code":502}}""", 200, "OK").kind)
    }

    @Test
    fun `free openrouter models fall back through every free preset`() {
        val url = "https://openrouter.ai/api/v1/chat/completions"
        // Ember first while it lasts, then Nemotron before the Gemmas (Gemma errored on-device).
        assertEquals(
            listOf(
                "meta/muse-ember-1.1:free",
                "nvidia/nemotron-3-ultra-550b-a55b:free",
                "google/gemma-4-31b-it:free",
                "google/gemma-4-26b-a4b-it:free",
            ),
            translationModelChain(url, "meta/muse-ember-1.1:free"),
        )
        assertEquals(
            listOf(
                "google/gemma-4-31b-it:free",
                "meta/muse-ember-1.1:free",
                "nvidia/nemotron-3-ultra-550b-a55b:free",
                "google/gemma-4-26b-a4b-it:free",
            ),
            translationModelChain(url, "google/gemma-4-31b-it:free"),
        )
        assertEquals(listOf("openai/gpt-5"), translationModelChain(url, "openai/gpt-5"))
        assertEquals(listOf("gpt-5-2"), translationModelChain("https://api.kie.ai/gpt-5-2/v1/chat/completions", "gpt-5-2"))
    }

    @Test
    fun `translation parsing tolerates prose around the json`() {
        assertEquals(
            listOf("satu", "dua"),
            parseTranslationContent("Here you go:\n```json\n{\"lines\": [\"satu\", \"dua\"]}\n```", 2).getOrThrow(),
        )
    }
}
