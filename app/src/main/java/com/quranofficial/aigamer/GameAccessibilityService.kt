package com.quranofficial.aigamer

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent

class GameAccessibilityService : AccessibilityService() {
    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // Game-specific screen recognition and safe tap strategy will be added
        // after calibrating the supplied game's exact interaction rules.
    }
    override fun onInterrupt() {
        GameState.enabled = false
    }
    override fun onDestroy() {
        GameState.enabled = false
        super.onDestroy()
    }
}
