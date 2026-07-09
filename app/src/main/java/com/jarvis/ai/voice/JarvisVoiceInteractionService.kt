package com.jarvis.ai.voice

import android.service.voice.VoiceInteractionService

/**
 * Marker service required by Android to let the user pick Jarvis in
 * Settings -> Apps -> Default apps -> Digital assistant app (or
 * Settings -> Google -> ... -> Assist app on some OEM skins).
 * The actual conversation happens in JarvisVoiceInteractionSession.
 */
class JarvisVoiceInteractionService : VoiceInteractionService()
