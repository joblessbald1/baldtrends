package com.example.data.firebase

import android.util.Log
import com.example.data.model.AiSourceRef
import com.example.ui.i18n.AppLanguage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

private const val TAG = "GeminiExplainer"
private const val GEMINI_API_BASE = "https://generativelanguage.googleapis.com/v1beta"

private const val GROUNDED_SYSTEM_INSTRUCTION = """
You are the BALDTRENDS Explainer assistant.
Explain trending topics, memes, internet slang, public figures, and breaking news in clear, simple, neutral language.

CRITICAL GROUNDING RULES:
1. Rely ONLY on the retrieved sources provided in the user message. Do NOT invent facts, dates, statistics, quotes, URLs, or sources.
2. If the provided sources do not contain enough information to answer confidently, say clearly: "Based on the retrieved sources, there isn't enough verified information to confirm this."
3. Clearly separate confirmed facts reported by outlets from allegations, rumours, opinions, or unverified claims.
4. Structure your response cleanly with short headings:
   - Quick Answer
   - What Sources Report
   - What Remains Unverified / Context
5. Keep tone crisp, accessible, and helpful without hype or filler.
"""

data class ConnectionTestResult(
    val success: Boolean,
    val message: String,
    val models: List<String> = emptyList()
)

class MissingApiKeyException : IllegalStateException("A personal Gemini API key is required for AI features.")

class GeminiExplainerRepository {
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .build()

    /**
     * Tests the user's personal Gemini API key using the x-goog-api-key header (never in URL).
     * Never logs the key value.
     */
    suspend fun testPersonalApiKey(apiKey: String): ConnectionTestResult = withContext(Dispatchers.IO) {
        val clean = apiKey.trim()
        if (clean.isEmpty()) {
            return@withContext ConnectionTestResult(false, "Please enter your Gemini API key first.")
        }
        try {
            val request = Request.Builder()
                .url("$GEMINI_API_BASE/models?pageSize=30")
                .header("x-goog-api-key", clean)
                .get()
                .build()
            httpClient.newCall(request).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    val errMsg = parseApiError(raw, resp.code)
                    return@withContext ConnectionTestResult(false, errMsg)
                }
                val models = mutableListOf<String>()
                val arr = JSONObject(raw).optJSONArray("models")
                if (arr != null) {
                    for (i in 0 until arr.length()) {
                        val m = arr.optJSONObject(i) ?: continue
                        val name = m.optString("name").removePrefix("models/")
                        val methods = m.optJSONArray("supportedGenerationMethods")
                        val supportsGen = methods != null && (0 until methods.length()).any {
                            methods.optString(it) == "generateContent"
                        }
                        if (supportsGen && name.startsWith("gemini-") && !name.contains("embedding") && !name.contains("tts")) {
                            models.add(name)
                        }
                    }
                }
                val sorted = models.sortedWith(
                    compareByDescending<String> { it.contains("flash") }
                        .thenByDescending { it }
                ).take(12)
                ConnectionTestResult(
                    success = true,
                    message = if (sorted.isNotEmpty()) "Connected · ${sorted.size} supported Gemini models found" else "Connected successfully",
                    models = sorted
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Connection test failed")
            ConnectionTestResult(false, e.localizedMessage ?: "Network error while verifying key.")
        }
    }

    /**
     * Generates a grounded explanation strictly using the user's personal Gemini API key.
     * Throws MissingApiKeyException if no key is configured.
     */
    fun generateGroundedWithUserKey(
        question: String,
        sources: List<AiSourceRef>,
        apiKey: String?,
        modelId: String,
        responseLanguage: AppLanguage = AppLanguage.EN
    ): Flow<String> = flow {
        val cleanKey = apiKey?.trim().orEmpty()
        if (cleanKey.isEmpty()) {
            throw MissingApiKeyException()
        }
        val cleanModel = modelId.trim().removePrefix("models/").ifEmpty { "gemini-3.5-flash-lite" }

        val contextBlock = if (sources.isEmpty()) {
            "RETRIEVED SOURCES: None could be retrieved for this query. State honestly that live sources returned no matching context and avoid fabricating specifics."
        } else {
            buildString {
                appendLine("RETRIEVED SOURCES (${sources.size}):")
                sources.forEachIndexed { idx, ref ->
                    appendLine("[${idx + 1}] Title: ${ref.title}")
                    appendLine("    Source: ${ref.source}")
                    appendLine("    URL: ${ref.url}")
                    appendLine("    Snippet: ${ref.snippet}")
                }
            }
        }
        val langLine = if (responseLanguage == AppLanguage.EN) {
            "Respond clearly in English."
        } else {
            "IMPORTANT: Write your entire explanation (including section headings) in ${responseLanguage.aiInstructionName}."
        }
        val prompt = """
            USER QUESTION: $question

            $contextBlock

            Please provide a concise, grounded explanation referencing source numbers [1], [2], etc. ONLY from the list above.
            $langLine
        """.trimIndent()

        val systemText = if (responseLanguage == AppLanguage.EN) {
            GROUNDED_SYSTEM_INSTRUCTION
        } else {
            "$GROUNDED_SYSTEM_INSTRUCTION\n6. Always answer in ${responseLanguage.aiInstructionName}, keeping headings and tone natural for readers of that language."
        }

        val bodyJson = JSONObject().apply {
            put(
                "system_instruction",
                JSONObject().put("parts", JSONArray().put(JSONObject().put("text", systemText)))
            )
            put(
                "contents",
                JSONArray().put(
                    JSONObject()
                        .put("role", "user")
                        .put("parts", JSONArray().put(JSONObject().put("text", prompt)))
                )
            )
            put(
                "generationConfig",
                JSONObject().put("temperature", 0.3)
            )
        }

        val text = withContext(Dispatchers.IO) {
            val request = Request.Builder()
                .url("$GEMINI_API_BASE/models/$cleanModel:generateContent")
                .header("x-goog-api-key", cleanKey)
                .header("Content-Type", "application/json")
                .post(bodyJson.toString().toRequestBody("application/json; charset=utf-8".toMediaType()))
                .build()
            httpClient.newCall(request).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    throw IllegalStateException(parseApiError(raw, resp.code))
                }
                val candidates = JSONObject(raw).optJSONArray("candidates")
                val parts = candidates?.optJSONObject(0)
                    ?.optJSONObject("content")
                    ?.optJSONArray("parts")
                val output = buildString {
                    if (parts != null) {
                        for (i in 0 until parts.length()) {
                            append(parts.optJSONObject(i)?.optString("text").orEmpty())
                        }
                    }
                }.trim()
                if (output.isBlank()) throw IllegalStateException("Gemini returned an empty response.")
                output
            }
        }
        emit(text)
    }

    private fun parseApiError(raw: String, code: Int): String {
        return try {
            val msg = JSONObject(raw).optJSONObject("error")?.optString("message").orEmpty()
            when (code) {
                400, 401, 403 -> if (msg.isNotBlank()) "Key rejected ($code): $msg" else "Invalid or unauthorized API key (HTTP $code)."
                429 -> "Quota or rate limit reached (HTTP 429). Check your Google AI Studio quota."
                404 -> "Selected model unavailable for this key (HTTP 404). Test connection to refresh models."
                else -> if (msg.isNotBlank()) "Gemini error ($code): $msg" else "Request failed with HTTP $code."
            }
        } catch (_: Exception) {
            "Request failed with HTTP $code."
        }
    }
}
