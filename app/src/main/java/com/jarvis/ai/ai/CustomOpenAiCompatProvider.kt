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
 * Works with ANY API that speaks the OpenAI chat-completions format
 * (Groq, Together.ai, Fireworks, DeepSeek, a self-hosted vLLM/LM Studio
 * server, etc). Just point baseUrl at "<host>/v1/chat/completions",
 * paste the API key, and set the model name. This is how you "add" a
 * new brain/model later without any app update.
 */
class CustomOpenAiCompatProvider(
    private val baseUrl: String,
    private val apiKey: String,
    private val model: String
) : AiProvider {

    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .build()
    private val gson = Gson()

    override suspend fun chat(messages: List<ChatMessage>): Result<String> = withContext(Dispatchers.IO) {
        if (baseUrl.isBlank()) return@withContext Result.failure(Exception("Custom API URL set nahi hai."))

        try {
            val body = JsonObject().apply {
                addProperty("model", model)
                add("messages", gson.toJsonTree(messages))
            }

            val requestBuilder = Request.Builder()
                .url(baseUrl)
                .post(gson.toJson(body).toRequestBody("application/json".toMediaType()))

            if (apiKey.isNotBlank()) {
                requestBuilder.addHeader("Authorization", "Bearer $apiKey")
            }

            client.newCall(requestBuilder.build()).execute().use { response ->
                val raw = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    return@withContext Result.failure(Exception("API error ${response.code}: $raw"))
                }
                val json = gson.fromJson(raw, JsonObject::class.java)
                val content = json
                    .getAsJsonArray("choices")?.get(0)?.asJsonObject
                    ?.getAsJsonObject("message")?.get("content")?.asString
                    ?: return@withContext Result.failure(Exception("API se khaali response mila"))
                Result.success(content.trim())
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
