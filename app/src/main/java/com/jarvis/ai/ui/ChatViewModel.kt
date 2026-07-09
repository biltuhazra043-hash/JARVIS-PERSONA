package com.jarvis.ai.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.jarvis.ai.JarvisApp
import com.jarvis.ai.ai.JarvisBrain
import com.jarvis.ai.automation.CommandRouter
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

data class ChatItem(val fromUser: Boolean, val text: String)

class ChatViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as JarvisApp
    private val brain = JarvisBrain(app.settings, app.database)

    private val _messages = MutableStateFlow<List<ChatItem>>(emptyList())
    val messages: StateFlow<List<ChatItem>> = _messages

    private val _thinking = MutableStateFlow(false)
    val thinking: StateFlow<Boolean> = _thinking

    fun sendMessage(text: String) {
        if (text.isBlank()) return
        _messages.value = _messages.value + ChatItem(true, text)

        val deviceReply = CommandRouter.tryHandle(getApplication(), text)
        if (deviceReply != null) {
            _messages.value = _messages.value + ChatItem(false, deviceReply)
            return
        }

        _thinking.value = true
        viewModelScope.launch {
            val reply = brain.respond(text, source = "app")
            _thinking.value = false
            _messages.value = _messages.value + ChatItem(false, reply)
        }
    }
}
