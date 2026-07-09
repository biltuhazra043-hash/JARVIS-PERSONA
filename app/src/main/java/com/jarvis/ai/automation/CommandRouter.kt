package com.jarvis.ai.automation

import android.content.Context

/**
 * Very small rule-based router: checks if the user's text is a device
 * command Jarvis can execute directly (open an app, change volume, open a
 * settings screen, go back/home). If it matches, the command is executed
 * immediately and a confirmation is returned - the AI provider is never
 * called for these, so device control works even without internet/API keys.
 * Anything that doesn't match falls through to JarvisBrain (the LLM).
 */
object CommandRouter {

    private val openAppRegex = Regex("""(?:open|khol[o]?)\s+(.+)""", RegexOption.IGNORE_CASE)
    private val volumeRegex = Regex("""volume\s+(\d{1,3})""", RegexOption.IGNORE_CASE)

    fun tryHandle(context: Context, text: String): String? {
        val lower = text.trim().lowercase()

        volumeRegex.find(lower)?.let { match ->
            val percent = match.groupValues[1].toIntOrNull() ?: return@let
            return DeviceActions.setVolume(context, percent)
        }

        when {
            lower.contains("go back") || lower == "back" || lower == "peeche jao" ->
                return DeviceActions.goBack()

            lower.contains("go home") || lower == "home" || lower == "ghar jao" ->
                return DeviceActions.goHome()

            lower.contains("recent app") ->
                return DeviceActions.openRecents()

            lower.contains("wifi setting") ->
                return DeviceActions.openWifiSettings(context)

            lower.contains("bluetooth setting") ->
                return DeviceActions.openBluetoothSettings(context)

            lower.contains("brightness") || lower.contains("display setting") ->
                return DeviceActions.openDisplaySettings(context)
        }

        openAppRegex.find(lower)?.let { match ->
            val appName = match.groupValues[1].trim()
            if (appName.isNotBlank()) {
                return DeviceActions.openApp(context, appName)
            }
        }

        return null
    }
}
