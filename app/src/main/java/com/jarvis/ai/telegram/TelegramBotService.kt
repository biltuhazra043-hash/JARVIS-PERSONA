package com.jarvis.ai.telegram

import android.app.Service
import android.content.Intent
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.jarvis.ai.JarvisApp
import com.jarvis.ai.MainActivity
import com.jarvis.ai.ai.JarvisBrain
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Keeps your Telegram bot alive so you can chat with Jarvis (and, since it
 * shares the same JarvisBrain + memory, get replies informed by the same
 * conversation history) from anywhere via Telegram.
 *
 * Security: if you set an "allowed chat id" in Settings, only messages from
 * that chat are answered - otherwise anyone who finds your bot's username
 * could talk to your assistant. Get your chat id by messaging your bot once
 * and checking https://api.telegram.org/bot<token>/getUpdates in a browser.
 */
class TelegramBotService : Service() {

    private val scope = CoroutineScope(Dispatchers.IO + Job())
    private lateinit var brain: JarvisBrain
    private var pollJob: Job? = null

    override fun onCreate() {
        super.onCreate()
        val app = application as JarvisApp
        brain = JarvisBrain(app.settings, app.database)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        startForeground(NOTIFICATION_ID, buildNotification("Telegram bot active"))
        startPolling()
        return START_STICKY
    }

    private fun startPolling() {
        pollJob?.cancel()
        pollJob = scope.launch {
            val app = application as JarvisApp
            val token = app.settings.telegramBotToken.first()
            if (token.isBlank()) return@launch

            val allowedChatId = app.settings.telegramAllowedChatId.first().toLongOrNull()
            val api = TelegramApi(token)
            var offset = 0L

            while (isActive) {
                val (newOffset, messages) = runCatching { api.getUpdates(offset) }
                    .getOrElse { offset to emptyList() }
                offset = newOffset

                for (msg in messages) {
                    if (allowedChatId != null && msg.chatId != allowedChatId) {
                        api.sendMessage(msg.chatId, "Ye bot private hai, tumhare liye configured nahi hai.")
                        continue
                    }
                    val reply = brain.respond(msg.text, source = "telegram")
                    api.sendMessage(msg.chatId, reply)
                }
            }
        }
    }

    private fun buildNotification(text: String) =
        NotificationCompat.Builder(this, JarvisApp.CHANNEL_TELEGRAM)
            .setContentTitle("Jarvis AI - Telegram")
            .setContentText(text)
            .setSmallIcon(android.R.drawable.stat_notify_chat)
            .setContentIntent(
                android.app.PendingIntent.getActivity(
                    this, 0, Intent(this, MainActivity::class.java),
                    android.app.PendingIntent.FLAG_IMMUTABLE
                )
            )
            .setOngoing(true)
            .build()

    override fun onDestroy() {
        super.onDestroy()
        pollJob?.cancel()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        private const val NOTIFICATION_ID = 43
    }
}
