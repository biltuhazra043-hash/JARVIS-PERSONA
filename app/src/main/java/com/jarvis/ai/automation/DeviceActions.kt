package com.jarvis.ai.automation

import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.provider.Settings

/**
 * Safe, non-financial device actions Jarvis can perform on voice command.
 * Each function returns a short spoken confirmation string.
 *
 * Opening Wifi/Bluetooth/Display settings panels (instead of directly
 * flipping them) is intentional: modern Android (10+) blocks apps from
 * silently toggling system radios without the user tapping a system UI,
 * so this opens the relevant settings screen for the user to confirm.
 */
object DeviceActions {

    fun openApp(context: Context, appName: String): String {
        val pm = context.packageManager
        val apps = pm.getInstalledApplications(0)
        val match = apps.firstOrNull {
            pm.getApplicationLabel(it).toString().contains(appName, ignoreCase = true)
        }
        return if (match != null) {
            val launchIntent = pm.getLaunchIntentForPackage(match.packageName)
            if (launchIntent != null) {
                launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(launchIntent)
                "$appName khol raha hoon."
            } else {
                "$appName mila lekin khol nahi paya."
            }
        } else {
            "$appName naam ka app nahi mila."
        }
    }

    fun goBack(): String =
        if (JarvisAccessibilityService.instance?.pressBack() == true) "Theek hai."
        else accessibilityOffMessage()

    fun goHome(): String =
        if (JarvisAccessibilityService.instance?.pressHome() == true) "Home pe ja raha hoon."
        else accessibilityOffMessage()

    fun openRecents(): String =
        if (JarvisAccessibilityService.instance?.openRecents() == true) "Recent apps khol raha hoon."
        else accessibilityOffMessage()

    fun setVolume(context: Context, percent: Int): String {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
        val target = (max * percent.coerceIn(0, 100) / 100)
        am.setStreamVolume(AudioManager.STREAM_MUSIC, target, 0)
        return "Volume $percent percent kar diya."
    }

    fun openWifiSettings(context: Context): String {
        context.startActivity(Intent(Settings.ACTION_WIFI_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        return "Wifi settings khol raha hoon."
    }

    fun openBluetoothSettings(context: Context): String {
        context.startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        return "Bluetooth settings khol raha hoon."
    }

    fun openDisplaySettings(context: Context): String {
        context.startActivity(Intent(Settings.ACTION_DISPLAY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        return "Display settings khol raha hoon."
    }

    private fun accessibilityOffMessage() =
        "Ye karne ke liye pehle Settings -> Accessibility me Jarvis AI ko on karo."
}
