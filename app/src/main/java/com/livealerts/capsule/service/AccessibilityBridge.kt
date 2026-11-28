package com.livealerts.capsule.service

import android.accessibilityservice.AccessibilityService
import kotlinx.coroutines.flow.MutableStateFlow

object AccessibilityBridge {
    val service = MutableStateFlow<AccessibilityService?>(null)
}
