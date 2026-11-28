package com.livealerts.capsule.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Handler
import android.os.Looper
import androidx.core.content.ContextCompat
import com.livealerts.capsule.data.AlertRepository
import com.livealerts.capsule.data.SettingsStore
import com.livealerts.capsule.data.SupportedApps
import com.livealerts.capsule.model.AlertKind
import com.livealerts.capsule.model.LiveAlert

/**
 * Charging alert from the sticky ACTION_BATTERY_CHANGED broadcast (cannot be declared in the manifest,
 * so it is registered by the overlay service and unregistered in [stop]).
 *
 * Only reacts when level / plug / status actually change, and the card is shown for a few seconds after
 * plugging in, then tucked away (it is not a permanent capsule while the phone sits on a charger).
 */
class ChargingMonitor(private val context: Context) {

    private val handler = Handler(Looper.getMainLooper())
    private var registered = false
    private var seeded = false
    private var lastLevel = -1
    private var lastPlugged = -1
    private var lastStatus = -1

    private val autoHide = Runnable { AlertRepository.dismiss(ID) }

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(c: Context, intent: Intent) = handle(intent)
    }

    fun start() {
        if (registered) return
        val sticky = ContextCompat.registerReceiver(
            context, receiver, IntentFilter(Intent.ACTION_BATTERY_CHANGED), ContextCompat.RECEIVER_NOT_EXPORTED
        )
        registered = true
        sticky?.let { handle(it, announce = false) } // seed state; don't flash a card on service start
    }

    fun stop() {
        if (registered) runCatching { context.unregisterReceiver(receiver) }
        registered = false
        handler.removeCallbacks(autoHide)
        AlertRepository.remove(ID)
    }

    private fun handle(i: Intent, announce: Boolean = true) {
        val level = i.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
        val scale = i.getIntExtra(BatteryManager.EXTRA_SCALE, 100).coerceAtLeast(1)
        val plugged = i.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0)
        val status = i.getIntExtra(BatteryManager.EXTRA_STATUS, BatteryManager.BATTERY_STATUS_UNKNOWN)
        if (level < 0) return
        if (seeded && level == lastLevel && plugged == lastPlugged && status == lastStatus) return

        val wasCharging = seeded && isCharging(lastPlugged, lastStatus)
        seeded = true
        lastLevel = level; lastPlugged = plugged; lastStatus = status

        val charging = isCharging(plugged, status)
        if (!charging || !SettingsStore.isEnabled(SupportedApps.FEATURE_CHARGING)) {
            handler.removeCallbacks(autoHide)
            AlertRepository.remove(ID) // also forgets a previous dismissal
            return
        }

        val pct = (level * 100 / scale).coerceIn(0, 100)
        val full = status == BatteryManager.BATTERY_STATUS_FULL || pct >= 100
        AlertRepository.upsert(
            LiveAlert(
                id = ID,
                kind = AlertKind.CHARGING,
                packageName = "android",
                appLabel = "Battery",
                title = if (full) "Fully charged" else "Charging",
                subtitle = when (plugged) {
                    BatteryManager.BATTERY_PLUGGED_WIRELESS -> "Wireless charging"
                    BatteryManager.BATTERY_PLUGGED_USB -> "Charging over USB"
                    BatteryManager.BATTERY_PLUGGED_AC -> "Charger connected"
                    else -> "Power connected"
                },
                progress = pct / 100f,
                batteryPercent = pct,
                staticText = "$pct%"
            )
        )
        if (announce && !wasCharging) {
            handler.removeCallbacks(autoHide)
            handler.postDelayed(autoHide, SHOW_MS)
        }
    }

    private fun isCharging(plugged: Int, status: Int) =
        plugged != 0 && (status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL)

    private companion object {
        const val ID = "sys:charging"
        const val SHOW_MS = 6_000L
    }
}
