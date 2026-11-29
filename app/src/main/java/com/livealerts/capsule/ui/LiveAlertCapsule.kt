package com.livealerts.capsule.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.snap
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.paint
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.livealerts.capsule.R
import com.livealerts.capsule.model.LiveAlert
import kotlin.math.abs

/**
 * The compact camera-cutout capsule. It is shown while the stack is closed ([expanded] = false) and
 * shrinks/fades away as the cards open from the same spot. The activity cards themselves live in
 * [LiveAlertStack] (their own window), so the capsule never carries card content.
 *
 * The primary alert is the highest-priority one (or the one the user swiped to). If another activity is
 * running, a small round badge hangs off the right side of the capsule.
 */
@Composable
fun LiveAlertCapsule(
    alerts: List<LiveAlert>,
    primaryIndex: Int,
    expanded: Boolean,
    layout: CapsuleLayout,
    onToggleExpand: () -> Unit,
    onCycle: (Int) -> Unit
) {
    val alert = alerts[primaryIndex.coerceIn(0, alerts.lastIndex)]
    val secondary = if (alerts.size > 1) alerts[(primaryIndex + 1) % alerts.size] else null

    val slot = CapsuleSpec.CompactSlot + layout.extraWidth
    val compactWidth = layout.cutoutWidth + slot * 2
    val width by animateDpAsState(compactWidth, CapsuleSpec.spatial(), label = "w")
    val swipePx = with(LocalDensity.current) { 32.dp.toPx() }
    val badgeSize = CapsuleSpec.CompactHeight
    val gap = 6.dp

    val revealWidth = compactWidth.value.coerceAtLeast(1f)
    val cutoutStage = (layout.cutoutWidth.value / revealWidth).coerceIn(0.001f, 1f)
    val middleStage = (80f / revealWidth).coerceIn(cutoutStage, 1f)  // capsule_middle_state_width
    val expandedStage = (96f / revealWidth).coerceIn(middleStage, 1f) // middle + 16dp expansion
    val seedlingReveal = keyframes<Float> {
        durationMillis = 950 // C0801j: 50 + 200 + 300 + 400ms sequential stages
        cutoutStage at 50 using CubicBezierEasing(0.3f, 0f, 0.1f, 1f) // g.c
        middleStage at 250 using CubicBezierEasing(0.3f, 0f, 0.83f, 0.88f) // g.h
        expandedStage at 550 using CubicBezierEasing(0.17f, 0.12f, 0.67f, 1f) // g.i
        1f at 950 using CubicBezierEasing(0.33f, 0f, 0.67f, 1f) // g.b
    }

    AnimatedVisibility(
        visible = !expanded,
        enter = fadeIn(tween(300, delayMillis = 250)) +
            scaleIn(seedlingReveal, initialScale = 0.001f),
        exit = fadeOut(tween(300)) + scaleOut(tween(350, easing = CubicBezierEasing(0.3f, 0f, 0.1f, 1f)), targetScale = 0.001f)
    ) {
        Row(verticalAlignment = Alignment.Top) {
            // Mirror spacer so the camera hole stays centred while the badge hangs off the right.
            if (secondary != null) Spacer(Modifier.width(badgeSize + gap))

            Box(
                modifier = Modifier
                    .width(width)
                    .height(CapsuleSpec.CompactHeight)
                    .clip(RoundedCornerShape(20.dp))
                    // Direct OEM capsule drawables, adapted only by supplying their exact
                    // extracted color/dimension references in app resources.
                    .paint(painterResource(R.drawable.capsule_view_bg_ic), sizeToIntrinsics = false)
                    .paint(painterResource(R.drawable.capsule_view_fg_ic), sizeToIntrinsics = false)
                    .pointerInput(Unit) { detectTapGestures(onTap = { onToggleExpand() }) }
                    .pointerInput(alerts.size, swipePx) {
                        var dx = 0f
                        var dy = 0f
                        detectDragGestures(
                            onDragStart = { dx = 0f; dy = 0f },
                            onDragEnd = {
                                when {
                                    abs(dx) > abs(dy) && abs(dx) > swipePx -> onCycle(if (dx < 0) 1 else -1)
                                    abs(dy) > abs(dx) && dy > swipePx -> onToggleExpand()
                                }
                            },
                            onDragCancel = {}
                        ) { change, drag ->
                            change.consume(); dx += drag.x; dy += drag.y
                        }
                    }
            ) {
                AnimatedContent(
                    targetState = alert,
                    contentKey = { it.id },
                    transitionSpec = {
                        (fadeIn(CapsuleSpec.effects()) togetherWith fadeOut(CapsuleSpec.effectsFast()))
                            .using(SizeTransform(clip = false) { _, _ -> snap() })
                    },
                    label = "capsuleContent"
                ) { a ->
                    CompactContent(a, compactWidth, slot, layout.cutoutWidth)
                }
            }

            if (secondary != null) {
                Spacer(Modifier.width(gap))
                SecondaryBadge(
                    alert = secondary,
                    count = alerts.size,
                    size = badgeSize,
                    onClick = { onCycle(1) }
                )
            }
        }
    }
}

// ============================================================================ compact

@Composable
private fun CompactContent(alert: LiveAlert, totalWidth: Dp, slot: Dp, cutoutWidth: Dp) {
    Box(Modifier.fillMaxWidth().height(CapsuleSpec.CompactHeight - CapsuleSpec.GlowStroke * 2), contentAlignment = Alignment.Center) {
        Row(
            Modifier.requiredWidth(totalWidth - CapsuleSpec.GlowStroke * 2),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier.width(slot).padding(start = CapsuleSpec.CompactPadH),
                contentAlignment = Alignment.CenterStart
            ) { CompactLead(alert) }

            Spacer(Modifier.width(cutoutWidth - CapsuleSpec.GlowStroke * 2).height(1.dp))

            Box(
                Modifier.width(slot).padding(end = CapsuleSpec.CompactPadH),
                contentAlignment = Alignment.CenterEnd
            ) { CompactTrail(alert) }
        }
    }
}

@Composable
private fun CompactLead(alert: LiveAlert) {
    // The only capsule payload supported by this port is the active media session.
    AppIconImage(alert, CapsuleSpec.CompactIcon, preferArt = true)
}

@Composable
private fun CompactTrail(alert: LiveAlert) {
    // Original Seedling media voiceprint: animated while playing, static while paused.
    if (alert.media?.isPlaying == true) {
        WhiteLottie(R.raw.seedling_voiceprint_dark, Modifier.size(CapsuleSpec.CompactIcon + 4.dp))
    } else {
        Image(
            painterResource(R.drawable.seedling_pause_static_voiceprint_dark),
            null,
            Modifier.size(CapsuleSpec.CompactIcon)
        )
    }
}

// ============================================================================ secondary badge pill

@Composable
private fun SecondaryBadge(alert: LiveAlert, count: Int, size: Dp, onClick: () -> Unit) {
    Box(
        Modifier
            .size(size)
            .clip(RoundedCornerShape(20.dp))
            .paint(painterResource(R.drawable.capsule_view_bg_ic), sizeToIntrinsics = false)
            .paint(painterResource(R.drawable.capsule_view_fg_ic), sizeToIntrinsics = false)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Box(Modifier.size(size - 3.dp), contentAlignment = Alignment.Center) {
            AppIconImage(alert, CapsuleSpec.CompactIcon, preferArt = true)
        }
        if (count > 2) {
            // oplus_capsule_top_right_badge_pill: 14dp pill with a count
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .height(CapsuleSpec.BadgeIcon)
                    .defaultMinSize(minWidth = CapsuleSpec.BadgeIcon)
                    .clip(CircleShape)
                    .background(Color.White),
                contentAlignment = Alignment.Center
            ) {
                Text("${count - 1}", color = Color.Black, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}
