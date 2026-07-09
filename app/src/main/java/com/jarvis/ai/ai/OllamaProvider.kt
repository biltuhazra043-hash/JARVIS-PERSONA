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
 * Talks to a local/self-hosted Ollama server (https://ollama.com), e.g.
 * "http://192.168.1.10:11434" running on your PC on the same wifi network,
 * or a remote server you control. No API key needed - fully private/offline
 * once the model is pulled on that machine (`ollama pull llama3`).
 */
class OllamaProvider(
    private val baseUrl: String,
    private val model: String
) : AiProvider {

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(120, TimeUnit.SECONDS) // local models can be slow on first load
        .build()
    private val gson = Gson()

    override suspend fun chat(messages: List<ChatMessage>): Result<String> = withContext(Dispatchers.IO) {
        if (baseUrl.isBlank()) return@withContext Result.failure(Exception("Ollama server URL set nahi hai. Settings me jaake daalo (e.g. http://192.168.1.10:11434)."))

        try {
            val body = JsonObject().apply {
                addProperty("model", model)
                add("messages", gson.toJsonTree(messages))
                addProperty("stream", false)
            }

            val url = baseUrl.trimEnd('/') + "/api/chat"
            val request = Request.Builder()
                .url(url)
                .post(gson.toJson(body).toRequestBody("application/json".toMediaType()))
                .build()

            client.newCall(request).execute().use { response ->
                val raw = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    return@withContext Result.failure(Exception("Ollama error ${response.code}: $raw"))
                }
                val json = gson.fromJson(raw, JsonObject::class.java)
                val content = json.getAsJsonObject("message")?.get("content")?.asString
                    ?: return@withContext Result.failure(Exception("Ollama se khaali response mila"))
                Result.success(content.trim())
            }
        } catch (e: Exception) {
            Result.failure(Exception("Ollama server tak nahi pahunch paya. Check karo phone aur Ollama server same wifi par hain. (${e.message})"))
        }
    }
}
