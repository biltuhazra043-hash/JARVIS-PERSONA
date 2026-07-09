package com.jarvis.ai.ai

import com.jarvis.ai.data.ConversationDatabase
import com.jarvis.ai.data.MessageEntity
import com.jarvis.ai.data.SettingsDataStore
import kotlinx.coroutines.flow.first

/**
 * The single entry point every part of the app (voice session, Telegram bot,
 * chat screen) calls to get a reply. It:
 *  1. Reads current settings to build the right AiProvider (OpenRouter /
 *     Ollama / custom) - this is the "upgradeable brain" part, since
 *     switching providers/models only needs a Settings change, no rebuild.
 *  2. Loads recent conversation history from Room for context/memory.
 *  3. Sends persona + history + new message to the provider.
 *  4. Saves both the user message and the reply back to Room.
 */
class JarvisBrain(
    private val settings: SettingsDataStore,
    private val database: ConversationDatabase
) {

    private suspend fun currentProvider(): AiProvider {
        return when (settings.provider.first()) {
            "ollama" -> OllamaProvider(
                baseUrl = settings.ollamaBaseUrl.first(),
                model = settings.ollamaModel.first()
            )
            "custom" -> CustomOpenAiCompatProvider(
                baseUrl = settings.customBaseUrl.first(),
                apiKey = settings.customApiKey.first(),
                model = settings.customModel.first()
            )
            else -> OpenRouterProvider(
                apiKey = settings.openRouterApiKey.first(),
                model = settings.openRouterModel.first()
            )
        }
    }

    suspend fun respond(userText: String, source: String): String {
        val dao = database.messageDao()
        dao.insert(MessageEntity(role = "user", content = userText, source = source))

        val persona = settings.personaPrompt.first()
        val history = dao.recent(20).reversed().map { ChatMessage(it.role, it.content) }

        val messages = mutableListOf(ChatMessage("system", persona))
        messages.addAll(history)
        messages.add(ChatMessage("user", userText))

        val provider = currentProvider()
        val result = provider.chat(messages)

        val reply = result.getOrElse { error ->
            "Sorry, thodi dikkat aa gayi: ${error.message}"
        }

        dao.insert(MessageEntity(role = "assistant", content = reply, source = source))
        return reply
    }
}
