package com.jarvis.ai.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.jarvis.ai.JarvisApp
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

data class SettingsState(
    val provider: String = "openrouter",
    val openRouterApiKey: String = "",
    val openRouterModel: String = "openrouter/auto",
    val ollamaBaseUrl: String = "http://192.168.1.10:11434",
    val ollamaModel: String = "llama3",
    val customBaseUrl: String = "",
    val customApiKey: String = "",
    val customModel: String = "",
    val personaPrompt: String = "",
    val telegramBotToken: String = "",
    val telegramAllowedChatId: String = "",
    val wakeWordEnabled: Boolean = true
)

class SettingsViewModel(application: Application) : AndroidViewModel(application) {

    private val settings = (application as JarvisApp).settings

    private val _state = MutableStateFlow(SettingsState())
    val state: StateFlow<SettingsState> = _state

    init {
        viewModelScope.launch {
            _state.value = SettingsState(
                provider = settings.provider.first(),
                openRouterApiKey = settings.openRouterApiKey.first(),
                openRouterModel = settings.openRouterModel.first(),
                ollamaBaseUrl = settings.ollamaBaseUrl.first(),
                ollamaModel = settings.ollamaModel.first(),
                customBaseUrl = settings.customBaseUrl.first(),
                customApiKey = settings.customApiKey.first(),
                customModel = settings.customModel.first(),
                personaPrompt = settings.personaPrompt.first(),
                telegramBotToken = settings.telegramBotToken.first(),
                telegramAllowedChatId = settings.telegramAllowedChatId.first(),
                wakeWordEnabled = settings.wakeWordEnabled.first()
            )
        }
    }

    fun update(transform: (SettingsState) -> SettingsState) {
        _state.value = transform(_state.value)
    }

    fun save() {
        val s = _state.value
        viewModelScope.launch {
            settings.setProvider(s.provider)
            settings.setOpenRouterApiKey(s.openRouterApiKey)
            settings.setOpenRouterModel(s.openRouterModel)
            settings.setOllamaBaseUrl(s.ollamaBaseUrl)
            settings.setOllamaModel(s.ollamaModel)
            settings.setCustomBaseUrl(s.customBaseUrl)
            settings.setCustomApiKey(s.customApiKey)
            settings.setCustomModel(s.customModel)
            settings.setPersonaPrompt(s.personaPrompt)
            settings.setTelegramBotToken(s.telegramBotToken)
            settings.setTelegramAllowedChatId(s.telegramAllowedChatId)
            settings.setWakeWordEnabled(s.wakeWordEnabled)
        }
    }
}
