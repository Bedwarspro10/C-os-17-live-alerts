package com.livealerts.capsule.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.livealerts.capsule.R
import com.livealerts.capsule.model.AlertKind
import com.livealerts.capsule.model.LiveAlert
import kotlinx.coroutines.delay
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
    glowEnabled: Boolean,
    onToggleExpand: () -> Unit,
    onCycle: (Int) -> Unit,
    /** True when the stack window holds a Seedling music card (it may exist even if its capsule is hidden). */
    hasSeedlingCard: Boolean = alerts.any { it.kind == AlertKind.MEDIA && it.media != null }
) {
    val alert = alerts[primaryIndex.coerceIn(0, alerts.lastIndex)]
    // Paused media sessions linger for minutes; they must not show up as a ghost second island.
    val badgeCandidates = alerts.filterIndexed { i, a ->
        i != primaryIndex.coerceIn(0, alerts.lastIndex) && !(a.kind == AlertKind.MEDIA && a.media?.isPlaying == false)
    }
    val secondary = badgeCandidates.firstOrNull()

    val slot = CapsuleSpec.CompactSlot + layout.extraWidth
    val compactWidth = layout.cutoutWidth + slot * 2
    val width by animateDpAsState(compactWidth, CapsuleSpec.spatial(), label = "w")
    val swipePx = with(LocalDensity.current) { 32.dp.toPx() }
    val badgeSize = CapsuleSpec.CompactHeight
    val gap = 6.dp

    // The Seedling music card morphs out of, and back into, the cutout on its own (300 ms open / 400 ms
    // close). If the capsule also animates at that moment you see two capsules at once. So with a media
    // card in the stack the capsule disappears instantly on open, and only returns near the end of the
    // card's collapse. Without a media card the original spring animations are kept.
    val seedlingStack = hasSeedlingCard
    var returningFromCard by remember { mutableStateOf(false) }
    LaunchedEffect(expanded) {
        if (expanded) {
            returningFromCard = true
        } else {
            delay(CardCollapseMs + 150L)
            returningFromCard = false
        }
    }
    val enter = when {
        !seedlingStack -> fadeIn(CapsuleSpec.effects()) + scaleIn(CapsuleSpec.spatial(), initialScale = 0.6f)
        returningFromCard -> fadeIn(tween(durationMillis = 180, delayMillis = CardCollapseMs.toInt() + 50)) +
            scaleIn(
                tween(durationMillis = 240, delayMillis = CardCollapseMs.toInt() + 50, easing = FastOutSlowInEasing),
                initialScale = 0.6f
            )
        else -> fadeIn(CapsuleSpec.effects()) + scaleIn(CapsuleSpec.spatial(), initialScale = 0.6f)
    }
    val exit = if (seedlingStack) {
        ExitTransition.None
    } else {
        fadeOut(CapsuleSpec.effectsFast()) + scaleOut(CapsuleSpec.spatialFast(), targetScale = 0.6f)
    }

    AnimatedVisibility(
        visible = !expanded,
        enter = enter,
        exit = exit
    ) {
        Row(verticalAlignment = Alignment.Top) {
            // Mirror spacer so the camera hole stays centred while the badge hangs off the right.
            if (secondary != null) Spacer(Modifier.width(badgeSize + gap))

            ContourGlowBox(
                shape = RoundedCornerShape(CapsuleSpec.CompactHeight / 2),
                cornerRadius = CapsuleSpec.CompactHeight / 2,
                active = alert.isLive,
                glowEnabled = glowEnabled,
                surface = CapsuleSpec.Surface, // pure black: it must merge with the camera hole
                modifier = Modifier
                    .width(width)
                    .pointerInput(Unit) { detectTapGestures(onTap = { onToggleExpand() }) }
                    .pointerInput(alerts.size, swipePx) {
                        var dx = 0f
                        var dy = 0f
                        detectDragGestures(
                            onDragStart = { dx = 0f; dy = 0f },
                            onDragEnd = {
                                when {
                                    abs(dx) > abs(dy) && abs(dx) > swipePx -> onCycle(if (dx < 0) 1 else -1)
                                    abs(dy) > abs(dx) && dy > swipePx -> onToggleExpand() // pull down = open stack
                                }
                            },
                            onDragCancel = {}
                        ) { change, drag ->
                            change.consume(); dx += drag.x; dy += drag.y
                        }
                    }
            ) {
                // Cross-fade when the primary alert changes; same alert updating in place does not animate.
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
                    count = badgeCandidates.size + 1,
                    size = badgeSize,
                    glowEnabled = glowEnabled,
                    onClick = { onCycle(1) }
                )
            }
        }
    }
}

/** Length of the Seedling card's collapse morph (SeedlingMediaCardView.animateSeedlingCollapse). */
private const val CardCollapseMs = 400L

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
    val s = CapsuleSpec.CompactIcon
    when (alert.kind) {
        AlertKind.TIMER, AlertKind.STOPWATCH -> WhiteLottie(R.raw.ic_volume_alarm_light, Modifier.size(s))
        AlertKind.HOTSPOT -> WhiteLottie(R.raw.qs_hotspot_lottie_active_sep_dual_light, Modifier.size(s))
        AlertKind.CHARGING -> Icon(Icons.Rounded.BatteryChargingFull, null, tint = Color(0xFF30D158), modifier = Modifier.size(s))
        AlertKind.CALL -> Image(
            painterResource(R.drawable.capsule_stat_highlight_call), null,
            Modifier.size(width = s * 4 / 3, height = s)
        )
        AlertKind.SCREEN_RECORD -> PulsingDot(Color(0xFFFF3B30), animate = !alert.paused)
        AlertKind.MEDIA -> AppIconImage(alert, s, preferArt = true)
        else -> AppIconImage(alert, s)
    }
}

@Composable
private fun CompactTrail(alert: LiveAlert) {
    when {
        alert.kind == AlertKind.MEDIA -> {
            val playing = alert.media?.isPlaying == true
            // Seedling plugin assets: voiceprint Lottie while playing, static pause voiceprint when paused.
            if (playing) WhiteLottie(R.raw.seedling_voiceprint_dark, Modifier.size(CapsuleSpec.CompactIcon + 4.dp))
            else Image(painterResource(R.drawable.seedling_pause_static_voiceprint_dark), null, Modifier.size(CapsuleSpec.CompactIcon))
        }
        else -> {
            val text = rememberAlertText(alert)
            Text(
                text = text.ifBlank { alert.title },
                color = Color.White,
                fontSize = CapsuleSpec.TextSize,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = CapsuleSpec.CompactTextPadH)
            )
        }
    }
}

@Composable
private fun PulsingDot(color: Color, animate: Boolean) {
    val alpha = if (animate) {
        val t = androidx.compose.animation.core.rememberInfiniteTransition(label = "dot")
        val a by t.animateFloat(
            0.35f, 1f,
            androidx.compose.animation.core.infiniteRepeatable(
                androidx.compose.animation.core.tween(800),
                androidx.compose.animation.core.RepeatMode.Reverse
            ), label = "dotA"
        )
        a
    } else 0.5f
    Box(Modifier.size(10.dp).clip(CircleShape).background(color.copy(alpha = alpha)))
}

// ============================================================================ secondary badge pill

@Composable
private fun SecondaryBadge(alert: LiveAlert, count: Int, size: Dp, glowEnabled: Boolean, onClick: () -> Unit) {
    Box(Modifier.size(size)) {
        ContourGlowBox(
            shape = CircleShape,
            cornerRadius = size / 2,
            active = alert.isLive,
            glowEnabled = glowEnabled,
            surface = CapsuleSpec.Surface,
            modifier = Modifier.size(size).clickable(onClick = onClick),
            stroke = 1.5.dp
        ) {
            Box(Modifier.size(size - 3.dp), contentAlignment = Alignment.Center) {
                when (alert.kind) {
                    AlertKind.TIMER, AlertKind.STOPWATCH -> WhiteLottie(R.raw.ic_volume_alarm_light, Modifier.size(CapsuleSpec.CompactIcon))
                    AlertKind.CALL -> Image(painterResource(R.drawable.capsule_stat_highlight_call), null, Modifier.size(width = 20.dp, height = 15.dp))
                    AlertKind.SCREEN_RECORD -> PulsingDot(Color(0xFFFF3B30), animate = !alert.paused)
                    AlertKind.CHARGING -> Icon(Icons.Rounded.BatteryChargingFull, null, tint = Color(0xFF30D158), modifier = Modifier.size(CapsuleSpec.CompactIcon))
                    else -> AppIconImage(alert, CapsuleSpec.CompactIcon)
                }
            }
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
