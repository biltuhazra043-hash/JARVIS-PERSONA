package com.jarvis.ai.ai

import com.google.gson.Gson
import com.google.gson.JsonObject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.concurrent.TimeUnit

/**
 * Talks to https://openrouter.ai - gives access to dozens of hosted models
 * (GPT, Claude, Gemini, Llama, etc.) through one API key.
 * Get a key at https://openrouter.ai/keys
 */
class OpenRouterProvider(
    private val apiKey: String,
    private val model: String
) : AiProvider {

    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .build()
    private val gson = Gson()

    override suspend fun chat(messages: List<ChatMessage>): Result<String> = withContext(Dispatchers.IO) {
        if (apiKey.isBlank()) return@withContext Result.failure(Exception("OpenRouter API key set nahi hai. Settings me jaake daalo."))

        try {
            val body = JsonObject().apply {
                addProperty("model", model)
                add("messages", gson.toJsonTree(messages))
            }

            val request = Request.Builder()
                .url("https://openrouter.ai/api/v1/chat/completions")
                .addHeader("Authorization", "Bearer $apiKey")
                .addHeader("HTTP-Referer", "https://jarvis.local")
                .addHeader("X-Title", "Jarvis AI")
                .post(gson.toJson(body).toRequestBody("application/json".toMediaType()))
                .build()

            client.newCall(request).execute().use { response ->
                val raw = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    return@withContext Result.failure(Exception("OpenRouter error ${response.code}: $raw"))
                }
                val json = gson.fromJson(raw, JsonObject::class.java)
                val content = json
                    .getAsJsonArray("choices")?.get(0)?.asJsonObject
                    ?.getAsJsonObject("message")?.get("content")?.asString
                    ?: return@withContext Result.failure(Exception("OpenRouter se khaali response mila"))
                Result.success(content.trim())
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
