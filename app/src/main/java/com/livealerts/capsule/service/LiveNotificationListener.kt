package com.livealerts.capsule.service

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.graphics.Bitmap
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.livealerts.capsule.data.AlertRepository
import com.livealerts.capsule.data.SettingsStore
import com.livealerts.capsule.data.SupportedApps
import com.livealerts.capsule.model.AlertKind
import com.livealerts.capsule.model.LiveAlert
import com.livealerts.capsule.model.MediaInfo
import com.livealerts.capsule.parser.NotificationRouter
import com.livealerts.capsule.util.AppInfo
import com.livealerts.capsule.util.OverlayStarter
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

class LiveNotificationListener : NotificationListenerService() {

    private val handler = Handler(Looper.getMainLooper())
    private var scope: CoroutineScope? = null
    private lateinit var sessions: MediaSessionManager
    private val component by lazy { ComponentName(this, LiveNotificationListener::class.java) }

    private val callbacks = HashMap<String, Pair<MediaController, MediaController.Callback>>()
    private var sessionListenerRegistered = false

    private val keepAlive = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, service: IBinder?) = Unit
        override fun onServiceDisconnected(name: ComponentName?) = Unit
    }

    private val sessionsListener = MediaSessionManager.OnActiveSessionsChangedListener { list ->
        syncSessions(list.orEmpty())
    }

    override fun onListenerConnected() {
        super.onListenerConnected()
        sessions = getSystemService(MediaSessionManager::class.java)
        ensureOverlayService()

        runCatching {
            sessions.addOnActiveSessionsChangedListener(sessionsListener, component, handler)
            sessionListenerRegistered = true
        }

        val s = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
        scope = s
        // Re-evaluate everything whenever the per-app toggles change.
        s.launch {
            SettingsStore.state
                .map { Triple(it.disabledKeys, it.otherMedia, it.enabled) }
                .distinctUntilChanged()
                .collect { resyncAll() }
        }
    }

    override fun onListenerDisconnected() {
        teardown()
        super.onListenerDisconnected()
    }

    override fun onDestroy() {
        teardown()
        super.onDestroy()
    }

    private fun teardown() {
        scope?.cancel(); scope = null
        if (sessionListenerRegistered) {
            runCatching { sessions.removeOnActiveSessionsChangedListener(sessionsListener) }
            sessionListenerRegistered = false
        }
        callbacks.values.forEach { (c, cb) -> runCatching { c.unregisterCallback(cb) } }
        callbacks.clear()
        AlertRepository.removeWhere { !it.id.startsWith("test:") }
        runCatching { unbindService(keepAlive) }
    }

    private fun ensureOverlayService() {
        OverlayStarter.start(this)
        // Fallback: if a background FGS start is refused, a bound service still keeps the overlay alive
        // (this process is already pinned by the system's NotificationListener binding).
        runCatching {
            bindService(Intent(this, LiveAlertsOverlayService::class.java), keepAlive, Context.BIND_AUTO_CREATE)
        }
    }

    // ------------------------------------------------------------------ notifications

    override fun onNotificationPosted(sbn: StatusBarNotification) = handle(sbn)

    override fun onNotificationRemoved(sbn: StatusBarNotification) {
        AlertRepository.remove(NotificationRouter.idOf(sbn))
    }

    private fun handle(sbn: StatusBarNotification) {
        val id = NotificationRouter.idOf(sbn)
        val alert = runCatching { NotificationRouter.parse(this, sbn) }.getOrNull()
        if (alert == null) AlertRepository.remove(id) else AlertRepository.upsert(alert)
    }

    private fun resyncAll() {
        runCatching { activeNotifications }.getOrNull().orEmpty().forEach { handle(it) }
        runCatching { syncSessions(sessions.getActiveSessions(component)) }
    }

    // ------------------------------------------------------------------ media sessions

    private fun mediaId(pkg: String) = "m:$pkg"

    private fun mediaAllowed(pkg: String): Boolean =
        if (pkg in SupportedApps.knownMedia) SettingsStore.isEnabled(pkg) else SettingsStore.state.value.otherMedia

    private fun syncSessions(list: List<MediaController>) {
        val live = list.filter { mediaAllowed(it.packageName) }.associateBy { it.packageName }

        // Drop sessions that disappeared.
        (callbacks.keys - live.keys).toList().forEach { pkg ->
            callbacks.remove(pkg)?.let { (c, cb) -> runCatching { c.unregisterCallback(cb) } }
            AlertRepository.unregisterController(mediaId(pkg))
            AlertRepository.remove(mediaId(pkg))
        }
        // Register new ones.
        live.forEach { (pkg, controller) ->
            val existing = callbacks[pkg]
            if (existing == null || existing.first.sessionToken != controller.sessionToken) {
                existing?.let { (c, cb) -> runCatching { c.unregisterCallback(cb) } }
                val cb = object : MediaController.Callback() {
                    override fun onMetadataChanged(metadata: MediaMetadata?) = refresh(controller)
                    override fun onPlaybackStateChanged(state: PlaybackState?) = refresh(controller)
                    override fun onSessionDestroyed() {
                        AlertRepository.unregisterController(mediaId(pkg))
                        AlertRepository.remove(mediaId(pkg))
                    }
                }
                controller.registerCallback(cb, handler)
                callbacks[pkg] = controller to cb
            }
            refresh(controller)
        }
    }

    private fun refresh(c: MediaController) {
        val pkg = c.packageName
        val id = mediaId(pkg)
        val md = c.metadata
        if (md == null) {
            AlertRepository.unregisterController(id)
            AlertRepository.remove(id)
            return
        }
        val ps = c.playbackState
        val title = md.getString(MediaMetadata.METADATA_KEY_TITLE)
            ?: md.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE)
        val state = ps?.state ?: PlaybackState.STATE_NONE
        val dead = state == PlaybackState.STATE_NONE || state == PlaybackState.STATE_STOPPED ||
            state == PlaybackState.STATE_ERROR

        if (title.isNullOrBlank() || dead) {
            AlertRepository.unregisterController(id)
            AlertRepository.remove(id)
            return
        }
        val artist = md.getString(MediaMetadata.METADATA_KEY_ARTIST)
            ?: md.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST)
            ?: md.getString(MediaMetadata.METADATA_KEY_DISPLAY_SUBTITLE).orEmpty()
        val art: Bitmap? = md.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
            ?: md.getBitmap(MediaMetadata.METADATA_KEY_ART)
            ?: md.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON)

        val playing = state == PlaybackState.STATE_PLAYING || state == PlaybackState.STATE_BUFFERING
        val info = MediaInfo(
            isPlaying = playing,
            positionMs = ps?.position?.coerceAtLeast(0L) ?: 0L,
            durationMs = md.getLong(MediaMetadata.METADATA_KEY_DURATION).coerceAtLeast(0L),
            speed = ps?.playbackSpeed?.takeIf { it > 0f } ?: 1f,
            updateElapsedMs = ps?.lastPositionUpdateTime?.takeIf { it > 0 } ?: android.os.SystemClock.elapsedRealtime()
        )
        AlertRepository.registerController(id, c)
        AlertRepository.upsert(
            LiveAlert(
                id = id,
                kind = AlertKind.MEDIA,
                packageName = pkg,
                appLabel = AppInfo.label(pkg),
                title = title,
                subtitle = artist,
                appIcon = AppInfo.icon(pkg),
                art = art,
                media = info,
                contentIntent = c.sessionActivity,
                postedAt = AlertRepository.postedAtOf(id) ?: System.currentTimeMillis()
            )
        )
    }
}
