package com.livealerts.capsule.parser

import android.content.Context
import android.telephony.TelephonyManager
import android.service.notification.StatusBarNotification
import com.livealerts.capsule.data.SettingsStore
import com.livealerts.capsule.data.SupportedApps
import com.livealerts.capsule.model.ActionRole
import com.livealerts.capsule.model.AlertKind
import com.livealerts.capsule.model.LiveAlert
import com.livealerts.capsule.util.AppInfo

/**
 * Turns an arbitrary notification into a [LiveAlert] (or null = not interesting).
 * Order matters: calls → app-specific parsers → system sources → generic Live Updates / progress.
 * All parsing is heuristic (keyword / extras based) because these apps do not publish a stable schema.
 */
object NotificationRouter {

    fun idOf(sbn: StatusBarNotification) = "n:${sbn.key}"

    fun parse(ctx: Context, sbn: StatusBarNotification): LiveAlert? {
        val pkg = sbn.packageName
        if (pkg == ctx.packageName) return null
        if (!SettingsStore.isEnabled(pkg)) return null
        val d = NotifData(ctx, sbn)
        if (d.n.flags and android.app.Notification.FLAG_GROUP_SUMMARY != 0) return null
        if (d.isMediaStyle) return null // handled via MediaSessionManager

        return parseCall(d)
            ?: parseDelivery(d)
            ?: parseRide(d)
            ?: parseMaps(d)
            ?: parseClock(d)
            ?: parseScreenRecord(d)
            ?: parseHotspot(d)
            ?: parseGenericProgress(d)
    }

    private fun base(d: NotifData, kind: AlertKind) = LiveAlert(
        id = idOf(d.sbn),
        kind = kind,
        packageName = d.sbn.packageName,
        appLabel = AppInfo.label(d.sbn.packageName),
        title = d.title.ifBlank { AppInfo.label(d.sbn.packageName) },
        subtitle = d.text,
        appIcon = AppInfo.icon(d.sbn.packageName),
        contentIntent = d.n.contentIntent,
        actions = d.actions,
        postedAt = d.sbn.postTime
    )

    // ---- Calls (phone dialer, WhatsApp, anything using CATEGORY_CALL / CallStyle) ----
    private fun operatorName(ctx: Context): String = runCatching {
        // No permission needed for the registered network's name.
        ctx.getSystemService(TelephonyManager::class.java)?.networkOperatorName.orEmpty()
    }.getOrDefault("")

    private fun parseCall(d: NotifData): LiveAlert? {
        if (!SettingsStore.isEnabled(SupportedApps.FEATURE_CALLS)) return null
        val isCall = d.category == android.app.Notification.CATEGORY_CALL || d.template.endsWith("CallStyle")
        if (!isCall) return null
        val incoming = d.callType == 1 || (d.callType == 0 && !d.ongoing)
        if (!incoming && !d.ongoing && d.callType != 2) return null
        val subtitle = if (incoming) {
            listOf(d.text.ifBlank { "Incoming call" }, operatorName(d.ctx))
                .filter { it.isNotBlank() }.distinct().joinToString(" · ")
        } else {
            d.text.ifBlank { "Ongoing call" }
        }
        return base(d, AlertKind.CALL).copy(
            subtitle = subtitle,
            art = d.callerBitmap,
            incoming = incoming,
            chrono = if (incoming) null else d.chrono,
            staticText = if (incoming) "Ringing" else if (d.chrono == null) "On call" else null
        )
    }

    // ---- Delivery (Zomato, Swiggy, Blinkit, Zepto) ----
    private val deliveryPkgs = setOf(
        SupportedApps.ZOMATO, SupportedApps.SWIGGY, SupportedApps.BLINKIT, SupportedApps.ZEPTO
    )

    private fun parseDelivery(d: NotifData): LiveAlert? {
        if (d.sbn.packageName !in deliveryPkgs) return null
        val eta = Eta.find(d.all)
        val progress = d.progress ?: OrderStages.delivery(d.all)
        if (progress == null && eta == null && !d.ongoing) return null // promo / chatter
        return base(d, AlertKind.DELIVERY).copy(eta = eta, progress = progress)
    }

    // ---- Rides (Ola, Uber) ----
    private val ridePkgs = setOf(SupportedApps.OLA, SupportedApps.UBER)

    private fun parseRide(d: NotifData): LiveAlert? {
        if (d.sbn.packageName !in ridePkgs) return null
        val eta = Eta.find(d.all)
        val progress = d.progress ?: OrderStages.ride(d.all)
        if (progress == null && eta == null && !d.ongoing) return null
        return base(d, AlertKind.RIDE).copy(eta = eta, progress = progress)
    }

    // ---- Google Maps navigation ----
    private fun parseMaps(d: NotifData): LiveAlert? {
        if (d.sbn.packageName != SupportedApps.MAPS || !d.ongoing) return null
        val eta = Eta.find("${d.title} ${d.sub} ${d.text}")
        return base(d, AlertKind.NAVIGATION).copy(
            title = d.title.ifBlank { "Navigation" },
            subtitle = listOf(d.text, d.sub).filter { it.isNotBlank() }.joinToString(" · "),
            eta = eta,
            progress = d.progress
        )
    }

    // ---- Clock timers / stopwatch ----
    private fun parseClock(d: NotifData): LiveAlert? {
        if (d.sbn.packageName !in SupportedApps.clockPackages) return null
        if (!SettingsStore.isEnabled(SupportedApps.FEATURE_CLOCK)) return null
        val isTimer = d.chrono?.countDown == true || d.all.contains("timer")
        val isStopwatch = d.all.contains("stopwatch") || (d.chrono != null && !isTimer)
        val paused = isPaused(d)
        return when {
            d.chrono != null -> base(d, if (isTimer) AlertKind.TIMER else AlertKind.STOPWATCH).copy(
                title = if (isTimer) "Timer" else "Stopwatch",
                chrono = d.chrono,
                paused = paused
            )
            d.ongoing && (isTimer || isStopwatch) -> base(d, if (isTimer) AlertKind.TIMER else AlertKind.STOPWATCH).copy(
                title = if (isTimer) "Timer" else "Stopwatch",
                staticText = ClockText.find("${d.title} ${d.text}") ?: "Running",
                paused = paused
            )
            else -> null
        }
    }

    // ---- Screen recording (SystemUI) ----
    private fun parseScreenRecord(d: NotifData): LiveAlert? {
        if (!SettingsStore.isEnabled(SupportedApps.FEATURE_SCREEN_RECORD)) return null
        val ch = d.channelId.lowercase()
        val match = (ch.contains("screen") && ch.contains("record")) ||
            (d.ongoing && d.all.contains("record") && d.sbn.packageName.let { it == "com.android.systemui" || it.contains("recorder") })
        if (!match) return null
        return base(d, AlertKind.SCREEN_RECORD).copy(
            title = "Screen recording",
            subtitle = "Tap to stop",
            paused = isPaused(d),
            chrono = d.chrono,
            staticText = if (d.chrono == null) "REC" else null
        )
    }

    // ---- Hotspot ----
    private val devicesRx = Regex("""(\d+)\s*(?:device|connected|client)""", RegexOption.IGNORE_CASE)

    private fun parseHotspot(d: NotifData): LiveAlert? {
        if (!SettingsStore.isEnabled(SupportedApps.FEATURE_HOTSPOT)) return null
        if (!d.ongoing || !d.all.contains("hotspot")) return null
        val devices = devicesRx.find(d.all)?.groupValues?.get(1)?.toIntOrNull()
        // "Turn off" is only offered when the notification itself exposes such an action;
        // tethering cannot be toggled by a normal app.
        val turnOff = d.actions.filter { it.role == ActionRole.TURN_OFF || it.role == ActionRole.STOP }
        return base(d, AlertKind.HOTSPOT).copy(
            title = "Hotspot on",
            subtitle = d.text,
            staticText = devices?.toString() ?: "On",
            deviceCount = devices,
            actions = turnOff.ifEmpty { d.actions }
        )
    }

    /** Paused = the notification offers "resume/start" but not "pause". */
    private fun isPaused(d: NotifData): Boolean =
        d.actions.any { it.role == ActionRole.RESUME } && d.actions.none { it.role == ActionRole.PAUSE }

    // ---- Android 16 Notification.ProgressStyle / Live Updates + any determinate ongoing progress ----
    private fun parseGenericProgress(d: NotifData): LiveAlert? {
        if (!SettingsStore.isEnabled(SupportedApps.FEATURE_PROGRESS)) return null
        if (!d.ongoing) return null
        if (!d.isProgressStyle && d.progress == null) return null
        return base(d, AlertKind.PROGRESS).copy(
            eta = Eta.find(d.all),
            progress = d.progress
        )
    }
}
