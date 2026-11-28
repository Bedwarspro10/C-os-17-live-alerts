package com.livealerts.capsule.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.content.res.Configuration
import android.hardware.display.DisplayManager
import android.os.IBinder
import android.view.Display
import android.view.WindowManager
import com.livealerts.capsule.R
import com.livealerts.capsule.data.SettingsStore
import com.livealerts.capsule.util.Permissions
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

class LiveAlertsOverlayService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var host: CapsuleWindowHost? = null
    private val charging by lazy { ChargingMonitor(applicationContext) }
    private var lastMode: Mode? = null

    private enum class Mode { ACCESSIBILITY, APP_OVERLAY, NONE }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        SettingsStore.init(this)
        startAsForeground()
        charging.start()

        scope.launch {
            combine(
                AccessibilityBridge.service,
                SettingsStore.state.map { it.lockscreen }.distinctUntilChanged()
            ) { acc, lock -> if (acc != null && lock) acc else null }
                .distinctUntilChanged()
                .collect { rebuild() }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        rebuild(force = host == null) // permission may have been granted since last start
        return START_STICKY
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        host?.refreshCutout()
    }

    override fun onDestroy() {
        charging.stop()
        host?.detach(); host = null
        scope.cancel()
        super.onDestroy()
    }

    private fun rebuild(force: Boolean = false) {
        val acc = AccessibilityBridge.service.value
        val useAcc = acc != null && SettingsStore.state.value.lockscreen
        val mode = when {
            useAcc -> Mode.ACCESSIBILITY
            Permissions.hasOverlay(this) -> Mode.APP_OVERLAY
            else -> Mode.NONE
        }
        if (!force && mode == lastMode && host != null) return
        host?.detach(); host = null
        lastMode = mode
        host = when (mode) {
            Mode.ACCESSIBILITY -> CapsuleWindowHost(acc!!, WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY)
            Mode.APP_OVERLAY -> {
                val display = getSystemService(DisplayManager::class.java).getDisplay(Display.DEFAULT_DISPLAY)
                val wctx = createDisplayContext(display)
                    .createWindowContext(WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY, null)
                CapsuleWindowHost(wctx, WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY)
            }
            Mode.NONE -> null
        }
        host?.attach()
    }

    private fun startAsForeground() {
        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL, getString(R.string.fgs_channel_name), NotificationManager.IMPORTANCE_MIN)
        )
        val n = Notification.Builder(this, CHANNEL)
            .setSmallIcon(R.drawable.ic_stat_capsule)
            .setContentTitle(getString(R.string.fgs_title))
            .setOngoing(true)
            .build()
        // May be refused when we were only bound from the background; the bound service still works.
        runCatching { startForeground(NOTIF_ID, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE) }
    }

    private companion object {
        const val CHANNEL = "capsule_service"
        const val NOTIF_ID = 4101
    }
}
