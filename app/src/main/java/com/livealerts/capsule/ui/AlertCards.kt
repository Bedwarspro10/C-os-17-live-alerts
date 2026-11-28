package com.livealerts.capsule.ui

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CallEnd
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.livealerts.capsule.R
import com.livealerts.capsule.model.ActionRole
import com.livealerts.capsule.model.AlertAction
import com.livealerts.capsule.model.AlertKind
import com.livealerts.capsule.model.LiveAlert
import com.livealerts.capsule.model.MediaAction

@Immutable
class CardHandlers(
    val onAction: (AlertAction) -> Unit,
    val onMedia: (String, MediaAction, Float) -> Unit,
    val onOutput: (LiveAlert) -> Unit
)

internal fun accentFor(kind: AlertKind): Color = when (kind) {
    AlertKind.MEDIA -> Color(0xFFFF6B8B)
    AlertKind.CALL -> CapsuleSpec.CallGreen
    AlertKind.TIMER, AlertKind.STOPWATCH -> CapsuleSpec.StopwatchBlue
    AlertKind.SCREEN_RECORD -> CapsuleSpec.RecordRed
    AlertKind.DELIVERY -> Color(0xFFFF8A3D)
    AlertKind.RIDE -> Color(0xFF4DA3FF)
    AlertKind.NAVIGATION -> Color(0xFF34C759)
    AlertKind.HOTSPOT -> Color(0xFF3DB5FF)
    AlertKind.CHARGING -> Color(0xFF30D158)
    AlertKind.PROGRESS -> Color(0xFFB388FF)
}

/** Entry point: every kind is drawn on the same [GlassSurface]. */
@Composable
fun AlertCard(alert: LiveAlert, blurActive: Boolean, handlers: CardHandlers, modifier: Modifier = Modifier) {
    when {
        alert.kind == AlertKind.SCREEN_RECORD -> RecordCard(alert, blurActive, handlers, modifier)
        alert.kind == AlertKind.STOPWATCH || alert.kind == AlertKind.TIMER -> ClockCard(alert, blurActive, handlers, modifier)
        alert.kind == AlertKind.MEDIA && alert.media != null -> MusicCard(alert, blurActive, handlers, modifier)
        alert.kind == AlertKind.HOTSPOT -> HotspotCard(alert, blurActive, handlers, modifier)
        alert.kind == AlertKind.CALL -> CallCard(alert, blurActive, handlers, modifier)
        alert.kind == AlertKind.CHARGING -> ChargingCard(alert, blurActive, modifier)
        else -> GenericCard(alert, blurActive, handlers, modifier)
    }
}

// ============================================================================ shared bits

@Composable
private fun T(
    text: String,
    size: TextUnit,
    modifier: Modifier = Modifier,
    weight: FontWeight = FontWeight.Normal,
    color: Color = Color.White,
    maxLines: Int = 1,
    tnum: Boolean = false
) {
    Text(
        text, modifier, maxLines = maxLines, overflow = TextOverflow.Ellipsis,
        style = TextStyle(
            color = color, fontSize = size, fontWeight = weight,
            fontFeatureSettings = if (tnum) "tnum" else null
        )
    )
}

/** Round glass button with press feedback (small spring squeeze, no bounce). */
@Composable
fun GlassCircleButton(
    size: Dp,
    container: Color,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    var pressed by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(if (pressed) 0.90f else 1f, CapsuleSpec.spatialFast(), label = "btnPress")
    val click by rememberUpdatedState(onClick)
    Box(
        modifier
            .size(size)
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(CircleShape)
            .background(container)
            .drawWithContent {
                drawContent()
                drawCircle(
                    Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.40f), Color.White.copy(alpha = 0.04f))),
                    radius = this.size.minDimension / 2f - 0.5.dp.toPx(),
                    style = Stroke(1.dp.toPx())
                )
            }
            .semantics { contentDescription = label }
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = { pressed = true; tryAwaitRelease(); pressed = false },
                    onTap = { click() }
                )
            },
        contentAlignment = Alignment.Center,
        content = content
    )
}

@Composable
private fun GlassPill(label: String, container: Color, modifier: Modifier = Modifier, onClick: () -> Unit) {
    var pressed by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(if (pressed) 0.94f else 1f, CapsuleSpec.spatialFast(), label = "pillPress")
    val click by rememberUpdatedState(onClick)
    Box(
        modifier
            .height(40.dp)
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(RoundedCornerShape(20.dp))
            .background(container)
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = { pressed = true; tryAwaitRelease(); pressed = false },
                    onTap = { click() }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        T(label, 15.sp, Modifier.padding(horizontal = 18.dp), FontWeight.SemiBold)
    }
}

private val GlassGrey = Color.White.copy(alpha = 0.16f)

@Composable
private fun RecDot(active: Boolean) {
    val alpha = if (active) {
        val t = rememberInfiniteTransition(label = "rec")
        val a by t.animateFloat(
            0.35f, 1f,
            infiniteRepeatable(tween(800), RepeatMode.Reverse), label = "recA"
        )
        a
    } else 0.5f
    Box(Modifier.size(11.dp).clip(CircleShape).background(CapsuleSpec.RecordRed.copy(alpha = alpha)))
}

@Composable
private fun Avatar(alert: LiveAlert, size: Dp, pulse: Boolean) {
    val ring = if (pulse) {
        val t = rememberInfiniteTransition(label = "avatarPulse")
        val p by t.animateFloat(
            0f, 1f,
            infiniteRepeatable(tween(1700, easing = LinearEasing), RepeatMode.Restart), label = "avatarP"
        )
        p
    } else 0f
    Box(
        Modifier
            .size(size)
            .drawBehind {
                if (pulse) {
                    val r = this.size.minDimension / 2f
                    // expanding, fading green ring around the caller photo
                    drawCircle(
                        CapsuleSpec.AnswerGreen.copy(alpha = 0.55f * (1f - ring)),
                        radius = r * (1f + 0.45f * ring), style = Stroke(2.dp.toPx())
                    )
                    drawCircle(CapsuleSpec.AnswerGreen.copy(alpha = 0.18f), radius = r * 1.12f)
                }
            },
        contentAlignment = Alignment.Center
    ) {
        val bmp = alert.art
        if (bmp != null) {
            Image(bmp.asImageBitmap(), null, Modifier.size(size).clip(CircleShape), contentScale = ContentScale.Crop)
        } else {
            Box(
                Modifier.size(size).clip(CircleShape)
                    .background(Brush.linearGradient(listOf(Color(0xFF5B6CFF), Color(0xFF8A4BC0)))),
                contentAlignment = Alignment.Center
            ) {
                T(alert.title.trim().take(1).uppercase().ifEmpty { "?" }, (size.value * 0.42f).sp, weight = FontWeight.SemiBold)
            }
        }
    }
}

// ============================================================================ screen recording

@Composable
private fun RecordCard(alert: LiveAlert, blurActive: Boolean, h: CardHandlers, modifier: Modifier) {
    val timer = rememberAlertText(alert)
    val speaker = alert.action(ActionRole.SPEAKER)
    val mic = alert.action(ActionRole.MIC)
    val pause = alert.action(ActionRole.PAUSE, ActionRole.RESUME)
    val stop = alert.action(ActionRole.STOP)
    val hasControls = speaker != null || mic != null || pause != null || stop != null
    val extras = alert.actions.filter {
        it.usable && it.label.isNotBlank() &&
            it.role !in setOf(ActionRole.SPEAKER, ActionRole.MIC, ActionRole.PAUSE, ActionRole.RESUME, ActionRole.STOP)
    }

    GlassSurface(modifier.fillMaxWidth(), tint = CapsuleSpec.RecordRed.copy(alpha = 0.9f), tint2 = Color(0xFF3A4BFF), blurActive = blurActive) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                RecDot(active = !alert.paused)
                Spacer(Modifier.width(8.dp))
                T(if (alert.paused) "Recording paused" else "Recording…", 17.sp, Modifier.weight(1f), FontWeight.SemiBold)
                if (timer.isNotBlank()) T(timer, 17.sp, weight = FontWeight.SemiBold, tnum = true)
            }
            if (hasControls) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    speaker?.let {
                        GlassCircleButton(52.dp, if (it.active == true) Color.White else GlassGrey, "Speaker", { h.onAction(it) }) {
                            Icon(Icons.AutoMirrored.Rounded.VolumeUp, null, tint = if (it.active == true) Color.Black else Color.White, modifier = Modifier.size(24.dp))
                        }
                        Spacer(Modifier.width(10.dp))
                    }
                    mic?.let {
                        GlassCircleButton(52.dp, if (it.active == true) Color.White else GlassGrey, "Microphone", { h.onAction(it) }) {
                            Icon(Icons.Rounded.Mic, null, tint = if (it.active == true) Color.Black else Color.White, modifier = Modifier.size(24.dp))
                        }
                    }
                    Spacer(Modifier.weight(1f))
                    pause?.let {
                        GlassCircleButton(52.dp, GlassGrey, it.label.ifBlank { "Pause" }, { h.onAction(it) }) {
                            Icon(
                                if (it.role == ActionRole.RESUME) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                                null, tint = Color.White, modifier = Modifier.size(26.dp)
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                    }
                    stop?.let {
                        GlassCircleButton(52.dp, CapsuleSpec.RecordRed, "Stop recording", { h.onAction(it) }) {
                            Icon(Icons.Rounded.Stop, null, tint = Color.White, modifier = Modifier.size(26.dp))
                        }
                    }
                }
            }
            if (extras.isNotEmpty()) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    extras.take(3).forEach { a -> GlassPill(a.label, GlassGrey, Modifier.weight(1f)) { h.onAction(a) } }
                }
            }
        }
    }
}

// ============================================================================ stopwatch / timer

@Composable
private fun ClockCard(alert: LiveAlert, blurActive: Boolean, h: CardHandlers, modifier: Modifier) {
    val time = rememberAlertText(alert)
    val toggle = alert.action(ActionRole.PAUSE, ActionRole.RESUME)
    val lap = if (alert.kind == AlertKind.STOPWATCH) alert.action(ActionRole.LAP) else null
    val label = (if (alert.kind == AlertKind.TIMER) "Timer" else "Stopwatch") + (alert.detail?.let { " · $it" } ?: "")

    GlassSurface(modifier.fillMaxWidth(), tint = CapsuleSpec.StopwatchBlue, tint2 = Color(0xFF6A4BC0), blurActive = blurActive) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            StopwatchGlyph(size = 46.dp)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                T(time.ifBlank { "--:--" }, 30.sp, weight = FontWeight.Bold, tnum = true)
                T(label, 15.sp, weight = FontWeight.Medium, color = Color.White.copy(alpha = 0.78f))
            }
            toggle?.let {
                GlassCircleButton(54.dp, CapsuleSpec.StopwatchBlue, it.label.ifBlank { "Pause" }, { h.onAction(it) }) {
                    Icon(
                        if (it.role == ActionRole.RESUME) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                        null, tint = Color.White, modifier = Modifier.size(27.dp)
                    )
                }
            }
            lap?.let {
                Spacer(Modifier.width(10.dp))
                GlassCircleButton(54.dp, GlassGrey, "Lap", { h.onAction(it) }) {
                    Icon(Icons.Rounded.Flag, null, tint = Color.White, modifier = Modifier.size(24.dp))
                }
            }
        }
    }
}

// ============================================================================ music

@Composable
private fun MusicCard(alert: LiveAlert, blurActive: Boolean, h: CardHandlers, modifier: Modifier) {
    val media = alert.media ?: return
    val position by rememberMediaPosition(media)
    val frac = if (media.durationMs > 0) position / media.durationMs.toFloat() else 0f
    val dominant = rememberDominantColor(alert.art, accentFor(AlertKind.MEDIA))
    val glowColor = androidx.compose.ui.graphics.lerp(dominant, Color.White, 0.35f)

    GlassSurface(modifier.fillMaxWidth(), tint = dominant, tint2 = Color(0xFFFF9A3C), blurActive = blurActive) {
        Column(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 12.dp)) {
            Row(verticalAlignment = Alignment.Top) {
                Box(
                    Modifier.size(58.dp).clip(RoundedCornerShape(13.dp))
                        .background(Brush.linearGradient(listOf(dominant.copy(alpha = 0.9f), Color(0xFF3A1C71)))),
                    contentAlignment = Alignment.Center
                ) {
                    val art = alert.art
                    if (art != null) Image(art.asImageBitmap(), null, Modifier.size(58.dp), contentScale = ContentScale.Crop)
                    else Icon(Icons.Rounded.MusicNote, null, tint = Color.White, modifier = Modifier.size(28.dp))
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f).padding(top = 2.dp)) {
                    T(alert.title, 19.sp, weight = FontWeight.Bold)
                    if (alert.subtitle.isNotBlank()) T(alert.subtitle, 15.sp, color = Color.White.copy(alpha = 0.62f))
                }
                Spacer(Modifier.width(10.dp))
                val icon = alert.appIcon
                if (icon != null) {
                    Image(icon.asImageBitmap(), null, Modifier.size(30.dp).clip(RoundedCornerShape(8.dp)), contentScale = ContentScale.Crop)
                }
            }
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                T(formatClock(position / 1000), 13.sp, color = Color.White.copy(alpha = 0.62f), tnum = true)
                Spacer(Modifier.width(10.dp))
                GlowProgressBar(
                    progress = frac, accent = glowColor, interactive = media.durationMs > 0,
                    modifier = Modifier.weight(1f),
                    onSeek = { h.onMedia(alert.id, MediaAction.SEEK, it) }
                )
                Spacer(Modifier.width(10.dp))
                T(if (media.durationMs > 0) formatClock(media.durationMs / 1000) else "--:--", 13.sp, color = Color.White.copy(alpha = 0.62f), tnum = true)
            }
            Spacer(Modifier.height(2.dp))
            Box(Modifier.fillMaxWidth().height(60.dp)) {
                Row(Modifier.align(Alignment.Center), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(26.dp)) {
                    GlassCircleButton(48.dp, Color.Transparent, "Previous", { h.onMedia(alert.id, MediaAction.PREVIOUS, 0f) }) {
                        SkipGlyph(forward = false)
                    }
                    GlassCircleButton(58.dp, Color.White.copy(alpha = 0.16f), if (media.isPlaying) "Pause" else "Play", { h.onMedia(alert.id, MediaAction.PLAY_PAUSE, 0f) }) {
                        PlayPauseLottie(media.isPlaying, Modifier.size(40.dp), tint = Color.White)
                    }
                    GlassCircleButton(48.dp, Color.Transparent, "Next", { h.onMedia(alert.id, MediaAction.NEXT, 0f) }) {
                        SkipGlyph(forward = true)
                    }
                }
                GlassCircleButton(44.dp, Color.Transparent, "Audio output", { h.onOutput(alert) }, Modifier.align(Alignment.CenterEnd)) {
                    AudioOutputGlyph()
                }
            }
        }
    }
}

// ============================================================================ hotspot

@Composable
private fun HotspotCard(alert: LiveAlert, blurActive: Boolean, h: CardHandlers, modifier: Modifier) {
    val turnOff = alert.action(ActionRole.TURN_OFF, ActionRole.STOP)
    val headline = alert.deviceCount?.let { if (it == 1) "1 device connected" else "$it devices connected" } ?: "Hotspot on"

    GlassSurface(modifier.fillMaxWidth(), tint = accentFor(AlertKind.HOTSPOT), tint2 = Color(0xFF6A4BC0), blurActive = blurActive) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            WhiteLottie(R.raw.qs_hotspot_lottie_active_sep_dual_light, Modifier.size(42.dp), iterations = 1)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                T(headline, 19.sp, weight = FontWeight.Bold)
                T("Personal hotspot", 15.sp, color = Color.White.copy(alpha = 0.75f))
            }
            turnOff?.let {
                Spacer(Modifier.width(10.dp))
                GlassPill("Turn off", Color(0xFFE5393B).copy(alpha = 0.62f)) { h.onAction(it) }
            }
        }
    }
}

// ============================================================================ call

@Composable
private fun CallCard(alert: LiveAlert, blurActive: Boolean, h: CardHandlers, modifier: Modifier) {
    val incoming = alert.incoming
    val decline = alert.action(ActionRole.DECLINE, ActionRole.HANGUP)
    val answer = if (incoming) alert.action(ActionRole.ANSWER) else null
    val timer = if (!incoming) rememberAlertText(alert) else ""

    val sweepState = if (incoming) {
        val t = rememberInfiniteTransition(label = "callSweep")
        t.animateFloat(
            -0.15f, 1.15f,
            infiniteRepeatable(tween(2600, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "sweep"
        )
    } else null

    GlassSurface(
        modifier.fillMaxWidth(),
        tint = CapsuleSpec.AnswerGreen, tint2 = Color(0xFF6A4BC0), blurActive = blurActive,
        sweep = sweepState?.let { s -> { s.value } }
    ) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Avatar(alert, 56.dp, pulse = incoming)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                T(alert.title, 21.sp, weight = FontWeight.Bold)
                T(
                    if (incoming) alert.subtitle else listOf(timer, alert.subtitle).filter { it.isNotBlank() }.joinToString(" · "),
                    15.sp, color = Color.White.copy(alpha = 0.62f), tnum = !incoming
                )
            }
            decline?.let {
                Spacer(Modifier.width(8.dp))
                GlassCircleButton(56.dp, Color(0xFFFF3B30), if (incoming) "Decline" else "End call", { h.onAction(it) }) {
                    Icon(Icons.Rounded.CallEnd, null, tint = Color.White, modifier = Modifier.size(28.dp))
                }
            }
            answer?.let {
                Spacer(Modifier.width(14.dp))
                GlassCircleButton(56.dp, CapsuleSpec.AnswerGreen, "Answer", { h.onAction(it) }) {
                    Icon(Icons.Rounded.Call, null, tint = Color.White, modifier = Modifier.size(28.dp))
                }
            }
        }
    }
}

// ============================================================================ charging

@Composable
private fun ChargingCard(alert: LiveAlert, blurActive: Boolean, modifier: Modifier) {
    val pct = alert.batteryPercent
    GlassSurface(modifier.fillMaxWidth(), tint = accentFor(AlertKind.CHARGING), tint2 = Color(0xFF1B8A5A), blurActive = blurActive) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(width = 52.dp, height = 32.dp), contentAlignment = Alignment.Center) {
                    WhiteLottie(R.raw.battery_charging, Modifier.size(width = 52.dp, height = 32.dp))
                }
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    T(alert.title, 19.sp, weight = FontWeight.Bold)
                    T(alert.subtitle, 15.sp, color = Color.White.copy(alpha = 0.75f))
                }
                if (pct != null) T("$pct%", 28.sp, weight = FontWeight.Bold, tnum = true)
                else Icon(Icons.Rounded.BatteryChargingFull, null, tint = Color.White, modifier = Modifier.size(28.dp))
            }
            alert.progress?.let {
                Spacer(Modifier.height(4.dp))
                GlowProgressBar(progress = it, accent = accentFor(AlertKind.CHARGING))
            }
        }
    }
}

// ============================================================================ generic (delivery, rides, navigation, progress)

@Composable
private fun GenericCard(alert: LiveAlert, blurActive: Boolean, h: CardHandlers, modifier: Modifier) {
    val accent = accentFor(alert.kind)
    val big = rememberAlertText(alert)
    val actions = alert.actions.filter { it.label.isNotBlank() && it.usable }.take(3)

    GlassSurface(modifier.fillMaxWidth(), tint = accent, tint2 = glassTint2(accent), blurActive = blurActive) {
        Column(Modifier.fillMaxWidth().padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                AppIconImage(alert, 20.dp, 5.dp)
                Spacer(Modifier.width(8.dp))
                T(alert.appLabel, 12.sp, Modifier.weight(1f), color = Color.White.copy(alpha = 0.7f))
            }
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    T(alert.title, 17.sp, weight = FontWeight.SemiBold, maxLines = 2)
                    if (alert.subtitle.isNotBlank()) T(alert.subtitle, 14.sp, color = Color.White.copy(alpha = 0.7f), maxLines = 2)
                }
                if (big.isNotBlank()) {
                    Spacer(Modifier.width(12.dp))
                    T(big, 26.sp, weight = FontWeight.Bold, color = androidx.compose.ui.graphics.lerp(accent, Color.White, 0.25f), tnum = true)
                }
            }
            alert.progress?.let {
                Spacer(Modifier.height(6.dp))
                GlowProgressBar(progress = it, accent = accent)
            }
            if (actions.isNotEmpty()) {
                Spacer(Modifier.height(10.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    actions.forEach { a -> GlassPill(a.label, GlassGrey, Modifier.weight(1f)) { h.onAction(a) } }
                }
            }
        }
    }
}
