package com.livealerts.capsule.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
    Box(modifier = modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        AndroidView(
            modifier = Modifier.widthIn(max = 328.dp).fillMaxWidth(),
            factory = { context -> SeedlingMediaCardView(context) },
            update = { view -> view.bind(alert, position, blurActive, h, expanded = expanded) }
        )
    }
}
