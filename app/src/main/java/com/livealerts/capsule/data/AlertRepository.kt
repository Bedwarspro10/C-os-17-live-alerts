package com.livealerts.capsule.data

import android.media.session.MediaController
import android.media.session.PlaybackState
import android.os.SystemClock
import com.livealerts.capsule.model.AlertAction
import com.livealerts.capsule.model.AlertKind
import com.livealerts.capsule.model.LiveAlert
import com.livealerts.capsule.model.MediaAction
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.ConcurrentHashMap

/**
 * Single source of truth shared by the listener (producer) and the overlay (consumer).
 *
 * Every activity is an independent entry keyed by id. Dismissing one only hides that entry
 * ([dismiss]); it never touches the underlying notification or any other alert.
 */
object AlertRepository {
    private val order = compareByDescending<LiveAlert> { it.kind.priority }.thenByDescending { it.postedAt }

    /** Everything we know about, including cards the user swiped away. */
    private var store: List<LiveAlert> = emptyList()
    private var dismissed: Set<String> = emptySet()

    /** True when the stack was opened by an incoming call rather than by the user. */
    private var autoExpanded = false

    /** Visible alerts only (not dismissed), in priority order. */
    private val _alerts = MutableStateFlow<List<LiveAlert>>(emptyList())
    val alerts: StateFlow<List<LiveAlert>> = _alerts.asStateFlow()

    private val _selectedId = MutableStateFlow<String?>(null)
    val selectedId: StateFlow<String?> = _selectedId.asStateFlow()

    /** true = the stacked cards are open, false = compact capsule. */
    private val _expanded = MutableStateFlow(false)
    val expanded: StateFlow<Boolean> = _expanded.asStateFlow()

    private val controllers = ConcurrentHashMap<String, MediaController>()

    /** postedAt of an alert even if its card is dismissed, so ordering stays stable. */
    fun postedAtOf(id: String): Long? = store.firstOrNull { it.id == id }?.postedAt

    fun registerController(alertId: String, controller: MediaController) { controllers[alertId] = controller }
    fun unregisterController(alertId: String) { controllers.remove(alertId) }

    fun primaryIndex(list: List<LiveAlert> = _alerts.value, selected: String? = _selectedId.value): Int =
        list.indexOfFirst { it.id == selected }.takeIf { it >= 0 } ?: 0

    @Synchronized
    private fun publish() {
        val visible = store.filter { it.id !in dismissed }
        _alerts.value = visible
        val sel = _selectedId.value
        if (sel != null && visible.none { it.id == sel }) _selectedId.value = null
        if (visible.isEmpty()) {
            _expanded.value = false
            autoExpanded = false
        }
    }

    @Synchronized
    fun upsert(alert: LiveAlert) {
        val visibleBefore = _alerts.value
        val prev = store.firstOrNull { it.id == alert.id }
        val isNew = prev == null
        val currentPrimary = visibleBefore.getOrNull(primaryIndex(visibleBefore))

        store = (store.filterNot { it.id == alert.id } + alert).sortedWith(order)
        publish()

        if (alert.id in dismissed) return

        if (isNew && (currentPrimary == null || alert.kind.priority > currentPrimary.kind.priority)) {
            _selectedId.value = alert.id
        }
        // An incoming call needs attention: open the stack by itself.
        if (isNew && alert.kind == AlertKind.CALL && alert.incoming) {
            autoExpanded = true
            _expanded.value = true
        }
        // Call answered: fold back into the capsule (which now shows the call timer).
        if (prev?.incoming == true && !alert.incoming && autoExpanded) {
            autoExpanded = false
            _expanded.value = false
        }
    }

    /** Replace one alert in place (used by synthetic test actions). */
    @Synchronized
    fun update(id: String, transform: (LiveAlert) -> LiveAlert) {
        if (store.none { it.id == id }) return
        store = store.map { if (it.id == id) transform(it) else it }.sortedWith(order)
        publish()
    }

    @Synchronized
    fun remove(id: String) {
        val prev = store.firstOrNull { it.id == id }
        if (prev == null && id !in dismissed) return
        store = store.filterNot { it.id == id }
        dismissed = dismissed - id
        if (_selectedId.value == id) _selectedId.value = null
        publish()
        if (autoExpanded && prev?.incoming == true) {
            autoExpanded = false
            _expanded.value = false
        }
    }

    fun removeWhere(predicate: (LiveAlert) -> Boolean) {
        store.filter(predicate).forEach { remove(it.id) }
    }

    fun clearTests() = removeWhere { it.id.startsWith("test:") }

    /** Hide one card. Other alerts are untouched. It returns when the activity ends and starts again. */
    @Synchronized
    fun dismiss(id: String) {
        if (store.none { it.id == id }) return
        dismissed = dismissed + id
        publish()
    }

    fun setExpanded(value: Boolean) {
        autoExpanded = false
        _expanded.value = value && _alerts.value.isNotEmpty()
    }

    fun toggleExpanded() = setExpanded(!_expanded.value)

    fun cycle(direction: Int) {
        val list = _alerts.value
        if (list.size < 2) return
        val next = ((primaryIndex(list) + direction) % list.size + list.size) % list.size
        _selectedId.value = list[next].id
    }

    /** Real alerts fire the notification's PendingIntent; synthetic ones run their local lambda. */
    fun perform(action: AlertAction) {
        val pi = action.intent
        if (pi != null) runCatching { pi.send() } else action.local?.invoke()
    }

    /** Fires a session custom action (slot E4/E5) through the real MediaController. */
    fun mediaCustom(id: String, actionId: String) {
        controllers[id]?.transportControls?.sendCustomAction(actionId, null)
    }

    fun mediaAction(id: String, action: MediaAction, seekFraction: Float = 0f) {
        val controller = controllers[id]
        if (controller != null) {
            val t = controller.transportControls
            when (action) {
                MediaAction.PLAY_PAUSE ->
                    if (controller.playbackState?.state == PlaybackState.STATE_PLAYING) t.pause() else t.play()
                MediaAction.TOGGLE_LIKE -> {
                    val liked = _alerts.value.firstOrNull { it.id == id }?.media?.rating?.liked == true
                    t.setRating(android.media.Rating.newHeartRating(!liked))
                }
                MediaAction.NEXT -> t.skipToNext()
                MediaAction.PREVIOUS -> t.skipToPrevious()
                MediaAction.SEEK -> {
                    val dur = controller.metadata?.getLong(android.media.MediaMetadata.METADATA_KEY_DURATION) ?: 0L
                    if (dur > 0) t.seekTo((dur * seekFraction).toLong())
                }
            }
            return
        }
        // Test / synthetic alert: mutate locally.
        update(id) { alert ->
            val m = alert.media ?: return@update alert
            val now = SystemClock.elapsedRealtime()
            val pos = m.currentPositionMs(now)
            val next = when (action) {
                MediaAction.PLAY_PAUSE -> m.copy(isPlaying = !m.isPlaying, positionMs = pos, updateElapsedMs = now)
                MediaAction.SEEK -> m.copy(positionMs = (m.durationMs * seekFraction).toLong(), updateElapsedMs = now)
                MediaAction.TOGGLE_LIKE -> m.copy(rating = m.rating?.let { it.copy(liked = !it.liked) })
                else -> m.copy(positionMs = 0L, updateElapsedMs = now)
            }
            alert.copy(media = next)
        }
    }
}
