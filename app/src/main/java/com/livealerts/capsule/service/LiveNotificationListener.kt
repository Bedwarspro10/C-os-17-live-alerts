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
import com.livealerts.capsule.data.MediaPolicy
import com.livealerts.capsule.data.SupportedApps
import com.livealerts.capsule.model.AlertKind
import com.livealerts.capsule.model.LiveAlert
import com.livealerts.capsule.model.MediaCustomAction
import com.livealerts.capsule.model.MediaInfo
import com.livealerts.capsule.model.MediaRating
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

    /** Last time each session was seen active – gates the paused card and drives its 5-minute timeout. */
    private val lastActiveAt = HashMap<String, Long>()
    private val wasActive = HashSet<String>()
    private val pausedTimeouts = HashMap<String, Runnable>()
    private val capsuleTimeouts = HashMap<String, Runnable>()

    // MediaController.getMetadata() unparcels a fresh Bitmap every call, so without this every playback
    // state change looked like new artwork downstream (light pulse + colour animation + image reload).
    private val artCache = HashMap<String, Bitmap>()
    private val iconCache = HashMap<String, Bitmap>()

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
        pausedTimeouts.values.forEach(handler::removeCallbacks); pausedTimeouts.clear()
        capsuleTimeouts.values.forEach(handler::removeCallbacks); capsuleTimeouts.clear()
        lastActiveAt.clear(); wasActive.clear()
        artCache.clear(); iconCache.clear()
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
    //
    // Public-API counterpart of OplusMediaSeedlingController -> MediaSeedling -> MediaLiveAlertController:
    // sessions come from MediaSessionManager (needs this listener's notification access); the alert is
    // created for an ACTIVE (playing / connecting) session and kept while paused for PAUSED_TIMEOUT_MS.

    private fun mediaId(pkg: String) = "m:$pkg"

    private fun mediaAllowed(pkg: String): Boolean =
        !MediaPolicy.isExcluded(this, pkg) &&
            if (pkg in SupportedApps.knownMedia) SettingsStore.isEnabled(pkg) else SettingsStore.state.value.otherMedia

    private fun syncSessions(list: List<MediaController>) {
        val live = list.filter { mediaAllowed(it.packageName) }.associateBy { it.packageName }

        (callbacks.keys - live.keys).toList().forEach { pkg -> dropSession(pkg) }

        live.forEach { (pkg, controller) ->
            val existing = callbacks[pkg]
            if (existing == null || existing.first.sessionToken != controller.sessionToken) {
                existing?.let { (c, cb) -> runCatching { c.unregisterCallback(cb) } }
                val cb = object : MediaController.Callback() {
                    override fun onMetadataChanged(metadata: MediaMetadata?) = refresh(controller)
                    override fun onPlaybackStateChanged(state: PlaybackState?) = refresh(controller)
                    override fun onSessionDestroyed() = dropSession(pkg)
                }
                controller.registerCallback(cb, handler)
                callbacks[pkg] = controller to cb
            }
            refresh(controller)
        }
    }

    private fun dropSession(pkg: String) {
        callbacks.remove(pkg)?.let { (c, cb) -> runCatching { c.unregisterCallback(cb) } }
        clearTimers(pkg)
        lastActiveAt.remove(pkg); wasActive.remove(pkg)
        artCache.remove(pkg)
        AlertRepository.unregisterController(mediaId(pkg))
        AlertRepository.remove(mediaId(pkg))
    }

    /** Returns the previously published Bitmap when [fresh] has identical content, so identity stays stable. */
    private fun stableArt(pkg: String, fresh: Bitmap?): Bitmap? {
        if (fresh == null) { artCache.remove(pkg); return null }
        val cached = artCache[pkg]
        if (cached != null) {
            if (cached === fresh) return cached
            val same = runCatching {
                !cached.isRecycled && !fresh.isRecycled &&
                    cached.width == fresh.width && cached.height == fresh.height && cached.sameAs(fresh)
            }.getOrDefault(false)
            if (same) return cached
        }
        artCache[pkg] = fresh
        return fresh
    }

    private fun stableIcon(pkg: String): Bitmap? =
        iconCache[pkg] ?: AppInfo.icon(pkg)?.also { iconCache[pkg] = it }

    private fun clearTimers(pkg: String) {
        pausedTimeouts.remove(pkg)?.let(handler::removeCallbacks)
        capsuleTimeouts.remove(pkg)?.let(handler::removeCallbacks)
    }

    private fun loadCustomActions(c: MediaController, ps: PlaybackState?): List<MediaCustomAction> {
        val actions = ps?.customActions.orEmpty().take(2)
        if (actions.isEmpty()) return emptyList()
        val res = runCatching { packageManager.getResourcesForApplication(c.packageName) }.getOrNull()
        return actions.map { a ->
            val icon = runCatching {
                res?.getDrawable(a.icon, null)?.let { d -> androidx.core.graphics.drawable.toBitmap(d, 72, 72) }
            }.getOrNull()
            MediaCustomAction(a.action, a.name?.toString().orEmpty(), icon)
        }
    }

    private fun refresh(c: MediaController) {
        val pkg = c.packageName
        val id = mediaId(pkg)
        val md = c.metadata
        val ps = c.playbackState
        val state = ps?.state ?: PlaybackState.STATE_NONE
        val title = md?.getString(MediaMetadata.METADATA_KEY_TITLE)
            ?: md?.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE)

        if (md == null || title.isNullOrBlank() || MediaPolicy.isDead(state)) {
            clearTimers(pkg); wasActive.remove(pkg)
            AlertRepository.unregisterController(id)
            AlertRepository.remove(id)
            return
        }

        val active = MediaPolicy.isActive(state)
        val now = System.currentTimeMillis()
        if (active) lastActiveAt[pkg] = now

        // Policy: never auto-show a session that has not been playing; a paused one stays for 5 min.
        if (!active && lastActiveAt[pkg] == null) {
            AlertRepository.unregisterController(id); AlertRepository.remove(id)
            return
        }

        val startedPlaying = active && wasActive.add(pkg)   // inactive -> active edge
        if (!active) wasActive.remove(pkg)

        if (active) {
            pausedTimeouts.remove(pkg)?.let(handler::removeCallbacks)
        } else if (pausedTimeouts[pkg] == null) {
            val r = Runnable {
                pausedTimeouts.remove(pkg)
                lastActiveAt.remove(pkg)
                AlertRepository.unregisterController(id); AlertRepository.remove(id)
            }
            pausedTimeouts[pkg] = r
            handler.postDelayed(r, MediaPolicy.PAUSED_TIMEOUT_MS)
        }

        val artist = md.getString(MediaMetadata.METADATA_KEY_ARTIST)
            ?: md.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST)
            ?: md.getString(MediaMetadata.METADATA_KEY_DISPLAY_SUBTITLE).orEmpty()
        val art: Bitmap? = stableArt(
            pkg,
            md.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
                ?: md.getBitmap(MediaMetadata.METADATA_KEY_ART)
                ?: md.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON)
        )

        val actions = ps?.actions ?: 0L
        val duration = md.getLong(MediaMetadata.METADATA_KEY_DURATION).coerceAtLeast(0L)
        val rating = if (actions and PlaybackState.ACTION_SET_RATING != 0L && c.ratingType == android.media.Rating.RATING_HEART) {
            MediaRating(liked = md.getRating(MediaMetadata.METADATA_KEY_USER_RATING)?.hasHeart() == true)
        } else null

        val info = MediaInfo(
            isPlaying = state == PlaybackState.STATE_PLAYING || state == PlaybackState.STATE_BUFFERING,
            positionMs = ps?.position?.coerceAtLeast(0L) ?: 0L,
            durationMs = duration,
            speed = ps?.playbackSpeed?.takeIf { it > 0f } ?: 1f,
            updateElapsedMs = ps?.lastPositionUpdateTime?.takeIf { it > 0 } ?: android.os.SystemClock.elapsedRealtime(),
            state = state,
            seekEnabled = duration > 0 && actions and PlaybackState.ACTION_SEEK_TO != 0L,
            canPrev = actions and PlaybackState.ACTION_SKIP_TO_PREVIOUS != 0L,
            canNext = actions and PlaybackState.ACTION_SKIP_TO_NEXT != 0L,
            customActions = loadCustomActions(c, ps),
            rating = rating
        )

        val previous = AlertRepository.postedAtOf(id)
        AlertRepository.registerController(id, c)
        AlertRepository.upsert(
            LiveAlert(
                id = id,
                kind = AlertKind.MEDIA,
                packageName = pkg,
                appLabel = AppInfo.label(pkg),
                title = title,
                subtitle = artist,
                appIcon = stableIcon(pkg),
                art = art,
                media = info,
                contentIntent = c.sessionActivity,
                // newest player to start playing sorts first (OplusSeedlingMediaDataCombineLatest orders playing first)
                postedAt = if (startedPlaying || previous == null) now else previous,
                capsuleVisible = true
            )
        )

        // Optional OEM behaviour: the capsule is released 5000 ms after a player (re)starts.
        if (startedPlaying) {
            capsuleTimeouts.remove(pkg)?.let(handler::removeCallbacks)
            if (SettingsStore.state.value.mediaCapsuleTimeout) {
                val r = Runnable {
                    capsuleTimeouts.remove(pkg)
                    AlertRepository.update(id) { it.copy(capsuleVisible = false) }
                }
                capsuleTimeouts[pkg] = r
                handler.postDelayed(r, MediaPolicy.CAPSULE_TIMEOUT_MS)
            }
        }
    }
}
