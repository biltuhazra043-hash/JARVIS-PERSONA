package com.jarvis.ai.voice

import android.app.Service
import android.content.Intent
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.jarvis.ai.JarvisApp
import com.jarvis.ai.MainActivity
import com.jarvis.ai.ai.JarvisBrain
import com.jarvis.ai.automation.CommandRouter
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * Always-on "Hey Jarvis" listener. Runs as a foreground service (so Android
 * doesn't kill it) and keeps restarting Android's SpeechRecognizer in a loop,
 * checking every partial/final result for the wake phrase. When it hears
 * "hey jarvis", it stops the wake loop, listens for the actual command,
 * sends it to JarvisBrain, speaks the reply out loud, then resumes listening
 * for the wake word again.
 *
 * Trade-off vs a dedicated wake-word engine (like Picovoice Porcupine):
 * this approach uses more battery since it keeps the speech recognizer
 * running, and can be paused by the OS if the phone is in deep doze. It
 * needs no extra API key though, so it works out of the box.
 */
class WakeWordService : Service() {

    private val scope = CoroutineScope(Dispatchers.Main + Job())
    private lateinit var recognizerManager: SpeechRecognizerManager
    private lateinit var tts: TextToSpeechManager
    private lateinit var brain: JarvisBrain
    private var listeningForCommand = false

    private val wakePhrases = listOf("hey jarvis", "hey jarvish", "hey jaarvis", "ok jarvis")

    override fun onCreate() {
        super.onCreate()
        val app = application as JarvisApp
        recognizerManager = SpeechRecognizerManager(this)
        tts = TextToSpeechManager(this)
        brain = JarvisBrain(app.settings, app.database)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        startForeground(NOTIFICATION_ID, buildNotification("Hey Jarvis sun raha hoon..."))
        startWakeLoop()
        return START_STICKY
    }

    private fun startWakeLoop() {
        recognizerManager.listenOnce(
            onPartial = { partial -> checkForWake(partial) },
            onResult = { finalText ->
                if (!listeningForCommand) {
                    if (!checkForWake(finalText)) {
                        // nothing matched, just restart the wake loop
                        startWakeLoop()
                    }
                }
            },
            onError = {
                // Recognizer errors (timeout, no match, busy) - just restart
                if (!listeningForCommand) startWakeLoop()
            }
        )
    }

    /** Returns true if the wake word was found and command-listening started. */
    private fun checkForWake(text: String): Boolean {
        val lower = text.lowercase()
        val matched = wakePhrases.any { lower.contains(it) }
        if (matched && !listeningForCommand) {
            listeningForCommand = true
            updateNotification("Haan bolo, sun raha hoon...")
            tts.speak("Haan, bolo") {
                listenForCommand()
            }
            return true
        }
        return false
    }

    private fun listenForCommand() {
        recognizerManager.listenOnce(
            onResult = { command ->
                listeningForCommand = false
                if (command.isNotBlank()) {
                    updateNotification("Soch raha hoon...")
                    val deviceReply = CommandRouter.tryHandle(this, command)
                    if (deviceReply != null) {
                        tts.speak(deviceReply) {
                            updateNotification("Hey Jarvis sun raha hoon...")
                            startWakeLoop()
                        }
                    } else {
                        scope.launch {
                            val reply = brain.respond(command, source = "voice")
                            tts.speak(reply) {
                                updateNotification("Hey Jarvis sun raha hoon...")
                                startWakeLoop()
                            }
                        }
                    }
                } else {
                    updateNotification("Hey Jarvis sun raha hoon...")
                    startWakeLoop()
                }
            },
            onError = {
                listeningForCommand = false
                updateNotification("Hey Jarvis sun raha hoon...")
                startWakeLoop()
            }
        )
    }

    private fun buildNotification(text: String) =
        NotificationCompat.Builder(this, JarvisApp.CHANNEL_WAKE_WORD)
            .setContentTitle("Jarvis AI")
            .setContentText(text)
            .setSmallIcon(android.R.drawable.ic_btn_speak_now)
            .setContentIntent(
                android.app.PendingIntent.getActivity(
                    this, 0, Intent(this, MainActivity::class.java),
                    android.app.PendingIntent.FLAG_IMMUTABLE
                )
            )
            .setOngoing(true)
            .build()

    private fun updateNotification(text: String) {
        val manager = getSystemService(NotificationManager::class.java)
        manager?.notify(NOTIFICATION_ID, buildNotification(text))
    }

    override fun onDestroy() {
        super.onDestroy()
        recognizerManager.stop()
        tts.shutdown()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        private const val NOTIFICATION_ID = 42
    }
}

private typealias NotificationManager = android.app.NotificationManager
