package com.livealerts.capsule.model

import android.app.PendingIntent
import android.graphics.Bitmap
import android.media.session.PlaybackState
import android.os.SystemClock

/**
 * Declaration order does not matter; [priority] decides stacking order (highest first).
 * The reference ColorOS stack is: recording → stopwatch → music → hotspot.
 */
enum class AlertKind(val priority: Int) {
    CALL(100),
    SCREEN_RECORD(90),
    TIMER(80),
    STOPWATCH(75),
    RIDE(65),
    NAVIGATION(60),
    DELIVERY(55),
    MEDIA(50),
    HOTSPOT(40),
    CHARGING(35),
    PROGRESS(30)
}

/** What a notification action does. Classified from its label; unknown labels stay [OTHER]. */
enum class ActionRole {
    ANSWER, DECLINE, HANGUP, STOP, PAUSE, RESUME, LAP, MIC, SPEAKER, TURN_OFF, OTHER;

    companion object {
        private val rules: List<Pair<ActionRole, Regex>> = listOf(
            ANSWER to Regex("answer|accept", RegexOption.IGNORE_CASE),
            DECLINE to Regex("decline|reject", RegexOption.IGNORE_CASE),
            HANGUP to Regex("hang\\s?up|end call|disconnect", RegexOption.IGNORE_CASE),
            TURN_OFF to Regex("turn off|switch off|disable", RegexOption.IGNORE_CASE),
            RESUME to Regex("\\b(resume|continue|start|play)\\b", RegexOption.IGNORE_CASE),
            PAUSE to Regex("\\bpause\\b", RegexOption.IGNORE_CASE),
            STOP to Regex("\\bstop\\b", RegexOption.IGNORE_CASE),
            LAP to Regex("\\blap\\b", RegexOption.IGNORE_CASE),
            MIC to Regex("\\bmic|microphone", RegexOption.IGNORE_CASE),
            SPEAKER to Regex("speaker|internal audio|device audio|\\bsound\\b", RegexOption.IGNORE_CASE)
        )

        fun classify(label: String): ActionRole =
            rules.firstOrNull { (_, rx) -> rx.containsMatchIn(label) }?.first ?: OTHER
    }
}

/**
 * [intent] is a real notification action. [local] exists only for synthetic test alerts.
 * A card only renders a control when [usable] – we never draw controls that do nothing.
 * [active] is the toggle state when known (null = unknown, rendered neutral).
 */
data class AlertAction(
    val label: String,
    val intent: PendingIntent?,
    val role: ActionRole = ActionRole.classify(label),
    val local: (() -> Unit)? = null,
    val active: Boolean? = null
) {
    val usable: Boolean get() = intent != null || local != null
}

/** Wall-clock based chronometer (Notification.when). */
data class Chrono(val baseTimeMs: Long, val countDown: Boolean)

/** A custom action published by the media session (PlaybackState.CustomAction). Slot E4/E5 of the Seedling card. */
data class MediaCustomAction(
    val id: String,
    val name: String,
    /** Icon loaded from the session app's own resources; null when it could not be loaded. */
    val icon: Bitmap?
)

/** Heart/like rating exposed through MediaSession (ACTION_SET_RATING + RATING_HEART). */
data class MediaRating(val liked: Boolean)

/**
 * Public-API counterpart of the OEM `SeedlingMediaData` fields that MediaLiveAlertController puts in
 * oplus.livealert.card: state, currentTime/duration ("progress"), seekAvailable/seekEnable, the prev /
 * play-pause / next buttons and up to two custom buttons.
 */
data class MediaInfo(
    val isPlaying: Boolean,
    val positionMs: Long,
    val durationMs: Long,
    val speed: Float,
    /** SystemClock.elapsedRealtime() at which [positionMs] was valid. */
    val updateElapsedMs: Long,
    /** PlaybackState.STATE_* (BUFFERING/CONNECTING count as "active" like SeedlingMediaData.isConnectingState). */
    val state: Int = if (isPlaying) PlaybackState.STATE_PLAYING else PlaybackState.STATE_PAUSED,
    val seekEnabled: Boolean = false,
    val canPrev: Boolean = true,
    val canNext: Boolean = true,
    val customActions: List<MediaCustomAction> = emptyList(),
    val rating: MediaRating? = null,
    /** Optional media/provider source glyph corresponding to the Seedling card content label. */
    val contentLabelBitmap: Bitmap? = null,
    /** Provider recommendation artwork (typically absent from public MediaSession metadata). */
    val recommendationImages: List<Bitmap> = emptyList()
) {
    fun currentPositionMs(nowElapsed: Long = SystemClock.elapsedRealtime()): Long {
        val p = if (isPlaying) positionMs + ((nowElapsed - updateElapsedMs) * speed).toLong() else positionMs
        return if (durationMs > 0) p.coerceIn(0L, durationMs) else p.coerceAtLeast(0L)
    }
}

data class LiveAlert(
    val id: String,
    val kind: AlertKind,
    val packageName: String,
    val appLabel: String,
    val title: String,
    val subtitle: String = "",
    val appIcon: Bitmap? = null,
    /** Album art, or the caller's photo for [AlertKind.CALL]. */
    val art: Bitmap? = null,
    val progress: Float? = null,
    val eta: String? = null,
    val staticText: String? = null,
    val chrono: Chrono? = null,
    val media: MediaInfo? = null,
    val contentIntent: PendingIntent? = null,
    val actions: List<AlertAction> = emptyList(),
    val postedAt: Long = System.currentTimeMillis(),
    val paused: Boolean = false,
    val incoming: Boolean = false,
    val deviceCount: Int? = null,
    val batteryPercent: Int? = null,
    /** Extra one-line detail (e.g. "Lap 3", plug type). */
    val detail: String? = null,
    val isTest: Boolean = false,
    /** false = capsule hidden (optional OEM 5 s status-bar timeout); the card/stack still works. */
    val capsuleVisible: Boolean = true
) {
    /** Drives the rotating contour glow around the compact capsule. */
    val isLive: Boolean
        get() = when (kind) {
            AlertKind.MEDIA -> media?.isPlaying == true
            AlertKind.SCREEN_RECORD, AlertKind.STOPWATCH, AlertKind.TIMER -> !paused
            AlertKind.PROGRESS, AlertKind.HOTSPOT, AlertKind.CHARGING -> false
            else -> true
        }

    /** First usable action matching any of [roles]. */
    fun action(vararg roles: ActionRole): AlertAction? =
        actions.firstOrNull { it.role in roles && it.usable }
}

enum class MediaAction { PLAY_PAUSE, NEXT, PREVIOUS, SEEK, TOGGLE_LIKE }
