package com.livealerts.capsule.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp as lerpDp
import androidx.compose.ui.unit.sp
import com.livealerts.capsule.R
import com.livealerts.capsule.model.AlertKind
import com.livealerts.capsule.model.LiveAlert
import kotlinx.coroutines.delay
import kotlin.math.abs

/**
 * Alerts that hang off the right of the pill as a round badge. Paused media sessions linger for minutes;
 * they must not show up as a ghost second island. Shared with the window host so it can size its window.
 */
fun capsuleBadgeCandidates(alerts: List<LiveAlert>, primaryIndex: Int): List<LiveAlert> {
    if (alerts.isEmpty()) return emptyList()
    val primary = primaryIndex.coerceIn(0, alerts.lastIndex)
    return alerts.filterIndexed { i, a ->
        i != primary && !(a.kind == AlertKind.MEDIA && a.media?.isPlaying == false)
    }
}

/**
 * The compact camera-cutout capsule. It lives in a fixed-size overlay window and morphs INSIDE it: width, height
 * and corner radius follow one critically damped spring ([CapsuleSpec.morph]), so the window itself is never
 * resized while the pill animates. The pill is always centred on the camera hole.
 *
 * morph = 1: full pill. morph = 0: folded into the hole (the expanded cards open from the same spot).
 * The activity cards live in [LiveAlertStack] (their own window), so the capsule never carries card content.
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
    val safeIndex = primaryIndex.coerceIn(0, alerts.lastIndex)
    val alert = alerts[safeIndex]
    val badgeCandidates = capsuleBadgeCandidates(alerts, safeIndex)
    val secondary = badgeCandidates.firstOrNull()
    // Keep the last badge alert around so the badge can play its exit animation after `secondary` became null.
    var lastSecondary by remember { mutableStateOf<LiveAlert?>(secondary) }
    LaunchedEffect(secondary) { if (secondary != null) lastSecondary = secondary }
    val badgeAlert = secondary ?: lastSecondary

    val swipePx = with(LocalDensity.current) { 32.dp.toPx() }
    val badgeSize = CapsuleSpec.CompactHeight
    val gap = CapsuleSpec.BadgeGap
    val toggle by rememberUpdatedState(onToggleExpand)
    val cycle by rememberUpdatedState(onCycle)

    // One progress value drives width, height, corner radius, ring and content alpha together.
    val morph = remember { Animatable(0f) }
    var cameFromCard by remember { mutableStateOf(false) }
    LaunchedEffect(expanded, hasSeedlingCard) {
        if (expanded) {
            cameFromCard = true
            // Fold into the hole fast: the card (a View with its own 300 ms morph) grows out of that same spot,
            // and this pill is black like the card's start frame, so the hand-over has no gap and no second capsule.
            morph.animateTo(0f, CapsuleSpec.morphFast())
        } else {
            // The Seedling card collapses into the hole over 400 ms; come back just before it lands.
            if (hasSeedlingCard && cameFromCard) delay(CardCollapseMs - CapsuleSpec.ReturnLeadMs)
            cameFromCard = false
            morph.animateTo(1f, CapsuleSpec.morph())
        }
    }
    // Only follows the cutout/extra-width calibration; the same critically damped spring.
    val widthState = animateDpAsState(layout.compactWidth, CapsuleSpec.morph(), label = "capsuleWidth")

    val showPill by remember { derivedStateOf { morph.value > 0.001f } }
    val interactive by remember { derivedStateOf { morph.value > 0.6f } }

    val seedWidth = layout.cutoutWidth
    val seedHeight = CapsuleSpec.CompactHeight * CapsuleSpec.SeedHeightFraction

    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        if (showPill) {
            // unbounded: the mirrored badge slots may be wider than a badge-less window; they are transparent,
            // so overflow is invisible and the pill stays centred on the hole either way.
            Row(
                Modifier
                    .wrapContentSize(unbounded = true)
                    .graphicsLayer { alpha = (morph.value / 0.25f).coerceIn(0f, 1f) },
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Mirror spacer so the camera hole stays centred while the badge hangs off the right.
                Spacer(Modifier.width(badgeSize + gap))

                ContourGlowBox(
                    shape = RoundedCornerShape(percent = 50),
                    cornerRadius = CapsuleSpec.CompactHeight / 2,
                    fullyRounded = true,
                    active = alert.isLive,
                    rainbow = alert.kind != AlertKind.MEDIA, // music: no multicolour wheel on the capsule
                    glowEnabled = glowEnabled,
                    surface = CapsuleSpec.Surface, // pure black: it must merge with the camera hole
                    modifier = Modifier
                        // Size is read in the layout phase only: morphing relayouts this node, it never recomposes.
                        .layout { measurable, _ ->
                            val m = morph.value
                            val w = lerpDp(seedWidth, widthState.value, m).roundToPx()
                            val h = lerpDp(seedHeight, CapsuleSpec.CompactHeight, m).roundToPx()
                            val placeable = measurable.measure(Constraints.fixed(w, h))
                            // `this.` because the composable has a parameter that is also called `layout`.
                            this.layout(w, h) { placeable.place(0, 0) }
                        }
                        .then(
                            if (interactive && !expanded) {
                                Modifier
                                    .pointerInput(Unit) { detectTapGestures(onTap = { toggle() }) }
                                    .pointerInput(alerts.size, swipePx) {
                                        var dx = 0f
                                        var dy = 0f
                                        detectDragGestures(
                                            onDragStart = { dx = 0f; dy = 0f },
                                            onDragEnd = {
                                                when {
                                                    abs(dx) > abs(dy) && abs(dx) > swipePx -> cycle(if (dx < 0) 1 else -1)
                                                    abs(dy) > abs(dx) && dy > swipePx -> toggle() // pull down = open stack
                                                }
                                            },
                                            onDragCancel = {}
                                        ) { change, drag ->
                                            change.consume(); dx += drag.x; dy += drag.y
                                        }
                                    }
                            } else Modifier
                        )
                ) {
                    // Cross-fade when the primary alert changes; same alert updating in place does not animate.
                    AnimatedContent(
                        targetState = alert,
                        contentKey = { it.id },
                        modifier = Modifier.fillMaxSize(),
                        transitionSpec = {
                            (fadeIn(CapsuleSpec.effects()) togetherWith fadeOut(CapsuleSpec.effectsFast()))
                                .using(SizeTransform(clip = false) { _, _ -> snap() })
                        },
                        label = "capsuleContent"
                    ) { a ->
                        // Content fades in over the second half of the morph, after the pill has opened up.
                        CompactContent(a, layout.cutoutWidth) { ((morph.value - 0.45f) / 0.55f).coerceIn(0f, 1f) }
                    }
                }

                Spacer(Modifier.width(gap))
                // The badge slot is always reserved, so a badge appearing/disappearing never shifts the pill.
                Box(Modifier.size(badgeSize)) {
                    androidx.compose.animation.AnimatedVisibility(
                        visible = secondary != null,
                        enter = fadeIn(CapsuleSpec.effects()) + scaleIn(CapsuleSpec.morph(), initialScale = 0.6f),
                        exit = fadeOut(CapsuleSpec.effectsFast()) + scaleOut(CapsuleSpec.morphFast(), targetScale = 0.6f)
                    ) {
                        badgeAlert?.let {
                            SecondaryBadge(
                                alert = it,
                                count = badgeCandidates.size + 1,
                                size = badgeSize,
                                glowEnabled = glowEnabled,
                                onClick = { cycle(1) }
                            )
                        }
                    }
                }
            }
        }
    }
}

/** Length of the Seedling card's collapse morph (SeedlingMediaCardView.animateSeedlingCollapse). */
private const val CardCollapseMs = 400L

// ============================================================================ compact

/**
 * Icon on the left edge, trailing content on the right edge, the camera hole in between. Both sides are laid out
 * against the ANIMATED pill width (weights), not the target width, so while the pill grows or shrinks the icon and
 * the waveform / text ride along with the pill edges and are never cut off by the rounded clip.
 */
@Composable
private fun CompactContent(alert: LiveAlert, cutoutWidth: Dp, contentAlpha: () -> Float) {
    Row(
        Modifier.fillMaxSize().graphicsLayer { alpha = contentAlpha() },
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier.weight(1f).fillMaxHeight().padding(start = CapsuleSpec.CompactPadH),
            contentAlignment = Alignment.CenterStart
        ) { CompactLead(alert) }

        Spacer(Modifier.width((cutoutWidth - CapsuleSpec.GlowStroke * 2).coerceAtLeast(0.dp)).height(1.dp))

        Box(
            Modifier.weight(1f).fillMaxHeight().padding(end = CapsuleSpec.CompactPadH),
            contentAlignment = Alignment.CenterEnd
        ) { CompactTrail(alert) }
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
                softWrap = false,
                overflow = TextOverflow.Clip,
                // Unbounded: the label keeps its natural width while the slot beside the hole animates, so it
                // never flickers between "12:3…" and "12:34".
                modifier = Modifier
                    .wrapContentWidth(Alignment.End, unbounded = true)
                    .padding(horizontal = CapsuleSpec.CompactTextPadH)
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
            rainbow = alert.kind != AlertKind.MEDIA,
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
