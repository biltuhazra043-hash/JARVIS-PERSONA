package com.jarvis.ai.automation

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent

/**
 * Gives Jarvis basic on-screen control: pressing Back/Home/Recents and
 * (via DeviceActions) launching other apps by name. You must enable this
 * manually: Settings -> Accessibility -> Installed apps -> Jarvis AI -> On.
 *
 * Deliberately NOT implemented here: reading/tapping through SMS, banking,
 * or payment app screens, or WhatsApp automation - see the project README
 * for why those are intentionally left out.
 */
class JarvisAccessibilityService : AccessibilityService() {

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // Currently unused - reserved for future features like reading the
        // active app's on-screen text for context-aware commands.
    }

    override fun onInterrupt() {}

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
    }

    override fun onDestroy() {
        super.onDestroy()
        if (instance == this) instance = null
    }

    fun pressBack() = performGlobalAction(GLOBAL_ACTION_BACK)
    fun pressHome() = performGlobalAction(GLOBAL_ACTION_HOME)
    fun openRecents() = performGlobalAction(GLOBAL_ACTION_RECENTS)
    fun pullDownNotifications() = performGlobalAction(GLOBAL_ACTION_NOTIFICATIONS)

    companion object {
        var instance: JarvisAccessibilityService? = null
            private set

        val isEnabled: Boolean get() = instance != null
    }
}
