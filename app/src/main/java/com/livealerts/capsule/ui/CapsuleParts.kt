package com.livealerts.capsule.ui

import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.os.SystemClock
import androidx.annotation.RawRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.airbnb.lottie.LottieProperty
import com.airbnb.lottie.compose.LottieAnimation
import com.airbnb.lottie.compose.LottieCompositionSpec
import com.airbnb.lottie.compose.LottieConstants
import com.airbnb.lottie.compose.animateLottieCompositionAsState
import com.airbnb.lottie.compose.rememberLottieComposition
import com.airbnb.lottie.compose.rememberLottieDynamicProperties
import com.airbnb.lottie.compose.rememberLottieDynamicProperty
import com.livealerts.capsule.R
import com.livealerts.capsule.model.Chrono
import com.livealerts.capsule.model.LiveAlert
import com.livealerts.capsule.model.MediaInfo
import kotlinx.coroutines.delay
import kotlin.math.hypot

// ====================================================================== Contour Glow

/**
 * Draws R.drawable.scenario_capsule_light_wheel behind the pill's border stroke only (even-odd ring),
 * rotating it with an infiniteRepeatable 360° animation while [active].
 */
@Composable
fun ContourGlowBox(
    shape: Shape,
    cornerRadius: Dp,
    active: Boolean,
    glowEnabled: Boolean,
    surface: Color,
    modifier: Modifier = Modifier,
    stroke: Dp = CapsuleSpec.GlowStroke,
    /** True: the corner radius is always half of the current height, so it follows an animated pill size. */
    fullyRounded: Boolean = false,
    /** False: no rotating colour wheel at all, just a calm static ring (used for music). */
    rainbow: Boolean = true,
    content: @Composable () -> Unit
) {
    val wheel: ImageBitmap = ImageBitmap.imageResource(R.drawable.scenario_capsule_light_wheel)
    val angle = remember { Animatable(0f) }
    var touching by remember { mutableStateOf(false) }
    val spinning = rainbow && glowEnabled && (active || touching)

    LaunchedEffect(spinning) {
        if (spinning) {
            angle.animateTo(
                targetValue = angle.value + 360f,
                animationSpec = infiniteRepeatable(tween(6000, easing = LinearEasing), RepeatMode.Restart)
            )
        }
    }
    val ringAlpha by animateFloatAsState(if (spinning) 1f else 0.28f, CapsuleSpec.effects(), label = "ringAlpha")
    val innerShape = remember(cornerRadius, stroke, fullyRounded) {
        if (fullyRounded) RoundedCornerShape(percent = 50)
        else RoundedCornerShape((cornerRadius - stroke).coerceAtLeast(0.dp))
    }

    Box(
        modifier
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val ev = awaitPointerEvent(PointerEventPass.Initial)
                        touching = ev.changes.any { it.pressed }
                    }
                }
            }
            .drawBehind {
                val sw = stroke.toPx()
                val cr = if (fullyRounded) size.height / 2f else cornerRadius.toPx()
                if (!glowEnabled || !rainbow) {
                    drawRoundRect(Color.White.copy(alpha = 0.12f), cornerRadius = CornerRadius(cr))
                    return@drawBehind
                }
                val ring = Path().apply {
                    fillType = PathFillType.EvenOdd
                    addRoundRect(RoundRect(0f, 0f, size.width, size.height, CornerRadius(cr)))
                    addRoundRect(
                        RoundRect(
                            sw, sw, size.width - sw, size.height - sw,
                            CornerRadius((cr - sw).coerceAtLeast(0f))
                        )
                    )
                }
                clipPath(ring) {
                    val d = hypot(size.width, size.height).coerceAtLeast(size.maxDimension)
                    rotate(angle.value, pivot = center) {
                        drawImage(
                            image = wheel,
                            srcSize = IntSize(wheel.width, wheel.height),
                            dstOffset = IntOffset((center.x - d / 2f).toInt(), (center.y - d / 2f).toInt()),
                            dstSize = IntSize(d.toInt(), d.toInt()),
                            alpha = ringAlpha
                        )
                    }
                }
            }
    ) {
        Box(
            Modifier
                .padding(stroke)
                .clip(innerShape)
                .background(surface)
        ) { content() }
    }
}

// ====================================================================== Lottie

@Composable
fun WhiteLottie(
    @RawRes res: Int,
    modifier: Modifier = Modifier,
    playing: Boolean = true,
    iterations: Int = LottieConstants.IterateForever
) {
    val composition by rememberLottieComposition(LottieCompositionSpec.RawRes(res))
    val progress by animateLottieCompositionAsState(composition, iterations = iterations, isPlaying = playing)
    val props = rememberLottieDynamicProperties(
        rememberLottieDynamicProperty(
            property = LottieProperty.COLOR_FILTER,
            value = PorterDuffColorFilter(Color.White.toArgb(), PorterDuff.Mode.SRC_ATOP),
            keyPath = arrayOf("**")
        )
    )
    LottieAnimation(composition = composition, progress = { progress }, modifier = modifier, dynamicProperties = props)
}

/** play→pause morph, driven by state (progress 0 = play glyph, 1 = pause glyph). */
@Composable
fun PlayPauseLottie(isPlaying: Boolean, modifier: Modifier = Modifier, tint: Color = Color.Black) {
    val composition by rememberLottieComposition(LottieCompositionSpec.RawRes(R.raw.play_button_to_pause_button))
    val target by animateFloatAsState(if (isPlaying) 1f else 0f, tween(260), label = "pp")
    val props = rememberLottieDynamicProperties(
        rememberLottieDynamicProperty(
            property = LottieProperty.COLOR_FILTER,
            value = PorterDuffColorFilter(tint.toArgb(), PorterDuff.Mode.SRC_ATOP),
            keyPath = arrayOf("**")
        )
    )
    LottieAnimation(composition = composition, progress = { target }, modifier = modifier, dynamicProperties = props)
}

// ====================================================================== Icons

@Composable
fun AppIconImage(alert: LiveAlert, size: Dp, radius: Dp = CapsuleSpec.NotifIconRadius, preferArt: Boolean = false) {
    val bmp = if (preferArt) alert.art ?: alert.appIcon else alert.appIcon
    val mod = Modifier.size(size).clip(RoundedCornerShape(radius))
    if (bmp != null) {
        Image(bmp.asImageBitmap(), contentDescription = null, modifier = mod, contentScale = ContentScale.Crop)
    } else {
        Image(painterResource(R.drawable.capsule_aggregate_icon), contentDescription = null, modifier = Modifier.size(size))
    }
}

// ====================================================================== Tickers

@Composable
fun rememberNowMs(enabled: Boolean, periodMs: Long = 1000L): State<Long> =
    produceState(System.currentTimeMillis(), enabled, periodMs) {
        while (enabled) {
            value = System.currentTimeMillis()
            delay(periodMs - (value % periodMs))
        }
    }

@Composable
fun rememberMediaPosition(media: MediaInfo): State<Long> =
    produceState(media.currentPositionMs(), media) {
        while (true) {
            value = media.currentPositionMs(SystemClock.elapsedRealtime())
            if (!media.isPlaying) break
            delay(250)
        }
    }

fun formatClock(totalSeconds: Long): String {
    val s = totalSeconds.coerceAtLeast(0)
    val h = s / 3600
    val m = (s % 3600) / 60
    val sec = s % 60
    return if (h > 0) "%d:%02d:%02d".format(h, m, sec) else "%02d:%02d".format(m, sec)
}

fun chronoSeconds(c: Chrono, now: Long): Long =
    if (c.countDown) (c.baseTimeMs - now + 999) / 1000 else (now - c.baseTimeMs) / 1000

/** Live text for the right-hand side of the compact pill / the big number in the card. */
@Composable
fun rememberAlertText(alert: LiveAlert): String {
    val chrono = alert.chrono
    val now by rememberNowMs(enabled = chrono != null)
    return when {
        chrono != null -> formatClock(chronoSeconds(chrono, now))
        alert.staticText != null -> alert.staticText
        alert.eta != null -> alert.eta
        alert.progress != null -> "${(alert.progress * 100).toInt()}%"
        else -> ""
    }
}

// ====================================================================== Progress bar (comet)

/**
 * Progress bar modelled on the reference: a bright head with a warm gradient fill and a soft light
 * "comet tail" cone behind it. Progress is smoothed (the media position only ticks every 250 ms),
 * and while the finger is down the glow follows the touch point.
 */
@Composable
fun GlowProgressBar(
    progress: Float,
    accent: Color,
    modifier: Modifier = Modifier,
    interactive: Boolean = false,
    onSeek: (Float) -> Unit = {}
) {
    var touchX by remember { mutableFloatStateOf(-1f) }
    var dragFraction by remember { mutableStateOf<Float?>(null) }
    val touch by animateFloatAsState(if (touchX >= 0f) 1f else 0f, tween(180), label = "barTouch")
    val smooth by animateFloatAsState(progress.coerceIn(0f, 1f), tween(260, easing = LinearEasing), label = "barProgress")
    val shown = (dragFraction ?: smooth).coerceIn(0f, 1f)

    val gestures = if (interactive) {
        Modifier
            .pointerInput(Unit) {
                detectTapGestures(onTap = { o -> onSeek((o.x / size.width).coerceIn(0f, 1f)) })
            }
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = { o -> touchX = o.x; dragFraction = (o.x / size.width).coerceIn(0f, 1f) },
                    onDragEnd = { dragFraction?.let(onSeek); touchX = -1f; dragFraction = null },
                    onDragCancel = { touchX = -1f; dragFraction = null }
                ) { change, _ ->
                    change.consume()
                    touchX = change.position.x
                    dragFraction = (change.position.x / size.width).coerceIn(0f, 1f)
                }
            }
    } else Modifier

    Canvas(modifier.fillMaxWidth().height(28.dp).then(gestures)) {
        val trackH = 4.dp.toPx()
        val y = size.height / 2f
        val r = CornerRadius(trackH / 2f)
        drawRoundRect(Color.White.copy(alpha = 0.16f), Offset(0f, y - trackH / 2f), Size(size.width, trackH), r)

        val headX = size.width * shown
        if (headX > 0f) {
            val warm = Color(0xFFFFD27A)
            val start = androidx.compose.ui.graphics.lerp(warm, accent, 0.35f)

            // Comet tail: stacked translucent bars that fatten toward the head.
            val tailLen = minOf(headX, 120.dp.toPx())
            val tailStart = headX - tailLen
            for ((k, a) in listOf(3.2f to 0.10f, 2.2f to 0.14f, 1.5f to 0.20f)) {
                val hh = trackH * k * 2.2f
                drawRoundRect(
                    brush = Brush.horizontalGradient(
                        listOf(Color.Transparent, start.copy(alpha = a * (1f + touch * 0.5f))),
                        startX = tailStart, endX = headX
                    ),
                    topLeft = Offset(tailStart, y - hh / 2f),
                    size = Size(tailLen, hh),
                    cornerRadius = CornerRadius(hh / 2f)
                )
            }
            // Fill: warm at the tail, white at the head.
            drawRoundRect(
                brush = Brush.horizontalGradient(listOf(start, Color.White), startX = 0f, endX = headX),
                topLeft = Offset(0f, y - trackH / 2f), size = Size(headX, trackH), cornerRadius = r
            )
            // Head glow.
            val gr = (14f + 6f * touch).dp.toPx()
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(Color.White.copy(alpha = 0.75f), start.copy(alpha = 0.25f), Color.Transparent),
                    center = Offset(headX, y), radius = gr
                ),
                radius = gr, center = Offset(headX, y)
            )
            if (interactive) drawCircle(Color.White, radius = (3.5f + 1.5f * touch).dp.toPx(), center = Offset(headX, y))
        }
    }
}
