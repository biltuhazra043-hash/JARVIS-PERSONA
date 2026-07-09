package com.jarvis.ai

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import com.jarvis.ai.data.SettingsDataStore
import com.jarvis.ai.data.ConversationDatabase

class JarvisApp : Application() {

    lateinit var settings: SettingsDataStore
        private set

    lateinit var database: ConversationDatabase
        private set

    override fun onCreate() {
        super.onCreate()
        instance = this
        settings = SettingsDataStore(this)
        database = ConversationDatabase.getInstance(this)
        createNotificationChannels()
    }

    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_WAKE_WORD,
                    "Jarvis Listening",
                    NotificationManager.IMPORTANCE_LOW
                )
            )
            manager.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_TELEGRAM,
                    "Jarvis Telegram Bot",
                    NotificationManager.IMPORTANCE_LOW
                )
            )
        }
    }

    companion object {
        const val CHANNEL_WAKE_WORD = "jarvis_wake_word"
        const val CHANNEL_TELEGRAM = "jarvis_telegram"

        lateinit var instance: JarvisApp
            private set
    }
}
