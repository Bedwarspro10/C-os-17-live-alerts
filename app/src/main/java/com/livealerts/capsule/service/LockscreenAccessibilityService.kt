package com.livealerts.capsule.service

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent
import com.livealerts.capsule.util.OverlayStarter

/**
 * Exists only to own a TYPE_ACCESSIBILITY_OVERLAY window, which (unlike TYPE_APPLICATION_OVERLAY)
 * is allowed to draw above the keyguard. It never reads screen content.
 */
class LockscreenAccessibilityService : AccessibilityService() {
    override fun onServiceConnected() {
        super.onServiceConnected()
        AccessibilityBridge.service.value = this
        OverlayStarter.start(this)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) = Unit
    override fun onInterrupt() = Unit

    override fun onUnbind(intent: android.content.Intent?): Boolean {
        AccessibilityBridge.service.value = null
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        AccessibilityBridge.service.value = null
        super.onDestroy()
    }
}
