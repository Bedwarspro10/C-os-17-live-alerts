package com.livealerts.capsule.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.os.Build
import android.os.SystemClock
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import androidx.annotation.RequiresApi
import com.livealerts.capsule.R
import kotlin.math.max
import kotlin.math.min

/**
 * App-hosted adaptation of the plugin's MultiLightDrawable (`component/light/f.java` + `g.java`).
 * The AGSL body in res/raw is extracted verbatim from the ColorOS 17 plugin's RuntimeShader.
 * OEM ViewRootManager / Drawable lifetime code is deliberately replaced with a regular View.
 */
class MultiLightCardBackground @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null
) : View(context, attrs) {
    private val density = resources.displayMetrics.density
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = density
        color = Color.argb(0x33, 0x95, 0x95, 0x95)
    }
    private var accent = Color.WHITE
    private var cornerRadius = 26f * density
    private var frameTime = 0L
    private var circleRadius = 2000f
    private val circlePulseDurationMs = 1_667L // (repeat=1 × 1000ms) / (speed .6 × 1000)
    private var runtime: RuntimeShader? = null
    private var source: String? = null

    fun setArtworkColor(color: Int) {
        if (accent != color) {
            accent = color
            updateShader()
            invalidate()
        }
    }

    /** Start the native one-shot artwork-centred ripple once per new media artwork. */
    fun triggerArtworkPulse() {
        restartCirclePulse()
        invalidate()
    }

    fun setCornerRadiusDp(radius: Float) {
        cornerRadius = radius * density
        updateShader()
        invalidate()
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        frameTime = SystemClock.uptimeMillis()
        circleRadius = 2000f
        if (Build.VERSION.SDK_INT >= 33) {
            runCatching { runtime = RuntimeShader(readShaderSource()) }
            updateShader()
            // ColorOS's circle animation is a one-shot 1.667s linear pulse for repeat=1;
            // it is restarted when album artwork/media color changes, not looped forever.
            startFrameLoop()
        }
    }

    override fun onDetachedFromWindow() {
        removeCallbacks(frameTicker)
        super.onDetachedFromWindow()
    }

    private val frameTicker = object : Runnable {
        override fun run() {
            if (!isAttachedToWindow || Build.VERSION.SDK_INT < 33) return
            val elapsed = (SystemClock.uptimeMillis() - frameTime).coerceAtLeast(0L)
            val fraction = (elapsed.toFloat() / circlePulseDurationMs).coerceIn(0f, 1f)
            circleRadius = 2000f + (200f - 2000f) * fraction
            runtime?.let { shader ->
                runCatching {
                    val circle = floatArrayOf(
                        38f * density - width * 0.5f,
                        38f * density - height * 0.5f,
                        0.6f, 1000f, 0.5f,
                        1f, 1f, 1f, 0.1f, -1f, 700f, 0f, circleRadius, 50f
                    )
                    shader.setFloatUniform("u_circleArray", circle)
                }
            }
            invalidate()
            if (elapsed < circlePulseDurationMs) postOnAnimation(this)
        }
    }

    private fun startFrameLoop() {
        removeCallbacks(frameTicker)
        if (isAttachedToWindow && Build.VERSION.SDK_INT >= 33) postOnAnimation(frameTicker)
    }

    private fun restartCirclePulse() {
        frameTime = SystemClock.uptimeMillis()
        circleRadius = 2000f
        if (isAttachedToWindow && Build.VERSION.SDK_INT >= 33) startFrameLoop()
    }

    private fun readShaderSource(): String {
        source?.let { return it }
        return resources.openRawResource(R.raw.seedling_multilight)
            .bufferedReader().use { it.readText() }.also { source = it }
    }

    private fun updateShader() {
        val shader = runtime ?: return
        if (width <= 0 || height <= 0) return
        val w = width.toFloat()
        val h = height.toFloat()
        val density = resources.displayMetrics.density
        // The plugin fills these four corner radii from a proprietary COUI shape profile
        // (`heytap.log.strategy.f.H`). That provider is not included in the APK source dump;
        // use the app card's 26.6dp shape fallback while keeping the shader's SDF math verbatim.
        val corner = 26.6f * density
        val common = floatArrayOf(
            w, h, 0f, 0f, w, h,
            corner, corner, corner, corner,
            3f, 0f
        )
        val red = Color.red(accent) / 255f
        val green = Color.green(accent) / 255f
        val blue = Color.blue(accent) / 255f

        // Exact MultiLightDrawable defaults, then the values applied by k.r (the native
        // MediaPlayerSection bottom inner-shadow preset). MultiLightDrawable.f() scales the
        // fade distance and bottom offset against the actual view bounds; mirror that math.
        val shadow = floatArrayOf(
            0.20f, 1.0f, red, green, blue,
            80f * (w + h) / (1159f + 497f),
            0f,
            -(100f * h / 497f),
            1.10f, 1.40f, 0.30f,
            red, green, blue,
            0f, 1f
        )

        // Exact MediaPlayerSection outline preset i.u: its fade tuple is
        // (0.20, 0.30, 0.25, 0.15), not the generic directional outline fallback.
        // Both endpoint colors are the artwork-derived media color.
        val edge = floatArrayOf(
            red, green, blue, red, green, blue,
            2f, 20f, 2f, 4f, 0.30f, 0.25f,
            0.20f, 0.30f, 0.25f, 0.15f,
            1.5f, 0.60f, 0f, 0f
        )

        // Exact MultiLight circle defaults + b.e (speed=.6, frequency=1000, fade=1000).
        // MediaPlayerSection uses PositionEnum.SPECIFIED at the album-art centre (16+22dp).
        val circle = floatArrayOf(
            38f * density - w * 0.5f,
            38f * density - h * 0.5f,
            0.6f, 1000f, 0.5f,
            1f, 1f, 1f, 0.1f, -1f, 700f, 0f, circleRadius, 50f
        )
        runCatching {
            shader.setIntUniform("u_cornerType", 2)
            shader.setFloatUniform("u_commonArray", common)
            shader.setFloatUniform("u_shadow", 1f)
            shader.setFloatUniform("u_shadowArray", shadow)
            shader.setFloatUniform("u_edge", 1f)
            shader.setFloatUniform("u_edgeArray", edge)
            shader.setFloatUniform("u_circle", 1f)
            shader.setFloatUniform("u_circleArray", circle)
        }
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        updateShader()
        if (Build.VERSION.SDK_INT >= 33 && isAttachedToWindow) startFrameLoop()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val shader = runtime
        if (Build.VERSION.SDK_INT >= 33 && shader != null && width > 0 && height > 0) {
            runCatching {
                // g.c() seeds u_time with (frequency*3)/(speed*4000), then advances for the
                // finite circle pulse. Once the one-shot animation ends, the final frame holds.
                val elapsed = (SystemClock.uptimeMillis() - frameTime).coerceAtLeast(0L)
                shader.setFloatUniform("u_time", 1.25f + elapsed / 1000f)
                paint.shader = shader
                canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), paint)
            }.onFailure { drawFallback(canvas) }
            paint.shader = null
        } else {
            drawFallback(canvas)
        }
        val inset = density * 0.5f
        canvas.drawRoundRect(inset, inset, width - inset, height - inset, cornerRadius, cornerRadius, borderPaint)
    }

    private fun drawFallback(canvas: Canvas) {
        val cx = width * 0.16f
        val cy = height * 0.5f
        paint.shader = RadialGradient(
            cx, cy, max(width, height) * 0.8f,
            intArrayOf((accent and 0x00FFFFFF) or 0x30000000, Color.TRANSPARENT),
            floatArrayOf(0f, 1f), Shader.TileMode.CLAMP
        )
        canvas.drawRoundRect(0f, 0f, width.toFloat(), height.toFloat(), cornerRadius, cornerRadius, paint)
        paint.shader = null
    }
}

/**
 * Horizontal-only seek control adapted from plugin DirectionAwareSeekBar + ConicLight host.
 * Its shader (`seedling_conic_light.agsl`) is the verbatim SpreadLight AGSL in plugin b.java.
 */
class SeedlingConicSeekBar @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null
) : View(context, attrs) {
    private val density = resources.displayMetrics.density
    private val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(0x26, 255, 255, 255) }
    private val progressPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private var shader: RuntimeShader? = null
    private var shaderSource: String? = null
    private var accentColor: Int = Color.WHITE
    private var durationMs: Long = 0L
    private var positionMs: Long = 0L
    private var seekable = false
    private var lightAlpha = 0f
    private var lightAnimator: android.animation.ValueAnimator? = null
    private var dragging = false
    private var downX = 0f
    private var downY = 0f
    private var lastX = 0f
    var onSeek: ((Long) -> Unit)? = null

    fun setArtworkColor(color: Int) {
        accentColor = color
        progressPaint.color = color
        updateShaderUniforms()
        invalidate()
    }

    fun setTrackPosition(position: Long, duration: Long, canSeek: Boolean) {
        positionMs = position.coerceAtLeast(0L)
        durationMs = duration.coerceAtLeast(0L)
        seekable = canSeek && durationMs > 0L
        // ConicLight is a visual effect controlled by the plugin feature flag, not by the
        // user's seek permission. Keep the glow on a valid progress track even when seeking
        // is disabled; only touch handling follows seekable.
        animateLight(if (durationMs > 0L) 1f else 0f)
        updateShaderUniforms()
        invalidate()
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        if (Build.VERSION.SDK_INT >= 33) {
            runCatching { shader = RuntimeShader(readShaderSource()) }
            updateShaderUniforms()
            animateLight(if (durationMs > 0L) 1f else 0f)
        }
    }

    override fun onDetachedFromWindow() {
        lightAnimator?.cancel()
        lightAnimator = null
        super.onDetachedFromWindow()
    }

    private fun animateLight(target: Float) {
        if (lightAlpha == target) return
        lightAnimator?.cancel()
        lightAnimator = android.animation.ValueAnimator.ofFloat(lightAlpha, target).apply {
            duration = if (target > lightAlpha) 80L else 300L
            addUpdateListener {
                lightAlpha = it.animatedValue as Float
                invalidate()
            }
            start()
        }
    }

    private fun readShaderSource(): String {
        shaderSource?.let { return it }
        return resources.openRawResource(R.raw.seedling_conic_light)
            .bufferedReader().use { it.readText() }.also { shaderSource = it }
    }

    private fun updateShaderUniforms() {
        val s = shader ?: return
        if (width <= 0 || height <= 0) return
        val densityValue = resources.displayMetrics.density
        val radius = (densityValue * 64f).coerceIn(10f, 2000f)
        val progressX = if (durationMs > 0L) width * (positionMs.toFloat() / durationMs).coerceIn(0f, 1f) else 0f
        val rgbR = Color.red(accentColor).toFloat()
        val rgbG = Color.green(accentColor).toFloat()
        val rgbB = Color.blue(accentColor).toFloat()
        runCatching {
            s.setFloatUniform("u_resolution", width.toFloat(), height.toFloat())
            s.setFloatUniform("u_density", densityValue.coerceIn(0f, 10f))
            s.setFloatUniform("u_alpha", lightAlpha)
            s.setFloatUniform("Anti", 2f)
            s.setFloatUniform("u_rectPos", progressX, height * 0.5f)
            s.setFloatUniform("is_RTL", if (layoutDirection == LAYOUT_DIRECTION_RTL) 1f else 0f)
            s.setFloatUniform("u_spotRadius", radius)
            // The plugin's ProgressConicLight visible-state map (coniclight/a.d), not
            // the shader constructor's dormant defaults: this is the profile selected when
            // MediaPlayerSection enables the ConicLight treatment.
            s.setFloatUniform("u_alpha1", 0.639f)
            s.setFloatUniform("u_alpha2", 0.999f)
            // The plugin passes the artwork-derived C0844a color via setConicLightColor().
            // Keep both endpoints on that same media color; do not invent a second hue.
            s.setFloatUniform("u_startColor", rgbR, rgbG, rgbB)
            s.setFloatUniform("u_endColor", rgbR, rgbG, rgbB)
            s.setFloatUniform("u_height", 0.4f)
            s.setFloatUniform("u_height2", 0.6f)
            s.setFloatUniform("u_heightFalloff", 0.8f)
            s.setFloatUniform("w0", 0.026f)
            s.setFloatUniform("coneK", 0.349f)
            s.setFloatUniform("second_coneK", 0.175f)
            s.setFloatUniform("axialFalloff", 1.2f)
            s.setFloatUniform("radialFalloff", 1.74f)
        }
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        updateShaderUniforms()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (width <= 0 || height <= 0) return
        val cy = height * 0.5f
        val trackHeight = 6f * density
        val playedHeight = 4f * density
        val left = 0f
        val right = width.toFloat()
        val ratio = if (durationMs > 0L) (positionMs.toFloat() / durationMs).coerceIn(0f, 1f) else 0f
        val played = right * ratio
        canvas.drawRoundRect(left, cy - trackHeight / 2, right, cy + trackHeight / 2, trackHeight / 2, trackHeight / 2, trackPaint)
        if (played > 0f) {
            progressPaint.color = accentColor
            canvas.drawRoundRect(left, cy - playedHeight / 2, played, cy + playedHeight / 2, playedHeight / 2, playedHeight / 2, progressPaint)
        }
        val runtime = shader
        if (Build.VERSION.SDK_INT >= 33 && runtime != null && played > 0f) {
            runCatching {
                runtime.setFloatUniform("u_rectPos", played, cy)
                runtime.setFloatUniform("u_alpha", lightAlpha)
                glowPaint.shader = runtime
                canvas.drawRect(0f, 0f, right, height.toFloat(), glowPaint)
            }
            glowPaint.shader = null
        } else if (played > 0f) {
            glowPaint.shader = RadialGradient(
                played, cy, 22f * density,
                intArrayOf((accentColor and 0x00FFFFFF) or 0xB0000000, Color.TRANSPARENT),
                floatArrayOf(0f, 1f), Shader.TileMode.CLAMP
            )
            canvas.drawCircle(played, cy, 22f * density, glowPaint)
            glowPaint.shader = null
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (!seekable || width <= 0) return false
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                downX = event.x; downY = event.y; lastX = event.x; dragging = false
                parent?.requestDisallowInterceptTouchEvent(false)
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                val dx = event.x - downX
                val dy = event.y - downY
                if (!dragging && kotlin.math.abs(dx) > kotlin.math.abs(dy) && kotlin.math.abs(dx) > 3f * density) {
                    dragging = true
                    parent?.requestDisallowInterceptTouchEvent(true)
                }
                if (dragging) {
                    lastX = event.x
                    positionMs = (durationMs * (event.x / width).coerceIn(0f, 1f)).toLong()
                    updateShaderUniforms()
                    invalidate()
                }
                return true
            }
            MotionEvent.ACTION_UP -> {
                if (dragging) {
                    val target = (durationMs * (lastX / width).coerceIn(0f, 1f)).toLong()
                    onSeek?.invoke(target)
                    parent?.requestDisallowInterceptTouchEvent(false)
                    dragging = false
                    performClick()
                } else {
                    // The OEM seekbar accepts a direct track tap as well as a drag.
                    val dx = event.x - downX
                    val dy = event.y - downY
                    if (kotlin.math.abs(dx) <= 8f * density && kotlin.math.abs(dy) <= 8f * density) {
                        val target = (durationMs * (event.x / width).coerceIn(0f, 1f)).toLong()
                        positionMs = target
                        invalidate()
                        onSeek?.invoke(target)
                        performClick()
                    }
                }
                return true
            }
            MotionEvent.ACTION_CANCEL -> {
                dragging = false
                parent?.requestDisallowInterceptTouchEvent(false)
                return true
            }
        }
        return true
    }

    override fun performClick(): Boolean {
        super.performClick()
        return true
    }
}
