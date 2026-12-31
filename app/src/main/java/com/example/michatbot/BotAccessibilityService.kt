package com.example.michatbot

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent

class BotAccessibilityService : AccessibilityService() {
    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // TODO: Handle MiChat UI events
    }

    override fun onInterrupt() {
        // Service interrupted
    }
}
