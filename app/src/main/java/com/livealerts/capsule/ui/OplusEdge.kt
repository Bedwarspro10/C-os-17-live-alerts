package com.livealerts.capsule.ui

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import com.livealerts.capsule.util.OplusMaterial

/**
 * Card edge light taken from the ColorOS 17 SystemUI parameter classes:
 *  - GradientStrokeLineParams values from NotificationGradientStrokeLineAdapter (Light / Dark / Capsule groups)
 *  - InnerShadowParams values from NotificationInnerShadowAdapter (Light / Dark / Capsule groups)
 *
 * Every number below is copied from the smali. The real effect is rendered by a native post-effect in the compositor
 * whose source is not available, so this is a Canvas approximation of it: the stroke alpha profile runs along the
 * vertical axis (near = top edge, far = bottom edge; "solid"/"fade" are lengths in dp), and the inner shadow is the
 * offset shadow from the top edge (range in px). The parameters that only exist inside the native shader
 * (transverse*, ratio, pow, mix, scale, no-offset shadow) are not used.
 */
object OplusEdge {
    class StrokeSpec(
        val color: Int,
        val verticalNearSolid: Float, val verticalNearFade: Float,
        val verticalFarSolid: Float, val verticalFarFade: Float,
        val alphaNear: Float, val alphaFar: Float,
        val groupAlpha: Float
    )

    class ShadowSpec(val color: Int, val offsetMaxAlpha: Float, val offsetRange: Float, val groupAlpha: Float)

    /** NotificationStrokeLineLight/DarkGroup (group alpha 0.8 / 0.5) and CapsuleStrokeLineGroup (0.7). */
    fun stroke(card: OplusMaterial.Card, dark: Boolean): StrokeSpec = when (card) {
        OplusMaterial.Card.CAPSULE ->
            StrokeSpec(0xFFFFFFFF.toInt(), 2f, 6f, 2f, 3f, 0.4f, 0.8f, 0.7f)
        else ->
            if (dark) StrokeSpec(0xA5FFFFFF.toInt(), 2f, 6f, 2f, 4f, 0.7f, 1.0f, 0.5f)
            else StrokeSpec(0xD8FFFFFF.toInt(), 2f, 6f, 2f, 4f, 0.5f, 0.7f, 0.8f)
    }

    /** NotificationInnerShadowLight/DarkGroup (0.8 / 0.05) and CapsuleInnerShadowGroup (1.0); shadow colour is white (-1). */
    fun innerShadow(card: OplusMaterial.Card, dark: Boolean): ShadowSpec = when (card) {
        OplusMaterial.Card.CAPSULE -> ShadowSpec(Color.WHITE, 0.1f, 80f, 1.0f)
        else ->
            if (dark) ShadowSpec(Color.WHITE, 1.0f, 36f, 0.05f)
            else ShadowSpec(Color.WHITE, 0.15f, 70f, 0.8f)
    }
}

/** Draws the OEM stroke + inner shadow for one card. Create once; call [update] when size or theme changes. */
class OplusEdgeRenderer(private val density: Float) {
    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 1f * density
    }
    private val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val shadowRect = RectF()
    private var w = 0f
    private var h = 0f

    val strokeWidthPx: Float get() = strokePaint.strokeWidth

    private fun withAlpha(argb: Int, a: Float): Int =
        Color.argb((a.coerceIn(0f, 1f) * 255f).toInt(), Color.red(argb), Color.green(argb), Color.blue(argb))

    fun update(width: Float, height: Float, stroke: OplusEdge.StrokeSpec, shadow: OplusEdge.ShadowSpec) {
        w = width; h = height
        if (w <= 0f || h <= 0f) return

        val base = Color.alpha(stroke.color) / 255f * stroke.groupAlpha
        val near = withAlpha(stroke.color, base * stroke.alphaNear)
        val far = withAlpha(stroke.color, base * stroke.alphaFar)
        val clear = withAlpha(stroke.color, 0f)
        val nSolid = (stroke.verticalNearSolid * density / h).coerceIn(0f, 1f)
        val nEnd = ((stroke.verticalNearSolid + stroke.verticalNearFade) * density / h).coerceIn(nSolid, 1f)
        val fSolid = (1f - stroke.verticalFarSolid * density / h).coerceIn(nEnd, 1f)
        val fStart = (1f - (stroke.verticalFarSolid + stroke.verticalFarFade) * density / h).coerceIn(nEnd, fSolid)
        strokePaint.shader = LinearGradient(
            0f, 0f, 0f, h,
            intArrayOf(near, near, clear, clear, far, far),
            floatArrayOf(0f, nSolid, nEnd, fStart, fSolid, 1f),
            Shader.TileMode.CLAMP
        )

        val top = withAlpha(shadow.color, shadow.offsetMaxAlpha * shadow.groupAlpha)
        val range = shadow.offsetRange.coerceAtMost(h)
        shadowRect.set(0f, 0f, w, range)
        shadowPaint.shader = LinearGradient(
            0f, 0f, 0f, range, top, withAlpha(shadow.color, 0f), Shader.TileMode.CLAMP
        )
    }

    /** [shape] is the card outline (clip for the inner shadow); [strokePath] is the same outline inset by half the stroke. */
    fun draw(canvas: Canvas, shape: Path, strokePath: Path) {
        if (w <= 0f || h <= 0f) return
        val save = canvas.save()
        canvas.clipPath(shape)
        canvas.drawRect(shadowRect, shadowPaint)
        canvas.restoreToCount(save)
        canvas.drawPath(strokePath, strokePaint)
    }
}
