package com.livealerts.capsule.ui

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import com.livealerts.capsule.model.LiveAlert

/**
 * Hosts the adapted ColorOS Seedling MediaPlayerSection as a native Android View.
 * The source section's OEM-only widgets are replaced at the Android host boundary;
 * the same app MediaSession model drives both this card and the compact capsule.
 */
@Composable
fun SeedlingMusicCard(
    alert: LiveAlert,
    blurActive: Boolean,
    h: CardHandlers,
    expanded: Boolean = true,
    modifier: Modifier = Modifier
) {
    val media = alert.media ?: return
    val position by rememberMediaPosition(media)

    AndroidView(
        modifier = modifier.fillMaxWidth(),
        factory = { context -> SeedlingMediaCardView(context) },
        update = { view -> view.bind(alert, position, blurActive, h, expanded) }
    )
}
