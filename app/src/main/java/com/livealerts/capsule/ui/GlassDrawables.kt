package com.livealerts.capsule.ui

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorFilter
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RadialGradient
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.drawable.Drawable

/**
 * How much of the glass rim survives on the left and right edges (0 = none, 1 = full). The glow lives on the
 * top and bottom edges only; raise this if you want a hairline back on the sides.
 */
const val SideRimAlpha = 0f

/**
 * Corner radius of the Seedling music card, in dp. The OEM card is 1159 px wide with 70 px corners at a 328 dp
 * design width, i.e. 70 * 328 / 1159 = 19.8 dp (the old 26.6 dp was too round).
 */
const val SeedlingCardRadiusDp = 19.8f

/** The backdrop-blur region is kept this far inside the card edge. */
const val BlurInsetDp = 1.5f

/**
 * Frosted-glass background of the Seedling card, matched to the real ColorOS 17 card:
 *  - pure black at the top that stays black for the first third,
 *  - then it slowly thins out into translucent dark glass over a heavy backdrop blur,
 *  - a faint white frost toward the bottom,
 *  - a soft tint of the artwork colour (the OEM `bgColor`, about 10 %), strongest at the bottom.
 *
 * Rendered in place and updated via [update] on playback/state changes.
 */
class FrostedGlassDrawable(
    private val density: Float,
    private val cornerRadiusDp: Float = SeedlingCardRadiusDp
) : Drawable() {
    private val radius = cornerRadiusDp * density
    private val boundsRect = RectF()
    private val shapePath = Path()
    private val basePaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val frostPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val accentPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val tintPaint = Paint(Paint.ANTI_ALIAS_FLAG)

    private var blurActive: Boolean = true
    private var backdropBlur: Drawable? = null

    fun setBackdropBlur(d: Drawable?) { backdropBlur = d; invalidateSelf() }

    // OEM two-layer material (set by the host view). When the OEM compositor path made the blur drawable it already
    // applies bottomLayer + topLayer with ColorDodge/Overlay, otherwise the two layers are painted source-over.
    private var material: com.livealerts.capsule.util.OplusMaterial.Spec? = null
    private val materialRect = RectF()
    fun setMaterial(spec: com.livealerts.capsule.util.OplusMaterial.Spec?) {
        val cur = material
        if (cur === spec) return
        if (cur != null && spec != null && cur.topLayer == spec.topLayer &&
            cur.bottomLayer == spec.bottomLayer && cur.blendMode == spec.blendMode) return
        material = spec
        invalidateSelf()
    }

    // Static artwork blur from the OEM libgaussgraphic.so; shown under the material when no live backdrop blur exists.
    private var artworkBlur: android.graphics.Bitmap? = null
    private val artworkPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    fun setArtworkBlur(b: android.graphics.Bitmap?) { artworkBlur = b; invalidateSelf() }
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
        SmoothShape.path(boundsRect.left, boundsRect.top, boundsRect.right, boundsRect.bottom, radius, 3f, shapePath)
        updateGradients()
    }

    private fun updateGradients() {
        val w = boundsRect.width()
        val h = boundsRect.height()
        if (w <= 0f || h <= 0f) return

        // Reference card: solid black for the first ~quarter, then a long slow thinning into clear glass.
        // Bottom is only ~40 % dark so the blurred wallpaper colours glow through (blobs clearly visible).
        val stops = floatArrayOf(0f, 0.26f, 0.42f, 0.60f, 0.80f, 1f)
        val colors = if (blurActive) {
            intArrayOf(0xFF000000.toInt(), 0xF8000000.toInt(), 0xE3040304.toInt(), 0xBF080709.toInt(), 0x94100E10.toInt(), 0x70161416.toInt())
        } else {
            intArrayOf(0xFF000000.toInt(), 0xFA000000.toInt(), 0xE6050405.toInt(), 0xC00A090B.toInt(), 0x9C121113.toInt(), 0x80181617.toInt())
        }
        basePaint.shader = LinearGradient(0f, boundsRect.top, 0f, boundsRect.bottom, colors, stops, Shader.TileMode.CLAMP)

        // Faint white frost that only appears in the lower half, so the glass reads as frosted, not just dark.
        frostPaint.shader = LinearGradient(
            0f, boundsRect.top + h * 0.50f, 0f, boundsRect.bottom,
            Color.TRANSPARENT, 0x1FFFFFFF, Shader.TileMode.CLAMP
        )

        if (Color.alpha(accentColor) > 0) {
            val r = Color.red(accentColor); val g = Color.green(accentColor); val b = Color.blue(accentColor)
            // OEM bgColor = artwork colour at ~10 %: a quiet overall tint that grows toward the bottom...
            tintPaint.shader = LinearGradient(
                0f, boundsRect.top + h * 0.30f, 0f, boundsRect.bottom,
                Color.argb(0, r, g, b), Color.argb(if (blurActive) 26 else 30, r, g, b), Shader.TileMode.CLAMP
            )
            // ...plus a soft pool of it along the bottom edge.
            accentPaint.shader = RadialGradient(
                boundsRect.left + w * 0.5f, boundsRect.bottom + h * 0.05f, w * 0.75f,
                Color.argb(if (blurActive) 46 else 52, r, g, b), Color.TRANSPARENT, Shader.TileMode.CLAMP
            )
        } else {
            tintPaint.shader = null
            accentPaint.shader = null
        }
    }

    override fun draw(canvas: Canvas) {
        val w = boundsRect.width()
        val h = boundsRect.height()
        if (w <= 0f || h <= 0f) return

        val save = canvas.save()
        canvas.clipPath(shapePath)

        backdropBlur?.let {
            // Inset so the (separately composited) blur region can never poke out past the glass edge as a light ring.
            val inset = (BlurInsetDp * density).toInt()
            it.setBounds(bounds.left + inset, bounds.top + inset, bounds.right - inset, bounds.bottom - inset)
            it.draw(canvas)
        }
        val mat = material
        val live = backdropBlur
        if (blurActive && mat != null) {
            if (live == null) {
                artworkBlur?.takeIf { !it.isRecycled }?.let { bmp ->
                    // center-crop the blurred artwork into the card
                    val s = maxOf(w / bmp.width, h / bmp.height)
                    val sw = bmp.width * s; val sh = bmp.height * s
                    val dst = RectF(boundsRect.centerX() - sw / 2f, boundsRect.centerY() - sh / 2f,
                        boundsRect.centerX() + sw / 2f, boundsRect.centerY() + sh / 2f)
                    canvas.drawBitmap(bmp, null, dst, artworkPaint)
                }
            }
            if (!com.livealerts.capsule.util.BackdropBlur.hasOemMaterial(live)) {
                materialRect.set(boundsRect)
                com.livealerts.capsule.util.OplusMaterial.drawFallbackLayers(canvas, materialRect, mat)
            }
        } else {
            canvas.drawRect(boundsRect, basePaint)
            canvas.drawRect(boundsRect, frostPaint)
        }
        if (tintPaint.shader != null) canvas.drawRect(boundsRect, tintPaint)
        if (accentPaint.shader != null) canvas.drawRect(boundsRect, accentPaint)

        canvas.restoreToCount(save)
    }

    override fun setAlpha(alpha: Int) {
        basePaint.alpha = alpha
        frostPaint.alpha = alpha
        accentPaint.alpha = alpha
        tintPaint.alpha = alpha
        invalidateSelf()
    }

    override fun setColorFilter(colorFilter: ColorFilter?) {
        basePaint.colorFilter = colorFilter
        frostPaint.colorFilter = colorFilter
        accentPaint.colorFilter = colorFilter
        tintPaint.colorFilter = colorFilter
        invalidateSelf()
    }

    @Deprecated("Deprecated in Java")
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
}

/**
 * 1dp specular rim drawn over the card content, following the same smooth contour as the glass. It fades out
 * toward the left/right edges (see [SideRimAlpha]) so the light lives on the top and bottom edges.
 */
class GlassRimDrawable(
    private val density: Float,
    private val cornerRadiusDp: Float = SeedlingCardRadiusDp
) : Drawable() {
    private val strokeWidth = 1f * density
    private val radius = cornerRadiusDp * density
    private val boundsRect = RectF()
    private val strokePath = Path()
    private val rimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = this@GlassRimDrawable.strokeWidth
    }
    private val lipPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = this@GlassRimDrawable.strokeWidth * 1.2f
    }
    // Horizontal mask: full strength across the middle, fading toward the left/right edges.
    private val maskPaint = Paint().apply { xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_IN) }

    override fun onBoundsChange(bounds: Rect) {
        super.onBoundsChange(bounds)
        boundsRect.set(bounds)
        val half = strokeWidth / 2f
        SmoothShape.path(
            bounds.left + half, bounds.top + half, bounds.right - half, bounds.bottom - half,
            (radius - half).coerceAtLeast(0f), 3f, strokePath
        )

        val w = boundsRect.width()
        val h = boundsRect.height()
        if (w > 0f && h > 0f) {
            rimPaint.shader = LinearGradient(
                0f, boundsRect.top,
                0f, boundsRect.bottom,
                intArrayOf(0x2EFFFFFF, 0x00FFFFFF, 0x00FFFFFF, 0x3DFFFFFF),
                floatArrayOf(0f, 0.28f, 0.68f, 1f),
                Shader.TileMode.CLAMP
            )
            lipPaint.shader = LinearGradient(
                0f, boundsRect.top,
                0f, boundsRect.top + h * 0.35f,
                intArrayOf(0x1AFFFFFF, Color.TRANSPARENT),
                floatArrayOf(0f, 1f),
                Shader.TileMode.CLAMP
            )
            val fade = (radius * 1.4f / w).coerceIn(0.02f, 0.45f)
            val side = Color.argb((SideRimAlpha * 255f).toInt().coerceIn(0, 255), 0, 0, 0)
            maskPaint.shader = LinearGradient(
                boundsRect.left, 0f, boundsRect.right, 0f,
                intArrayOf(side, Color.BLACK, Color.BLACK, side),
                floatArrayOf(0f, fade, 1f - fade, 1f),
                Shader.TileMode.CLAMP
            )
        }
    }

    override fun draw(canvas: Canvas) {
        if (boundsRect.width() <= 0f || boundsRect.height() <= 0f) return
        val layer = canvas.saveLayer(boundsRect, null)
        canvas.drawPath(strokePath, rimPaint)
        canvas.drawPath(strokePath, lipPaint)
        canvas.drawRect(boundsRect, maskPaint)
        canvas.restoreToCount(layer)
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
