package com.jarvis.ai.telegram

import com.google.gson.JsonObject
import com.google.gson.JsonParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.concurrent.TimeUnit

data class TelegramMessage(val chatId: Long, val text: String)

/**
 * Minimal client for the official Telegram Bot API (https://core.telegram.org/bots/api).
 * Create a bot via @BotFather on Telegram to get a token, paste it in Settings.
 * Uses long-polling (getUpdates) so no public webhook server is needed.
 */
class TelegramApi(private val botToken: String) {

    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(35, TimeUnit.SECONDS) // long-poll timeout (30s) + buffer
        .build()

    private val base = "https://api.telegram.org/bot$botToken"

    /** Long-polls for new messages. Blocks the calling coroutine up to ~30s. */
    suspend fun getUpdates(offset: Long): Pair<Long, List<TelegramMessage>> = withContext(Dispatchers.IO) {
        val url = "$base/getUpdates?timeout=30&offset=$offset"
        val request = Request.Builder().url(url).build()

        client.newCall(request).execute().use { response ->
            val raw = response.body?.string().orEmpty()
            if (!response.isSuccessful) return@withContext offset to emptyList()

            val root = JsonParser.parseString(raw).asJsonObject
            val results = root.getAsJsonArray("result") ?: return@withContext offset to emptyList()

            var newOffset = offset
            val messages = mutableListOf<TelegramMessage>()

            for (element in results) {
                val update = element.asJsonObject
                val updateId = update.get("update_id").asLong
                newOffset = updateId + 1

                val message = update.getAsJsonObject("message") ?: continue
                val text = message.get("text")?.asString ?: continue
                val chatId = message.getAsJsonObject("chat").get("id").asLong
                messages.add(TelegramMessage(chatId, text))
            }
            newOffset to messages
        }
    }

    suspend fun sendMessage(chatId: Long, text: String) = withContext(Dispatchers.IO) {
        val body = JsonObject().apply {
            addProperty("chat_id", chatId)
            addProperty("text", text)
        }
        val request = Request.Builder()
            .url("$base/sendMessage")
            .post(body.toString().toRequestBody("application/json".toMediaType()))
            .build()
        runCatching { client.newCall(request).execute().close() }
    }
}
