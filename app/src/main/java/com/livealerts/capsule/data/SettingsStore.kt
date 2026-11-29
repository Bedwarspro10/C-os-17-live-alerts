package com.livealerts.capsule.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class AppSettings(
    val enabled: Boolean = true,
    val offsetXDp: Float = 0f,
    val offsetYDp: Float = 0f,
    val extraWidthDp: Float = 0f,
    val blur: Boolean = true,
    val contourGlow: Boolean = true,
    val lockscreen: Boolean = true,
    val otherMedia: Boolean = true,
    /** OEM MediaLiveAlertController hides the status-bar capsule 5000 ms after a player starts. Off = keep it while playing. */
    val mediaCapsuleTimeout: Boolean = false,
    val disabledKeys: Set<String> = emptySet()
)

object SettingsStore {
    private lateinit var prefs: SharedPreferences
    private val _state = MutableStateFlow(AppSettings())
    val state: StateFlow<AppSettings> = _state.asStateFlow()

    @Synchronized
    fun init(context: Context) {
        if (this::prefs.isInitialized) return
        prefs = context.applicationContext.getSharedPreferences("capsule_prefs", Context.MODE_PRIVATE)
        _state.value = AppSettings(
            enabled = prefs.getBoolean("enabled", true),
            offsetXDp = prefs.getFloat("offX", 0f),
            offsetYDp = prefs.getFloat("offY", 0f),
            extraWidthDp = prefs.getFloat("extraW", 0f),
            blur = prefs.getBoolean("blur", true),
            contourGlow = prefs.getBoolean("glow", true),
            lockscreen = prefs.getBoolean("lock", true),
            otherMedia = prefs.getBoolean("otherMedia", true),
            mediaCapsuleTimeout = prefs.getBoolean("mediaCapsuleTimeout", false),
            disabledKeys = prefs.getStringSet("disabled", emptySet()).orEmpty().toSet()
        )
    }

    fun update(block: (AppSettings) -> AppSettings) {
        val next = _state.updateAndGetCompat(block)
        prefs.edit()
            .putBoolean("enabled", next.enabled)
            .putFloat("offX", next.offsetXDp)
            .putFloat("offY", next.offsetYDp)
            .putFloat("extraW", next.extraWidthDp)
            .putBoolean("blur", next.blur)
            .putBoolean("glow", next.contourGlow)
            .putBoolean("lock", next.lockscreen)
            .putBoolean("otherMedia", next.otherMedia)
            .putBoolean("mediaCapsuleTimeout", next.mediaCapsuleTimeout)
            .putStringSet("disabled", next.disabledKeys)
            .apply()
    }

    fun setKeyEnabled(key: String, enabled: Boolean) = update {
        it.copy(disabledKeys = if (enabled) it.disabledKeys - key else it.disabledKeys + key)
    }

    fun isEnabled(key: String): Boolean = key !in _state.value.disabledKeys

    private fun MutableStateFlow<AppSettings>.updateAndGetCompat(block: (AppSettings) -> AppSettings): AppSettings {
        var result: AppSettings
        while (true) {
            val prev = value
            result = block(prev)
            if (compareAndSet(prev, result)) return result
        }
    }
}
