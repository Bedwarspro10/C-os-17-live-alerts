package com.livealerts.capsule.parser

import android.app.Notification
import android.app.Person
import android.content.Context
import android.graphics.Bitmap
import android.os.Build
import android.service.notification.StatusBarNotification
import androidx.core.graphics.drawable.toBitmap
import com.livealerts.capsule.model.AlertAction
import com.livealerts.capsule.model.Chrono

/** Pre-extracted view of a notification so parsers stay small. */
class NotifData(val ctx: Context, val sbn: StatusBarNotification) {
    val n: Notification = sbn.notification
    private val e = n.extras

    val title: String = e.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
    val text: String = (e.getCharSequence(Notification.EXTRA_BIG_TEXT) ?: e.getCharSequence(Notification.EXTRA_TEXT))
        ?.toString().orEmpty()
    val sub: String = e.getCharSequence(Notification.EXTRA_SUB_TEXT)?.toString().orEmpty()
    val all: String = "$title $text $sub".lowercase()

    private val progressMax = e.getInt(Notification.EXTRA_PROGRESS_MAX, 0)
    private val progressRaw = e.getInt(Notification.EXTRA_PROGRESS, 0)
    val indeterminate: Boolean = e.getBoolean(Notification.EXTRA_PROGRESS_INDETERMINATE, false)
    val progress: Float? =
        if (progressMax > 0 && !indeterminate) (progressRaw / progressMax.toFloat()).coerceIn(0f, 1f) else null

    val ongoing: Boolean = n.flags and Notification.FLAG_ONGOING_EVENT != 0
    val category: String? = n.category
    val template: String = e.getString(Notification.EXTRA_TEMPLATE).orEmpty()
    val channelId: String = n.channelId.orEmpty()

    val isMediaStyle: Boolean =
        template.endsWith("MediaStyle") || e.containsKey("android.mediaSession")
    val isProgressStyle: Boolean = template.endsWith("ProgressStyle")

    /** android.callType: 1 incoming, 2 ongoing, 3 screening (CallStyle). */
    val callType: Int = e.getInt("android.callType", 0)

    val chrono: Chrono? =
        if (e.getBoolean(Notification.EXTRA_SHOW_CHRONOMETER, false))
            Chrono(n.`when`, e.getBoolean(Notification.EXTRA_CHRONOMETER_COUNT_DOWN, false))
        else null

    /** Real notification actions, roles classified from their labels. Never invented. */
    val actions: List<AlertAction> = n.actions.orEmpty().take(5).map {
        AlertAction(it.title?.toString().orEmpty(), it.actionIntent)
    }

    /** Caller photo (CallStyle person icon, else the large icon). Decoded lazily; only calls need it. */
    val callerBitmap: Bitmap? by lazy {
        runCatching {
            val person: Person? = if (Build.VERSION.SDK_INT >= 33) {
                e.getParcelable(Notification.EXTRA_CALL_PERSON, Person::class.java)
            } else {
                @Suppress("DEPRECATION")
                e.getParcelable<Person>(Notification.EXTRA_CALL_PERSON)
            }
            val icon = person?.icon ?: n.getLargeIcon()
            icon?.loadDrawable(ctx)?.toBitmap(160, 160)
        }.getOrNull()
    }
}
