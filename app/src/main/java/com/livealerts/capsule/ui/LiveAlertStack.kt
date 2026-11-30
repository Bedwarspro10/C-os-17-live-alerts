package com.livealerts.capsule.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.livealerts.capsule.model.LiveAlert
import kotlinx.coroutines.launch
import kotlin.math.abs

/**
 * The ColorOS-style stack: every visible alert is its own card, arranged vertically.
 *
 * - Each card has its own state; swiping one sideways only dismisses that card.
 * - Swipe up on any card folds the whole stack back into the capsule.
 * - Cards slide/fade in and out and neighbours re-flow with springs (LazyColumn item animations).
 */
@Composable
fun LiveAlertStack(
    alerts: List<LiveAlert>,
    visible: Boolean,
    blurActive: Boolean,
    width: Dp,
    handlers: CardHandlers,
    onCollapse: () -> Unit,
    onDismiss: (String) -> Unit,
    onOpen: (LiveAlert) -> Unit
) {
    AnimatedVisibility(
        visible = visible && alerts.isNotEmpty(),
        enter = fadeIn(CapsuleSpec.effects()) +
            scaleIn(CapsuleSpec.spatial(), initialScale = 0.82f, transformOrigin = TransformOrigin(0.5f, 0f)),
        // Keep the overlay alive for the Seedling card's source-derived 400ms collapse morph.
        // The individual music card handles its own scale/translation back to the cutout.
        exit = fadeOut(tween(durationMillis = 400)) +
            scaleOut(tween(durationMillis = 400), targetScale = 0.9f, transformOrigin = TransformOrigin(0.5f, 0f))
    ) {
        val shown = alerts.take(CapsuleSpec.MaxStackCards)
        LazyColumn(
            modifier = Modifier.width(width),
            contentPadding = PaddingValues(
                horizontal = CapsuleSpec.StackSideInset,
                vertical = CapsuleSpec.StackTopInset
            ),
            verticalArrangement = Arrangement.spacedBy(CapsuleSpec.CardGap),
            userScrollEnabled = false
        ) {
            items(shown, key = { it.id }) { alert ->
                SwipeableCard(
                    onDismiss = { onDismiss(alert.id) },
                    onCollapse = onCollapse,
                    onTap = { onOpen(alert) },
                    modifier = Modifier.animateItem(
                        fadeInSpec = CapsuleSpec.effects(),
                        placementSpec = CapsuleSpec.spatial<IntOffset>(),
                        fadeOutSpec = CapsuleSpec.effectsFast()
                    )
                ) {
                    AlertCard(alert, blurActive, handlers, expanded = visible)
                }
            }
        }
    }
}

@Composable
private fun SwipeableCard(
    onDismiss: () -> Unit,
    onCollapse: () -> Unit,
    onTap: () -> Unit,
    modifier: Modifier,
    content: @Composable () -> Unit
) {
    val scope = rememberCoroutineScope()
    val offsetX = remember { Animatable(0f) }
    var widthPx by remember { mutableFloatStateOf(1f) }
    var pressed by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(if (pressed) 0.975f else 1f, CapsuleSpec.spatialFast(), label = "cardPress")
    val upPx = with(LocalDensity.current) { 36.dp.toPx() }
    val dismiss by rememberUpdatedState(onDismiss)
    val collapse by rememberUpdatedState(onCollapse)
    val tap by rememberUpdatedState(onTap)

    Box(
        modifier
            .onSizeChanged { widthPx = it.width.toFloat().coerceAtLeast(1f) }
            .graphicsLayer {
                translationX = offsetX.value
                alpha = (1f - abs(offsetX.value) / (widthPx * 0.85f)).coerceIn(0f, 1f)
                scaleX = scale
                scaleY = scale
            }
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = { pressed = true; tryAwaitRelease(); pressed = false },
                    onTap = { tap() }
                )
            }
            .pointerInput(Unit) {
                var totalY = 0f
                detectDragGestures(
                    onDragStart = { totalY = 0f },
                    onDragEnd = {
                        scope.launch {
                            val x = offsetX.value
                            when {
                                abs(x) > widthPx * 0.35f -> {
                                    offsetX.animateTo(if (x > 0) widthPx else -widthPx, CapsuleSpec.effectsFast())
                                    dismiss()
                                }
                                totalY < -upPx && abs(x) < widthPx * 0.15f -> {
                                    offsetX.animateTo(0f, CapsuleSpec.spatial())
                                    collapse()
                                }
                                else -> offsetX.animateTo(0f, CapsuleSpec.spatial())
                            }
                        }
                    },
                    onDragCancel = { scope.launch { offsetX.animateTo(0f, CapsuleSpec.spatial()) } }
                ) { change, drag ->
                    change.consume()
                    totalY += drag.y
                    scope.launch { offsetX.snapTo(offsetX.value + drag.x) }
                }
            }
    ) { content() }
}
