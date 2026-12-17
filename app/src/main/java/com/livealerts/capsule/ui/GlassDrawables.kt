package com.livealerts.capsule.ui

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorFilter
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.RadialGradient
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.drawable.Drawable

/**
 * Frosted-glass background drawable (smoke at the top -> translucent glass at the bottom)
 * with an optional dynamic radial color wash reflecting album artwork or app accent.
 *
 * Designed to be rendered in place and updated via [update] on playback/state changes.
 */
class FrostedGlassDrawable(
    private val density: Float,
    private val cornerRadiusDp: Float = 26.6f
) : Drawable() {
    private val radius = cornerRadiusDp * density
    private val boundsRect = RectF()
    private val roundRectPath = Path()
    private val basePaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val accentPaint = Paint(Paint.ANTI_ALIAS_FLAG)

    private var blurActive: Boolean = true
    private var backdropBlur: Drawable? = null

    fun setBackdropBlur(d: Drawable?) { backdropBlur = d; invalidateSelf() }
    private var accentColor: Int = Color.TRANSPARENT

    fun update(blurActive: Boolean, accentColor: Int) {
        if (this.blurActive != blurActive || this.accentColor != accentColor) {
            this.blurActive = blurActive
            this.accentColor = accentColor
            updateGradients()
            invalidateSelf()
        }
    }

    override fun onBoundsChange(bounds: Rect) {
        super.onBoundsChange(bounds)
        boundsRect.set(bounds)
        roundRectPath.reset()
        roundRectPath.addRoundRect(boundsRect, radius, radius, Path.Direction.CW)
        updateGradients()
    }

    private fun updateGradients() {
        val w = boundsRect.width()
        val h = boundsRect.height()
        if (w <= 0f || h <= 0f) return

        val startColor = if (blurActive) 0xE60B0B0D.toInt() else 0xF50B0B0D.toInt()
        val midColor = if (blurActive) 0x99121216.toInt() else 0xD0121216.toInt()
        val endColor = if (blurActive) 0x381A1A20.toInt() else 0x701A1A20.toInt()

        basePaint.shader = LinearGradient(
            0f, boundsRect.top,
            0f, boundsRect.bottom,
            intArrayOf(startColor, midColor, endColor),
            floatArrayOf(0f, 0.45f, 1f),
            Shader.TileMode.CLAMP
        )

        if (Color.alpha(accentColor) > 0) {
            val washAlpha = if (blurActive) 0.22f else 0.30f
            val washColor = Color.argb(
                (Color.alpha(accentColor) * washAlpha).toInt().coerceIn(0, 255),
                Color.red(accentColor),
                Color.green(accentColor),
                Color.blue(accentColor)
            )
            accentPaint.shader = RadialGradient(
                boundsRect.left + w * 0.85f, boundsRect.bottom,
                w * 0.75f,
                washColor,
                Color.TRANSPARENT,
                Shader.TileMode.CLAMP
            )
        } else {
            accentPaint.shader = null
        }
    }

    override fun draw(canvas: Canvas) {
        val w = boundsRect.width()
        val h = boundsRect.height()
        if (w <= 0f || h <= 0f) return

        val save = canvas.save()
        canvas.clipPath(roundRectPath)

        backdropBlur?.let { it.setBounds(bounds.left, bounds.top, bounds.right, bounds.bottom); it.draw(canvas) }
        canvas.drawRect(boundsRect, basePaint)
        if (accentPaint.shader != null) {
            canvas.drawRect(boundsRect, accentPaint)
        }

        canvas.restoreToCount(save)
    }

    override fun setAlpha(alpha: Int) {
        basePaint.alpha = alpha
        accentPaint.alpha = alpha
        invalidateSelf()
    }

    override fun setColorFilter(colorFilter: ColorFilter?) {
        basePaint.colorFilter = colorFilter
        accentPaint.colorFilter = colorFilter
        invalidateSelf()
    }

    @Deprecated("Deprecated in Java")
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
}

/**
 * 1dp specular rim highlight drawable drawn over the card content to provide
 * realistic glass light reflection along the card contours.
 */
class GlassRimDrawable(
    private val density: Float,
    private val cornerRadiusDp: Float = 26.6f
) : Drawable() {
    private val strokeWidth = 1f * density
    private val radius = cornerRadiusDp * density
    private val boundsRect = RectF()
    private val strokeRect = RectF()
    private val strokePath = Path()
    private val rimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = this@GlassRimDrawable.strokeWidth
    }
    private val lipPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = this@GlassRimDrawable.strokeWidth * 1.2f
    }

    override fun onBoundsChange(bounds: Rect) {
        super.onBoundsChange(bounds)
        boundsRect.set(bounds)
        val half = strokeWidth / 2f
        strokeRect.set(bounds.left + half, bounds.top + half, bounds.right - half, bounds.bottom - half)
        val r = (radius - half).coerceAtLeast(0f)
        strokePath.reset()
        strokePath.addRoundRect(strokeRect, r, r, Path.Direction.CW)

        val w = boundsRect.width()
        val h = boundsRect.height()
        if (w > 0f && h > 0f) {
            rimPaint.shader = LinearGradient(
                boundsRect.left, boundsRect.top,
                boundsRect.right, boundsRect.bottom,
                intArrayOf(0x66FFFFFF.toInt(), 0x1AFFFFFF.toInt(), 0x4DFFFFFF.toInt()),
                floatArrayOf(0f, 0.5f, 1f),
                Shader.TileMode.CLAMP
            )
            lipPaint.shader = LinearGradient(
                0f, boundsRect.top,
                0f, boundsRect.top + h * 0.35f,
                intArrayOf(0x40FFFFFF.toInt(), Color.TRANSPARENT),
                floatArrayOf(0f, 1f),
                Shader.TileMode.CLAMP
            )
        }
    }

    override fun draw(canvas: Canvas) {
        if (strokeRect.width() <= 0f || strokeRect.height() <= 0f) return
        canvas.drawPath(strokePath, rimPaint)
        canvas.drawPath(strokePath, lipPaint)
    }

    override fun setAlpha(alpha: Int) {
        rimPaint.alpha = alpha
        lipPaint.alpha = alpha
        invalidateSelf()
    }

    override fun setColorFilter(colorFilter: ColorFilter?) {
        rimPaint.colorFilter = colorFilter
        lipPaint.colorFilter = colorFilter
        invalidateSelf()
    }

    @Deprecated("Deprecated in Java")
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
}
