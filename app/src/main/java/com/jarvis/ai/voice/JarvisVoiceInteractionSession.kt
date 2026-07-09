package com.jarvis.ai.voice

import android.content.Context
import android.graphics.Color
import android.service.voice.VoiceInteractionSession
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.widget.TextView
import com.jarvis.ai.JarvisApp
import com.jarvis.ai.ai.JarvisBrain
import com.jarvis.ai.automation.CommandRouter
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * Shown when the user triggers the assistant (long-press home / assist
 * gesture) after picking Jarvis as the default assistant app. Listens once,
 * sends the command to JarvisBrain, speaks + shows the reply, then closes.
 */
class JarvisVoiceInteractionSession(context: Context) : VoiceInteractionSession(context) {

    private val scope = CoroutineScope(Dispatchers.Main + Job())
    private val recognizerManager = SpeechRecognizerManager(context)
    private val tts = TextToSpeechManager(context)
    private val brain: JarvisBrain
    private lateinit var statusText: TextView

    init {
        val app = context.applicationContext as JarvisApp
        brain = JarvisBrain(app.settings, app.database)
    }

    override fun onCreateContentView(): View {
        statusText = TextView(context).apply {
            text = "Jarvis sun raha hai..."
            setTextColor(Color.WHITE)
            textSize = 20f
            gravity = Gravity.CENTER
            setPadding(48, 96, 48, 96)
            setBackgroundColor(Color.parseColor("#0D1B2A"))
        }
        return statusText
    }

    override fun onShow(args: android.os.Bundle?, showFlags: Int) {
        super.onShow(args, showFlags)
        statusText.text = "Jarvis sun raha hai..."
        recognizerManager.listenOnce(
            onResult = { command -> handleCommand(command) },
            onError = {
                statusText.text = "Kuch sunayi nahi diya, dobara try karo."
                closeSoon()
            }
        )
    }

    private fun handleCommand(command: String) {
        if (command.isBlank()) {
            statusText.text = "Kuch sunayi nahi diya."
            closeSoon()
            return
        }
        statusText.text = "Aap: $command\n\nSoch raha hoon..."
        val deviceReply = CommandRouter.tryHandle(context, command)
        if (deviceReply != null) {
            statusText.text = "Jarvis: $deviceReply"
            tts.speak(deviceReply) { closeSoon() }
            return
        }
        scope.launch {
            val reply = brain.respond(command, source = "voice")
            statusText.text = "Jarvis: $reply"
            tts.speak(reply) { closeSoon() }
        }
    }

    private fun closeSoon() {
        statusText.postDelayed({ hide() }, 2500)
    }

    override fun onHide() {
        super.onHide()
        recognizerManager.stop()
    }

    override fun onDestroy() {
        super.onDestroy()
        tts.shutdown()
    }
}
