package com.jarvis.ai.voice

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import java.util.Locale
import java.util.UUID

/**
 * Wraps Android's TextToSpeech engine and tunes it for a deep, calm,
 * "Jarvis-style" male voice:
 *  - picks a male-sounding voice if the installed TTS engine offers one
 *    (Google's TTS engine ships several English voices with gender hints)
 *  - lowers pitch slightly and speaks a touch slower for a deeper tone
 *
 * Note: true studio-quality deep voices (like commercial assistants) need a
 * cloud TTS API (e.g. ElevenLabs, Azure, Google Cloud TTS). This class uses
 * the free on-device engine so it works fully offline; if you want a richer
 * voice later, swap the `speak()` internals to call a cloud TTS API instead -
 * the rest of the app doesn't need to change.
 */
class TextToSpeechManager(context: Context, private val onReady: () -> Unit = {}) {

    private var tts: TextToSpeech? = null
    private var isReady = false

    init {
        tts = TextToSpeech(context.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                configureVoice()
                isReady = true
                onReady()
            }
        }
    }

    private fun configureVoice() {
        val engine = tts ?: return
        engine.language = Locale.US

        // Try to find a male-sounding voice among the ones the engine offers.
        val maleVoice: Voice? = engine.voices?.firstOrNull { voice ->
            !voice.isNetworkConnectionRequired &&
                (voice.name.contains("male", ignoreCase = true) &&
                    !voice.name.contains("female", ignoreCase = true))
        }
        maleVoice?.let { engine.voice = it }

        // Deeper, calmer tone: slightly lower pitch, slightly slower rate.
        engine.setPitch(0.82f)
        engine.setSpeechRate(0.95f)
    }

    fun speak(text: String, onDone: (() -> Unit)? = null) {
        val engine = tts ?: return
        val id = UUID.randomUUID().toString()

        if (onDone != null) {
            engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) {}
                override fun onDone(utteranceId: String?) {
                    if (utteranceId == id) onDone()
                }
                @Deprecated("Deprecated in Java")
                override fun onError(utteranceId: String?) {}
            })
        }

        engine.speak(text, TextToSpeech.QUEUE_FLUSH, null, id)
    }

    fun stop() {
        tts?.stop()
    }

    fun shutdown() {
        tts?.shutdown()
        tts = null
    }
}
