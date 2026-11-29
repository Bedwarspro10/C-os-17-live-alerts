package com.livealerts.capsule.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import com.livealerts.capsule.model.AlertAction
import com.livealerts.capsule.model.AlertKind
import com.livealerts.capsule.model.LiveAlert
import com.livealerts.capsule.model.MediaAction

/**
 * The only rendered alert in this build is the ColorOS Seedling Music Live Alert.
 * This adapter keeps the pre-existing overlay/controller boundary while routing
 * all media actions to the app's shared MediaSession state.
 */
@Immutable
class CardHandlers(
    val onAction: (AlertAction) -> Unit,
    val onMedia: (String, MediaAction, Float) -> Unit,
    val onOutput: (LiveAlert) -> Unit,
    val onMediaCustom: (String, String) -> Unit = { _, _ -> },
    val outputAvailable: Boolean = false,
    val capsuleCenterXOnScreen: Float = Float.NaN,
    val capsuleCenterYOnScreen: Float = Float.NaN
)

@Composable
fun AlertCard(
    alert: LiveAlert,
    blurActive: Boolean,
    handlers: CardHandlers,
    expanded: Boolean,
    modifier: Modifier = Modifier
) {
    if (alert.kind == AlertKind.MEDIA && alert.media != null) {
        SeedlingMusicCard(alert, blurActive, handlers, expanded, modifier)
    }
}
