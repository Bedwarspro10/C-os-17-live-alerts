package com.livealerts.capsule.util

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import android.os.SystemClock
import com.livealerts.capsule.data.AlertRepository
import com.livealerts.capsule.data.SupportedApps
import com.livealerts.capsule.model.ActionRole
import com.livealerts.capsule.model.AlertAction
import com.livealerts.capsule.model.AlertKind
import com.livealerts.capsule.model.Chrono
import com.livealerts.capsule.model.LiveAlert
import com.livealerts.capsule.model.MediaInfo
import com.livealerts.capsule.ui.formatClock

/**
 * Synthetic alerts for calibration without waiting for real notifications.
 * Their buttons run local lambdas (marked [LiveAlert.isTest]); real alerts only ever show controls that map
 * to a real notification action.
 */
object TestAlerts {

    private fun art(): Bitmap {
        val b = Bitmap.createBitmap(256, 256, Bitmap.Config.ARGB_8888)
        val p = Paint().apply {
            shader = LinearGradient(0f, 0f, 256f, 256f, 0xFFFF4E50.toInt(), 0xFF3A1C71.toInt(), Shader.TileMode.CLAMP)
        }
        Canvas(b).drawRect(0f, 0f, 256f, 256f, p)
        return b
    }

    fun music() = AlertRepository.upsert(
        LiveAlert(
            id = "test:music", kind = AlertKind.MEDIA, packageName = SupportedApps.SPOTIFY, appLabel = "Spotify",
            title = "Luminpearl", subtitle = "KORN-Z",
            appIcon = AppInfo.iconOrSelf(SupportedApps.SPOTIFY), art = art(),
            media = MediaInfo(true, 134_000, 337_000, 1f, SystemClock.elapsedRealtime(), seekEnabled = true, rating = com.livealerts.capsule.model.MediaRating(false)),
            isTest = true
        )
    )

    fun zomato() = AlertRepository.upsert(
        LiveAlert(
            id = "test:zomato", kind = AlertKind.DELIVERY, packageName = SupportedApps.ZOMATO, appLabel = "Zomato",
            title = "Your order is on the way", subtitle = "Rider Rahul is bringing your order from Burger Singh",
            appIcon = AppInfo.icon(SupportedApps.ZOMATO), eta = "12 min", progress = 0.72f,
            actions = listOf(AlertAction("Call rider", null)), // no intent -> hidden, as designed
            isTest = true
        )
    )

    fun timer() = AlertRepository.upsert(
        LiveAlert(
            id = "test:timer", kind = AlertKind.TIMER, packageName = "com.google.android.deskclock", appLabel = "Clock",
            title = "Timer", subtitle = "Tea",
            appIcon = AppInfo.icon("com.google.android.deskclock"),
            chrono = Chrono(System.currentTimeMillis() + 5 * 60_000L, countDown = true),
            isTest = true
        )
    )

    // ------------------------------------------------------------------ stopwatch (pause/resume + lap)

    private var swBase = 0L
    private var swPausedAt: Long? = null
    private var swLaps = 0

    private fun stopwatchAlert(): LiveAlert {
        val paused = swPausedAt
        val toggle = AlertAction(
            label = if (paused != null) "Resume" else "Pause", intent = null,
            role = if (paused != null) ActionRole.RESUME else ActionRole.PAUSE,
            local = {
                val now = System.currentTimeMillis()
                val p = swPausedAt
                if (p == null) swPausedAt = now else { swBase += now - p; swPausedAt = null }
                AlertRepository.upsert(stopwatchAlert())
            }
        )
        val lap = AlertAction("Lap", null, ActionRole.LAP, local = {
            swLaps++
            AlertRepository.upsert(stopwatchAlert())
        })
        return LiveAlert(
            id = "test:stopwatch", kind = AlertKind.STOPWATCH, packageName = "com.google.android.deskclock",
            appLabel = "Clock", title = "Stopwatch",
            appIcon = AppInfo.icon("com.google.android.deskclock"),
            chrono = if (paused == null) Chrono(swBase, countDown = false) else null,
            staticText = paused?.let { formatClock((it - swBase) / 1000) },
            paused = paused != null,
            detail = if (swLaps > 0) "Lap $swLaps" else null,
            actions = listOf(toggle, lap),
            isTest = true
        )
    }

    fun stopwatch() {
        swBase = System.currentTimeMillis() - (15 * 60 + 44) * 1000L
        swPausedAt = null
        swLaps = 0
        AlertRepository.upsert(stopwatchAlert())
    }

    // ------------------------------------------------------------------ screen recording

    private var recBase = 0L
    private var recPausedAt: Long? = null
    private var recSpeaker = true
    private var recMic = false

    private fun recordingAlert(): LiveAlert {
        val paused = recPausedAt
        val speaker = AlertAction("Speaker", null, ActionRole.SPEAKER, active = recSpeaker, local = {
            recSpeaker = !recSpeaker; AlertRepository.upsert(recordingAlert())
        })
        val mic = AlertAction("Microphone", null, ActionRole.MIC, active = recMic, local = {
            recMic = !recMic; AlertRepository.upsert(recordingAlert())
        })
        val toggle = AlertAction(
            if (paused != null) "Resume" else "Pause", null,
            if (paused != null) ActionRole.RESUME else ActionRole.PAUSE,
            local = {
                val now = System.currentTimeMillis()
                val p = recPausedAt
                if (p == null) recPausedAt = now else { recBase += now - p; recPausedAt = null }
                AlertRepository.upsert(recordingAlert())
            }
        )
        val stop = AlertAction("Stop", null, ActionRole.STOP, local = { AlertRepository.remove("test:record") })
        return LiveAlert(
            id = "test:record", kind = AlertKind.SCREEN_RECORD, packageName = "com.android.systemui",
            appLabel = "Screen recorder", title = "Screen recording",
            chrono = if (paused == null) Chrono(recBase, countDown = false) else null,
            staticText = paused?.let { formatClock((it - recBase) / 1000) },
            paused = paused != null,
            actions = listOf(speaker, mic, toggle, stop),
            isTest = true
        )
    }

    fun screenRecord() {
        recBase = System.currentTimeMillis() - 4_000L
        recPausedAt = null
        recSpeaker = true
        recMic = false
        AlertRepository.upsert(recordingAlert())
    }

    // ------------------------------------------------------------------ hotspot

    fun hotspot() = AlertRepository.upsert(
        LiveAlert(
            id = "test:hotspot", kind = AlertKind.HOTSPOT, packageName = "com.android.systemui", appLabel = "Hotspot",
            title = "Hotspot on", subtitle = "Personal hotspot", deviceCount = 1, staticText = "1",
            actions = listOf(AlertAction("Turn off", null, ActionRole.TURN_OFF, local = { AlertRepository.remove("test:hotspot") })),
            isTest = true
        )
    )

    // ------------------------------------------------------------------ charging

    fun charging() = AlertRepository.upsert(
        LiveAlert(
            id = "test:charging", kind = AlertKind.CHARGING, packageName = "android", appLabel = "Battery",
            title = "Charging", subtitle = "Charger connected", progress = 0.63f, batteryPercent = 63, staticText = "63%",
            isTest = true
        )
    )

    // ------------------------------------------------------------------ calls

    fun call() = AlertRepository.upsert(
        LiveAlert(
            id = "test:call", kind = AlertKind.CALL, packageName = "com.google.android.dialer", appLabel = "Phone",
            title = "Aarav Sharma", subtitle = "Ongoing call",
            appIcon = AppInfo.icon("com.google.android.dialer"),
            chrono = Chrono(System.currentTimeMillis() - 63_000L, countDown = false),
            actions = listOf(AlertAction("Hang up", null, ActionRole.HANGUP, local = { AlertRepository.remove("test:call") })),
            isTest = true
        )
    )

    fun incomingCall() = AlertRepository.upsert(
        LiveAlert(
            id = "test:call", kind = AlertKind.CALL, packageName = "com.google.android.dialer", appLabel = "Phone",
            title = "Aarav Sharma", subtitle = "Incoming call · Jio",
            appIcon = AppInfo.icon("com.google.android.dialer"),
            incoming = true, staticText = "Ringing",
            actions = listOf(
                AlertAction("Decline", null, ActionRole.DECLINE, local = { AlertRepository.remove("test:call") }),
                AlertAction("Answer", null, ActionRole.ANSWER, local = { call() })
            ),
            isTest = true
        )
    )

    /** The reference arrangement: recording, stopwatch, music, hotspot – all open at once. */
    fun stack() {
        screenRecord(); stopwatch(); music(); hotspot()
        AlertRepository.setExpanded(true)
    }

    fun clear() = AlertRepository.clearTests()
}
