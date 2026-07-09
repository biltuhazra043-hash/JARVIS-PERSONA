package com.jarvis.ai.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "jarvis_settings")

/**
 * Holds all user-editable configuration: which AI provider/model to use,
 * API keys, the assistant's persona ("brain" system prompt), and the
 * Telegram bot token. Everything here is meant to be changed from the
 * Settings screen without needing a new app build - this is how Jarvis
 * "upgrades" itself: by switching providers/models/persona at runtime.
 */
class SettingsDataStore(private val context: Context) {

    private object Keys {
        val PROVIDER = stringPreferencesKey("provider") // "openrouter" | "ollama" | "custom"
        val OPENROUTER_API_KEY = stringPreferencesKey("openrouter_api_key")
        val OPENROUTER_MODEL = stringPreferencesKey("openrouter_model")
        val OLLAMA_BASE_URL = stringPreferencesKey("ollama_base_url")
        val OLLAMA_MODEL = stringPreferencesKey("ollama_model")
        val CUSTOM_BASE_URL = stringPreferencesKey("custom_base_url")
        val CUSTOM_API_KEY = stringPreferencesKey("custom_api_key")
        val CUSTOM_MODEL = stringPreferencesKey("custom_model")
        val PERSONA_PROMPT = stringPreferencesKey("persona_prompt")
        val TELEGRAM_BOT_TOKEN = stringPreferencesKey("telegram_bot_token")
        val TELEGRAM_ALLOWED_CHAT_ID = stringPreferencesKey("telegram_allowed_chat_id")
        val WAKE_WORD_ENABLED = stringPreferencesKey("wake_word_enabled")
    }

    val provider: Flow<String> = context.dataStore.data.map { it[Keys.PROVIDER] ?: "openrouter" }
    val openRouterApiKey: Flow<String> = context.dataStore.data.map { it[Keys.OPENROUTER_API_KEY] ?: "" }
    val openRouterModel: Flow<String> = context.dataStore.data.map { it[Keys.OPENROUTER_MODEL] ?: "openrouter/auto" }
    val ollamaBaseUrl: Flow<String> = context.dataStore.data.map { it[Keys.OLLAMA_BASE_URL] ?: "http://192.168.1.10:11434" }
    val ollamaModel: Flow<String> = context.dataStore.data.map { it[Keys.OLLAMA_MODEL] ?: "llama3" }
    val customBaseUrl: Flow<String> = context.dataStore.data.map { it[Keys.CUSTOM_BASE_URL] ?: "" }
    val customApiKey: Flow<String> = context.dataStore.data.map { it[Keys.CUSTOM_API_KEY] ?: "" }
    val customModel: Flow<String> = context.dataStore.data.map { it[Keys.CUSTOM_MODEL] ?: "" }
    val personaPrompt: Flow<String> = context.dataStore.data.map {
        it[Keys.PERSONA_PROMPT] ?: DEFAULT_PERSONA
    }
    val telegramBotToken: Flow<String> = context.dataStore.data.map { it[Keys.TELEGRAM_BOT_TOKEN] ?: "" }
    val telegramAllowedChatId: Flow<String> = context.dataStore.data.map { it[Keys.TELEGRAM_ALLOWED_CHAT_ID] ?: "" }
    val wakeWordEnabled: Flow<Boolean> = context.dataStore.data.map { (it[Keys.WAKE_WORD_ENABLED] ?: "true") == "true" }

    suspend fun setProvider(value: String) = set(Keys.PROVIDER, value)
    suspend fun setOpenRouterApiKey(value: String) = set(Keys.OPENROUTER_API_KEY, value)
    suspend fun setOpenRouterModel(value: String) = set(Keys.OPENROUTER_MODEL, value)
    suspend fun setOllamaBaseUrl(value: String) = set(Keys.OLLAMA_BASE_URL, value)
    suspend fun setOllamaModel(value: String) = set(Keys.OLLAMA_MODEL, value)
    suspend fun setCustomBaseUrl(value: String) = set(Keys.CUSTOM_BASE_URL, value)
    suspend fun setCustomApiKey(value: String) = set(Keys.CUSTOM_API_KEY, value)
    suspend fun setCustomModel(value: String) = set(Keys.CUSTOM_MODEL, value)
    suspend fun setPersonaPrompt(value: String) = set(Keys.PERSONA_PROMPT, value)
    suspend fun setTelegramBotToken(value: String) = set(Keys.TELEGRAM_BOT_TOKEN, value)
    suspend fun setTelegramAllowedChatId(value: String) = set(Keys.TELEGRAM_ALLOWED_CHAT_ID, value)
    suspend fun setWakeWordEnabled(value: Boolean) = set(Keys.WAKE_WORD_ENABLED, value.toString())

    suspend fun snapshotProvider(): String = provider.first()

    private suspend fun set(key: androidx.datastore.preferences.core.Preferences.Key<String>, value: String) {
        context.dataStore.edit { it[key] = value }
    }

    companion object {
        const val DEFAULT_PERSONA =
            "Tum Jarvis ho - ek deep-voiced, calm, thoda witty personal AI assistant, " +
            "Tony Stark ke Jarvis se inspired. Concise aur helpful jawab do. " +
            "Hindi-English mix (Hinglish) me baat karo jab user Hinglish me poochhe."
    }
}
