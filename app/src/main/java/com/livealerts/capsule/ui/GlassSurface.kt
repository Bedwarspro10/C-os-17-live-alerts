package com.livealerts.capsule.ui

import android.graphics.Bitmap
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * The one black-glass material every card uses.
 *
 * Layers, bottom to top:
 *  1. Background blur – NOT drawn here. It is the window's FLAG_BLUR_BEHIND (see CapsuleWindowHost);
 *     [blurActive] only tells us whether that layer exists so we can pick the right base opacity.
 *  2. Deep black translucent base (dark enough to stay readable; lighter when real blur sits under it).
 *  3. Dynamic colour layer – radial washes of [tint]/[tint2] that imitate wallpaper colour bleeding through.
 *  4. Soft gradient reflections (diagonal sheen + a second soft band).
 *  5. Optional moving light sweep ([sweep] = 0..1 across the card, used by the incoming-call card).
 *  6. Ambient inner glow along the bottom edge.
 *  7. Foreground content.
 *  8. Edge highlights – 1dp gradient rim + a brighter top-lip line.
 * Plus a soft dark drop shadow outside the shape.
 */
@Composable
fun GlassSurface(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = CapsuleSpec.CardRadius,
    tint: Color,
    tint2: Color = tint,
    blurActive: Boolean,
    sweep: (() -> Float)? = null,
    washAlpha: Float? = null,
    material: com.livealerts.capsule.util.OplusMaterial.Card = com.livealerts.capsule.util.OplusMaterial.Card.CAPSULE,
    content: @Composable BoxScope.() -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    val hostView = LocalView.current
    val blurHolder = remember { arrayOfNulls<android.graphics.drawable.Drawable>(1) }
    // OEM two-layer material (bottomLayer + topLayer, ColorDodge in light / Overlay in dark).
    val isDark = com.livealerts.capsule.util.OplusMaterial.isDark(hostView)
    val materialSpec = remember(material, isDark) { com.livealerts.capsule.util.OplusMaterial.spec(material, isDark) }
    Box(
        modifier
            .shadow(10.dp, shape, clip = false, ambientColor = Color.Black, spotColor = tint.copy(alpha = 0.55f))
            .clip(shape)
            .drawWithCache {
                val w = size.width
                val h = size.height
                val cr = cornerRadius.toPx()
                val baseAlpha = if (blurActive) CapsuleSpec.GlassBaseAlphaBlur else CapsuleSpec.GlassBaseAlphaFallback
                // Colour washes are a touch stronger without real blur, because nothing else shows through.
                val washA = washAlpha ?: if (blurActive) 0.30f else 0.38f

                val base = CapsuleSpec.GlassBase.copy(alpha = baseAlpha)
                val wash1 = Brush.radialGradient(
                    colors = listOf(tint.copy(alpha = washA), Color.Transparent),
                    center = Offset(w * 0.10f, h * 0.05f), radius = w * 0.60f
                )
                val wash2 = Brush.radialGradient(
                    colors = listOf(tint2.copy(alpha = washA * 0.85f), Color.Transparent),
                    center = Offset(w * 0.92f, h * 1.00f), radius = w * 0.65f
                )
                val sheen = Brush.linearGradient(
                    0f to Color.White.copy(alpha = 0.13f), 0.42f to Color.Transparent,
                    start = Offset(0f, 0f), end = Offset(w * 0.75f, h)
                )
                val band = Brush.linearGradient(
                    colors = listOf(Color.Transparent, Color.White.copy(alpha = 0.06f), Color.Transparent),
                    start = Offset(w * 0.50f, 0f), end = Offset(w * 0.82f, h)
                )
                val glow = Brush.verticalGradient(
                    colors = listOf(Color.Transparent, tint2.copy(alpha = 0.18f)),
                    startY = h * 0.55f, endY = h
                )
                val rim = Brush.linearGradient(
                    colors = listOf(Color.White.copy(alpha = 0.40f), Color.White.copy(alpha = 0.05f), tint2.copy(alpha = 0.45f)),
                    start = Offset(0f, 0f), end = Offset(w, h)
                )
                val lip = Brush.verticalGradient(
                    colors = listOf(Color.White.copy(alpha = 0.26f), Color.Transparent),
                    startY = 0f, endY = h * 0.38f
                )
                val sw = 1.dp.toPx()
                // Rim glow stays on the top and bottom edges: fade it out toward the left and right sides.
                val sideFade = (cr * 1.4f / w).coerceIn(0.02f, 0.45f)
                val sideA = SideRimAlpha
                val sideMask = Brush.horizontalGradient(
                    0f to Color.Black.copy(alpha = sideA), sideFade to Color.Black,
                    (1f - sideFade) to Color.Black, 1f to Color.Black.copy(alpha = sideA),
                    startX = 0f, endX = w
                )

                onDrawWithContent {
                    var oemMaterial = false
                    var blurDrawn = false
                    if (blurActive) {
                        val b = blurHolder[0] ?: com.livealerts.capsule.util.BackdropBlur
                            .create(hostView, 23.dp.roundToPx(), cr, materialSpec)?.also { blurHolder[0] = it }
                        b?.let { d ->
                            d.setBounds(0, 0, w.toInt(), h.toInt())
                            drawIntoCanvas { c -> d.draw(c.nativeCanvas) }
                            blurDrawn = true
                            oemMaterial = com.livealerts.capsule.util.BackdropBlur.hasOemMaterial(d)
                        }
                    }
                    when {
                        // Compositor already mixed bottomLayer + topLayer into the blur (ViewRootManager path).
                        oemMaterial -> Unit
                        // Plain AOSP blur underneath: paint the exact OEM layers over it.
                        blurDrawn -> drawIntoCanvas { c ->
                            com.livealerts.capsule.util.OplusMaterial.drawFallbackLayers(
                                c.nativeCanvas, android.graphics.RectF(0f, 0f, w, h), materialSpec
                            )
                        }
                        // No blur at all: the OEM material has no definition without a blur, keep the dense base.
                        else -> drawRect(base)
                    }
                    drawRect(wash1)
                    drawRect(wash2)
                    drawRect(sheen)
                    drawRect(band)
                    sweep?.invoke()?.let { f ->
                        val bw = w * 0.45f
                        val cx = w * f
                        drawRect(
                            Brush.horizontalGradient(
                                colors = listOf(Color.Transparent, tint.copy(alpha = 0.40f), Color.Transparent),
                                startX = cx - bw / 2f, endX = cx + bw / 2f
                            )
                        )
                    }
                    drawRect(glow)
                    drawContent()
                    // Rim is inset by half a stroke so the whole line stays inside the clip.
                    drawIntoCanvas { canvas ->
                        canvas.saveLayer(Rect(0f, 0f, w, h), Paint())
                        drawRoundRect(
                            brush = rim,
                            topLeft = Offset(sw / 2f, sw / 2f),
                            size = Size(w - sw, h - sw),
                            cornerRadius = CornerRadius(cr - sw / 2f),
                            style = Stroke(sw)
                        )
                        drawRoundRect(
                            brush = lip,
                            topLeft = Offset(sw, sw),
                            size = Size(w - sw * 2, h - sw * 2),
                            cornerRadius = CornerRadius(cr - sw),
                            style = Stroke(sw * 1.4f)
                        )
                        drawRect(sideMask, blendMode = BlendMode.DstIn)
                        canvas.restore()
                    }
                }
            },
        content = content
    )
}

/** Second reflection colour: the tint pushed toward violet, like the purple wallpaper in the references. */
fun glassTint2(tint: Color): Color = lerp(tint, Color(0xFF6A4BC0), 0.5f)

/**
 * Most vivid colour of an artwork bitmap (16×16 downsample, weighted by saturation × brightness).
 * Used to tint the music card so it picks up the album's colours.
 */
@Composable
fun rememberDominantColor(bitmap: Bitmap?, fallback: Color): Color = remember(bitmap, fallback) {
    if (bitmap == null) return@remember fallback
    runCatching {
        val src = if (bitmap.config == Bitmap.Config.HARDWARE) bitmap.copy(Bitmap.Config.ARGB_8888, false) else bitmap
        val small = Bitmap.createScaledBitmap(src, 16, 16, true)
        val px = IntArray(16 * 16)
        small.getPixels(px, 0, 16, 0, 0, 16, 16)
        val hsv = FloatArray(3)
        var r = 0.0; var g = 0.0; var b = 0.0; var total = 0.0
        for (c in px) {
            android.graphics.Color.colorToHSV(c, hsv)
            val wgt = (hsv[1] * hsv[2]).toDouble() + 0.02
            r += android.graphics.Color.red(c) * wgt
            g += android.graphics.Color.green(c) * wgt
            b += android.graphics.Color.blue(c) * wgt
            total += wgt
        }
        if (total <= 0.0) fallback
        else Color((r / total).toInt().coerceIn(0, 255), (g / total).toInt().coerceIn(0, 255), (b / total).toInt().coerceIn(0, 255))
    }.getOrDefault(fallback)
}
