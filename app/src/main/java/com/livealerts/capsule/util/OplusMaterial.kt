package com.livealerts.capsule.util

import android.content.Context
import android.content.res.Configuration
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.view.View

/**
 * ColorOS 17 acrylic material: a blur plus a two-layer mix (bottomLayer + topLayer) whose blend mode is
 * ColorDodge in light mode and Overlay in dark mode.
 *
 * Every number here comes from the OEM files:
 *  - blur / blend constants ........ OplusBlurParam.java
 *  - light = ColorDodge, dark = Overlay, smooth weight, G2 corner type ... COUIBackgroundBlurBuilder.smali
 *  - top / bottom RGBA layers ...... NotificationBlurMixColorParams.smali (+ $HeadsUpCardBlurParams)
 * Layer mapping follows ViewBlurProxy.buildMotionBlurParam: setMaterialParams(mode, bottomLayer[], topLayer[]).
 */
object OplusMaterial {
    // OplusBlurParam
    const val BLUR_TYPE_FAST_KAWASE = 2
    const val BLUR_TYPE_GAUSSIAN = 4
    const val BLUR_BLEND_MODE_OVERLAY = 2
    const val BLUR_BLEND_MODE_COLORDODGE = 3
    const val BLUR_BLEND_MODE_GLOW_OVERLAY = 4
    const val BLUR_BLEND_MODE_GLOW_COLORDODGE = 5
    const val DEFAULT_SMOOTH_CORNER_WEIGHT = 2.0f
    // COUIBackgroundBlurBuilder.createBlurParams: setSmoothCornerType(1) when the view sub-SDK supports it.
    const val SMOOTH_CORNER_TYPE_G2 = 1

    /** Which SystemUI card family the colours are taken from. */
    enum class Card { NORMAL, CAPSULE, HEADS_UP }

    class Spec(val topLayer: Int, val bottomLayer: Int, val blendMode: Int) {
        val topFloats: FloatArray get() = toFloats(topLayer)
        val bottomFloats: FloatArray get() = toFloats(bottomLayer)
    }

    fun isDark(context: Context): Boolean =
        (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES

    fun isDark(view: View): Boolean = isDark(view.context)

    /** ViewBlurProxy.colorToFloatArray: [r, g, b, a] each /255. */
    fun toFloats(argb: Int): FloatArray = floatArrayOf(
        ((argb shr 16) and 0xFF) / 255f,
        ((argb shr 8) and 0xFF) / 255f,
        (argb and 0xFF) / 255f,
        ((argb ushr 24) and 0xFF) / 255f
    )

    /** COUIBackgroundBlurBuilder: mode == -1 -> dark ? OVERLAY(2) : COLORDODGE(3). */
    fun defaultBlendMode(dark: Boolean): Int = if (dark) BLUR_BLEND_MODE_OVERLAY else BLUR_BLEND_MODE_COLORDODGE

    fun spec(card: Card, dark: Boolean): Spec = when (card) {
        // NormalCardMixedColorsLight / Dark: DEFAULT_LIGHT_TOP/BOTTOM, DEFAULT_DARK_TOP/BOTTOM
        Card.NORMAL ->
            if (dark) Spec(topLayer = 0x59404040, bottomLayer = 0x66737373, blendMode = defaultBlendMode(true))
            else Spec(topLayer = 0x19404040, bottomLayer = 0x4D737373, blendMode = defaultBlendMode(false))
        // CapsuleCardMixedColors: resolveCapsuleMixed*Layer only reads the Light pair (both #59595959).
        Card.CAPSULE -> Spec(topLayer = 0x59595959, bottomLayer = 0x59595959, blendMode = defaultBlendMode(dark))
        // HeadsUpCardBlurParams: light = white-font pair, dark = black-font pair; blend mode default 5 (GLOW_COLORDODGE).
        Card.HEADS_UP ->
            if (dark) Spec(topLayer = 0x80BFBFBF.toInt(), bottomLayer = 0xCC333333.toInt(), blendMode = BLUR_BLEND_MODE_GLOW_COLORDODGE)
            else Spec(topLayer = 0x8C595959.toInt(), bottomLayer = 0xFF333333.toInt(), blendMode = BLUR_BLEND_MODE_GLOW_COLORDODGE)
    }

    private val fallbackPaint = Paint()

    /**
     * Used only when the OEM compositor path ([BackdropBlur]) is unavailable and a plain AOSP backdrop blur is
     * underneath. Canvas blend modes cannot see the compositor's blur output, so the two layers are composited
     * source-over, bottom first, with the exact OEM RGBA values.
     */
    fun drawFallbackLayers(canvas: Canvas, bounds: RectF, spec: Spec) {
        fallbackPaint.color = spec.bottomLayer
        canvas.drawRect(bounds, fallbackPaint)
        fallbackPaint.color = spec.topLayer
        canvas.drawRect(bounds, fallbackPaint)
    }
}
