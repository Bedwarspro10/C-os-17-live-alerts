package com.livealerts.capsule.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.livealerts.capsule.model.AlertKind
import com.livealerts.capsule.model.LiveAlert
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.tanh

/**
 * The ColorOS-style stack: every visible alert is its own card, arranged vertically.
 *
 * - Each card has its own state; swiping one sideways only nudges it against a soft barrier (no dismiss).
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
    onOpen: (LiveAlert) -> Unit,
    /**
     * Fixed width of the overlay window (the widest card + its side margin). The window never changes width, so
     * a media-only stack (narrower cards) does not resize it; [width] is the width of the cards themselves,
     * centred inside it.
     */
    windowWidth: Dp = width
) {
    val show = visible && alerts.isNotEmpty()
    val collapseOnOutsideTap by rememberUpdatedState(onCollapse)

    // Keep the stack composed while the Seedling card plays its own 400 ms collapse morph.
    // (This used to be AnimatedVisibility with fade + scale on top of the card's own scale/translate/fade.
    // Two transforms fighting over one view is what produced the ghosting and the double capsule.)
    var retained by remember { mutableStateOf(show) }
    LaunchedEffect(show) {
        if (show) retained = true else {
            delay(SeedlingCollapseMs)
            retained = false
        }
    }
    if (!show && !retained) return

    // Enter/exit for every card EXCEPT the Seedling media card, which animates itself.
    var entered by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { entered = true }
    val present by animateFloatAsState(
        targetValue = if (show && entered) 1f else 0f,
        animationSpec = if (show) CapsuleSpec.effects() else tween(durationMillis = 400),
        label = "stackAlpha"
    )
    val grow by animateFloatAsState(
        targetValue = if (show && entered) 1f else 0f,
        animationSpec = if (show) CapsuleSpec.spatial() else tween(durationMillis = 400),
        label = "stackScale"
    )

    val shown = alerts.take(CapsuleSpec.MaxStackCards)
    // The window is wider than a lone media card. Taps on the empty gutters and between cards land here (cards
    // consume their own taps first), so they fold the stack back into the capsule just like a tap outside the window.
    Box(
        modifier = Modifier
            .width(windowWidth)
            .pointerInput(Unit) { detectTapGestures(onTap = { collapseOnOutsideTap() }) },
        contentAlignment = Alignment.TopCenter
    ) {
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
            val seedling = alert.kind == AlertKind.MEDIA && alert.media != null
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
                val cardModifier = if (seedling) Modifier else Modifier.graphicsLayer {
                    alpha = present.coerceIn(0f, 1f)
                    val from = if (show) 0.82f else 0.9f
                    val s = from + (1f - from) * grow
                    scaleX = s
                    scaleY = s
                    transformOrigin = TransformOrigin(0.5f, 0f)
                }
                Box(cardModifier) {
                    AlertCard(alert, blurActive, handlers, expanded = visible)
                }
            }
        }
    }
    }
}

/** Seedling card collapse morph (400 ms) plus a little slack; the stack must outlive it. */
private const val SeedlingCollapseMs = 450L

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
    // Sideways drags meet a soft barrier: the card follows the finger with growing resistance, never
    // travels further than the window's side margin (so it is never clipped), and springs back on release. Swiping never dismisses the card.
    val barrierPx = with(LocalDensity.current) { CapsuleSpec.StackSideInset.toPx() }
    val collapse by rememberUpdatedState(onCollapse)
    val tap by rememberUpdatedState(onTap)

    Box(
        modifier
            .onSizeChanged { widthPx = it.width.toFloat().coerceAtLeast(1f) }
            .graphicsLayer {
                translationX = offsetX.value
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
                var rawX = 0f
                detectDragGestures(
                    onDragStart = { totalY = 0f; rawX = 0f },
                    onDragEnd = {
                        scope.launch {
                            val x = offsetX.value
                            rawX = 0f
                            if (totalY < -upPx && abs(x) < barrierPx * 0.5f) {
                                offsetX.animateTo(0f, CapsuleSpec.spatial())
                                collapse()
                            } else {
                                offsetX.animateTo(0f, CapsuleSpec.spatial())
                            }
                        }
                    },
                    onDragCancel = { rawX = 0f; scope.launch { offsetX.animateTo(0f, CapsuleSpec.spatial()) } }
                ) { change, drag ->
                    change.consume()
                    totalY += drag.y
                    rawX += drag.x
                    // tanh gives a smooth rubber-band that approaches, and never exceeds, the barrier.
                    scope.launch { offsetX.snapTo(barrierPx * tanh(rawX / (barrierPx * 3f))) }
                }
            }
    ) { content() }
}
