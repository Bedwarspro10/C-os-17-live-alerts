package com.livealerts.capsule.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.livealerts.capsule.model.LiveAlert

/** Expanded media card. The 328dp cap comes from MediaControl.upk's designWidth. */
@Composable
fun SeedlingMusicCard(
    alert: LiveAlert,
    blurActive: Boolean,
    h: CardHandlers,
    modifier: Modifier = Modifier,
    expanded: Boolean = true
) {
    val media = alert.media ?: return
    val position by rememberMediaPosition(media)
    var cardView by remember { mutableStateOf<SeedlingMediaCardView?>(null) }

    Box(modifier = modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        AndroidView(
            modifier = Modifier
                .widthIn(max = 328.dp)
                .fillMaxWidth()
                // Observes every pointer event in the Initial pass and NEVER consumes: buttons, the seek bar, tap to
                // open and swipe up to fold all behave as before. Driving the light from here guarantees it always
                // sees the finger lift (or the gesture get cancelled), so the glow can no longer stay stuck, and it
                // follows the finger while it glides.
                .pointerInput(Unit) {
                    val slop = viewConfiguration.touchSlop
                    awaitPointerEventScope {
                        var down: Offset? = null
                        var moved = false
                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            val view = cardView
                            val c = event.changes.firstOrNull() ?: continue
                            val pos = c.position
                            val stillDown = event.changes.any { it.pressed }
                            if (view == null) continue
                            if (stillDown) {
                                if (down == null) { down = pos; moved = false }
                                else if (!moved && (pos - down!!).getDistance() > slop) moved = true
                                view.lightTouch(pos.x, pos.y)
                            } else {
                                // Up, or the gesture was cancelled: always release the light.
                                val wasTap = down != null && !moved
                                view.lightRelease(pos.x, pos.y, tap = wasTap)
                                down = null
                                moved = false
                            }
                        }
                    }
                },
            factory = { context -> SeedlingMediaCardView(context).also { cardView = it } },
            update = { view -> view.bind(alert, position, blurActive, h, expanded = expanded) },
            onRelease = { cardView = null }
        )
    }
}
