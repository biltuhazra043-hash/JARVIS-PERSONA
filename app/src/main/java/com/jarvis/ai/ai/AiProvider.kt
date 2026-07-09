package com.jarvis.ai.ai

data class ChatMessage(val role: String, val content: String)

/**
 * Common interface every AI backend implements. To add a new provider
 * (a new API or a new local model server) later, just implement this
 * interface and register it in ProviderManager - that's the "brain upgrade"
 * mechanism: swap/add providers without touching the rest of the app.
 */
interface AiProvider {
    suspend fun chat(messages: List<ChatMessage>): Result<String>
}
