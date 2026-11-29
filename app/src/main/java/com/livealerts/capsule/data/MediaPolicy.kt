package com.livealerts.capsule.data

import android.content.Context
import android.media.session.PlaybackState
import android.util.Xml
import com.livealerts.capsule.R
import org.xmlpull.v1.XmlPullParser

/**
 * Music Live Alert policy, taken from the ColorOS 17 SystemUI dump (see SOURCE_MAP.md):
 *  - [excluded]: `<excludeList>` of res/raw/oplus_media_controller_config.xml (a verbatim copy of
 *    assets/app_systemui_oplus_media_controller_config.xml) – sessions from these packages never get a music alert.
 *  - [CAPSULE_TIMEOUT_MS] = 5000: `Handler.postDelayed(statusBarTimeoutRunnable, 5000)` in
 *    MediaLiveAlertController.sendLiveAlertData (VERIFIED constant).
 *  - [PAUSED_TIMEOUT_MS] = 300000: `MediaTimeoutListenerKt.PAUSED_MEDIA_TIMEOUT` default (classes2.dex <clinit>, VERIFIED).
 *  - Active = PLAYING, or connecting (BUFFERING/CONNECTING) like `SeedlingMediaData.isPlayState/isConnectingState`.
 */
object MediaPolicy {
    const val CAPSULE_TIMEOUT_MS = 5_000L
    const val PAUSED_TIMEOUT_MS = 300_000L

    @Volatile private var excluded: Set<String>? = null

    fun excluded(ctx: Context): Set<String> = excluded ?: synchronized(this) {
        excluded ?: load(ctx).also { excluded = it }
    }

    fun isExcluded(ctx: Context, pkg: String) = pkg in excluded(ctx)

    private fun load(ctx: Context): Set<String> = runCatching {
        val out = HashSet<String>()
        ctx.resources.openRawResource(R.raw.oplus_media_controller_config).use { input ->
            val p = Xml.newPullParser()
            p.setInput(input, "UTF-8")
            var inExclude = false
            var ev = p.eventType
            while (ev != XmlPullParser.END_DOCUMENT) {
                when (ev) {
                    XmlPullParser.START_TAG -> when (p.name) {
                        "excludeList" -> inExclude = true
                        "packageName" -> if (inExclude) p.getAttributeValue(null, "name")?.let(out::add)
                    }
                    XmlPullParser.END_TAG -> if (p.name == "excludeList") inExclude = false
                }
                ev = p.next()
            }
        }
        out
    }.getOrDefault(emptySet())

    fun isPlaying(state: Int) = state == PlaybackState.STATE_PLAYING
    fun isConnecting(state: Int) =
        state == PlaybackState.STATE_BUFFERING || state == PlaybackState.STATE_CONNECTING
    fun isActive(state: Int) = isPlaying(state) || isConnecting(state)
    fun isDead(state: Int) =
        state == PlaybackState.STATE_NONE || state == PlaybackState.STATE_STOPPED || state == PlaybackState.STATE_ERROR
}
