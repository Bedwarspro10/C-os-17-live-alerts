package com.livealerts.capsule.ui

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ValueAnimator
import android.content.Context
import android.graphics.BlendMode
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RuntimeShader
import android.os.Build
import android.os.SystemClock
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import android.view.animation.LinearInterpolator
import android.view.animation.PathInterpolator
import com.livealerts.capsule.R
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.sin

/**
 * App host for ColorOS SystemUI MultiLightDrawable (OEM f.java/g.java).
 * AGSL is extracted verbatim from MultiLightShaderParams.AGSL_CODE; only the OPlus Drawable
 * and SystemUI ViewRoot integration are replaced by a normal Android View.
 */
class MultiLightCardBackground @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null
) : View(context, attrs) {
    private val density = resources.displayMetrics.density
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private var accent = Color.WHITE
    private var runtime: RuntimeShader? = null
    private var source: String? = null
    private var pulseStart = 0L
    private var pulseActive = false
    private var radius = 2000f

    // ---- interactive touch light (separate AGSL pass drawn over the OEM MultiLight output) ----
    private var touchRuntime: RuntimeShader? = null
    private val touchPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        if (Build.VERSION.SDK_INT >= 29) blendMode = BlendMode.PLUS
    }
    private var touchX = 0f
    private var touchY = 0f
    // The aura is drawn at a smoothed position that eases toward the finger, so it glides instead of jumping.
    private var shownX = 0f
    private var shownY = 0f
    private var touchActive = false
    private var touchIntensity = 0f
    private var touchAnimator: ValueAnimator? = null
    private var bloomX = 0f
    private var bloomY = 0f
    private var bloomProgress = 0f
    private var bloomActive = false
    private var bloomAnimator: ValueAnimator? = null
    private var scrubLevel = 0f
    private var scrubAnimator: ValueAnimator? = null

    /**
     * SeekBar scrubbing boost. While true the touch aura (driven by [onTouchPoint] with the thumb position)
     * grows wider and brighter; it eases back down when false. Part 1 touch/bloom behaviour is unchanged
     * when this is never called.
     */
    fun setScrubGlow(active: Boolean) {
        scrubAnimator?.cancel()
        val target = if (active) 1f else 0f
        if (scrubLevel == target) return
        scrubAnimator = ValueAnimator.ofFloat(scrubLevel, target).apply {
            duration = if (active) 140L else 380L
            interpolator = PathInterpolator(0.2f, 0f, 0f, 1f)
            addUpdateListener { scrubLevel = it.animatedValue as Float; invalidate() }
            start()
        }
    }

    /**
     * Spotlight under the finger. Call with active=true on ACTION_DOWN / ACTION_MOVE and active=false on
     * ACTION_UP / ACTION_CANCEL. Coordinates are in this view's local pixels. Intensity fades 0->1 over
     * 120 ms and 1->0 over 350 ms.
     */
    fun onTouchPoint(x: Float, y: Float, active: Boolean) {
        touchX = x
        touchY = y
        if (active) {
            if (!touchActive) {
                touchActive = true
                shownX = x
                shownY = y
                animateTouchIntensity(1f, 160L)
            }
            invalidate()
        } else if (touchActive) {
            touchActive = false
            animateTouchIntensity(0f, 420L)
        }
    }

    /** Drops any touch light immediately (card closed, view detached, touch stream lost). */
    fun clearTouchLight() {
        touchActive = false
        touchAnimator?.cancel(); touchAnimator = null
        touchIntensity = 0f
        invalidate()
    }

    /**
     * Soft light wave from (x, y): a wide, feathered gradient that rolls out sideways across the card and fades.
     * No disc, no rim, no circle. 0 -> 1 over 650 ms.
     */
    fun onTapBloom(x: Float, y: Float) {
        bloomAnimator?.cancel()
        bloomX = x
        bloomY = y
        bloomProgress = 0f
        bloomActive = true
        bloomAnimator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 650L
            interpolator = PathInterpolator(0.2f, 0f, 0.2f, 1f)
            addUpdateListener { bloomProgress = it.animatedValue as Float; invalidate() }
            addListener(object : AnimatorListenerAdapter() {
                override fun onAnimationEnd(animation: Animator) {
                    if (bloomAnimator === animation) {
                        bloomActive = false
                        bloomProgress = 0f
                        invalidate()
                    }
                }
            })
            start()
        }
    }

    private fun animateTouchIntensity(target: Float, durationMs: Long) {
        touchAnimator?.cancel()
        val from = touchIntensity
        if (from == target) return
        touchAnimator = ValueAnimator.ofFloat(from, target).apply {
            duration = durationMs
            interpolator = LinearInterpolator()
            addUpdateListener { touchIntensity = it.animatedValue as Float; invalidate() }
            start()
        }
    }

    private fun drawTouchLight(canvas: Canvas) {
        val s = touchRuntime ?: return
        // Bell-shaped envelope: the wave swells in and melts away.
        val env = if (bloomActive) sin(Math.PI.toFloat() * bloomProgress.coerceIn(0f, 1f)) else 0f
        if (touchIntensity <= 0.002f && env <= 0.002f) return

        // Ease the aura toward the finger; keep animating until it has caught up.
        val k = 0.38f
        shownX += (touchX - shownX) * k
        shownY += (touchY - shownY) * k
        if (touchIntensity > 0.002f && (abs(touchX - shownX) > 0.5f || abs(touchY - shownY) > 0.5f)) {
            postInvalidateOnAnimation()
        }

        val eased = 1f - (1f - bloomProgress) * (1f - bloomProgress)
        // How far the wave front has travelled sideways, and how soft its edge is.
        val spread = width * 0.95f * eased + 24f * density
        val sigma = 54f * density + 30f * density * eased
        val r = 0.72f + 0.28f * Color.red(accent) / 255f
        val g = 0.72f + 0.28f * Color.green(accent) / 255f
        val b = 0.72f + 0.28f * Color.blue(accent) / 255f
        runCatching {
            s.setFloatUniform("u_touch", shownX, shownY)
            s.setFloatUniform("u_intensity", touchIntensity.coerceIn(0f, 1f) * (1f + 0.6f * scrubLevel))
            s.setFloatUniform("u_auraRadius", 96f * density * (1f + 0.35f * scrubLevel))
            s.setFloatUniform("u_bloomCenter", bloomX, bloomY)
            s.setFloatUniform("u_bloomEnv", env)
            s.setFloatUniform("u_waveSpread", spread)
            s.setFloatUniform("u_waveSigma", sigma)
            s.setFloatUniform("u_cardHeight", height.toFloat())
            s.setFloatUniform("u_color", r, g, b)
            touchPaint.shader = s
            canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), touchPaint)
        }
        touchPaint.shader = null
    }

    fun setArtworkColor(color: Int) {
        if (accent != color) { accent = color; updateUniforms(); invalidate() }
    }

    /** OEM setSpreadLightParam: finite 1.667-second artwork-centred pulse. */
    fun triggerArtworkPulse() {
        pulseStart = SystemClock.uptimeMillis()
        pulseActive = true
        radius = 2000f
        runtime?.setFloatUniform("u_circle", 1f)
        updateCircle()
        postInvalidateOnAnimation()
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        if (Build.VERSION.SDK_INT >= 33) {
            runCatching { runtime = RuntimeShader(readSource()) }
            runCatching { touchRuntime = RuntimeShader(TOUCH_AGSL) }
            updateUniforms()
        }
    }

    override fun onDetachedFromWindow() {
        pulseActive = false
        touchAnimator?.cancel(); touchAnimator = null
        bloomAnimator?.cancel(); bloomAnimator = null
        scrubAnimator?.cancel(); scrubAnimator = null; scrubLevel = 0f
        touchActive = false; touchIntensity = 0f
        bloomActive = false; bloomProgress = 0f
        super.onDetachedFromWindow()
    }

    private fun readSource(): String {
        source?.let { return it }
        return resources.openRawResource(R.raw.seedling_multilight).bufferedReader().use { it.readText() }
            .also { source = it }
    }

    // MultiLightDrawable.a(int, callback) writes Color.{red,green,blue}/255f.
    private fun rgb(c: Int) = floatArrayOf(Color.red(c) / 255f, Color.green(c) / 255f, Color.blue(c) / 255f)

    private fun updateUniforms() {
        val s = runtime ?: return
        if (width <= 0 || height <= 0) return
        val w = width.toFloat(); val h = height.toFloat()
        val art = rgb(accent)
        // Exact MultiLightShaderParams defaults from the OEM g() constructor. The SDF shader's
        // internal kMax=26.6 is separate from these four 70px corner radii.
        // The OEM preset is authored for a 1159 px wide card. Absolute pixel values (corner radius, edge line widths)
        // are scaled by the real card width so proportions stay identical on any density.
        val k = w / 1159f
        val corner = 70f * k
        val common = floatArrayOf(w, h, 0f, 0f, w, h, corner, corner, corner, corner, 3f, 0f)
        // k.r bottom inner-shadow preset. MediaPlayerSection constructs the model with both color
        // and subColor equal to the current artwork-derived color.
        val shadow = floatArrayOf(
            0.20f, 1f, art[0], art[1], art[2],
            80f * (w + h) / (1159f + 497f), 0f, -(100f * h / 497f),
            1.10f, 1.40f, 0.30f, art[0], art[1], art[2], 0f, 1f
        )
        // i.u is the exact MediaPlayerSection outline preset. Its MultiLightModel has a
        // null PositionEnum; s1.r clears fVar.g after applying i.u, so f.g() does NOT
        // overwrite the preset's raw fade tuple for this card. Keep the OEM values verbatim.
        val edge = floatArrayOf(
            art[0], art[1], art[2], art[0], art[1], art[2],
            2f * k, 20f * k, 2f * k, 4f * k, 0.30f, 0.25f,
            0.20f, 0.14f, 0.25f, 0.15f,
            1.5f, 0.60f, 0f, 0f
        )
        runCatching {
            s.setIntUniform("u_cornerType", 2)
            s.setFloatUniform("u_commonArray", common)
            s.setFloatUniform("u_shadow", 1f); s.setFloatUniform("u_shadowArray", shadow)
            s.setFloatUniform("u_edge", 1f); s.setFloatUniform("u_edgeArray", edge)
            s.setFloatUniform("u_circle", if (pulseActive) 1f else 0f)
            updateCircle()
        }
    }

    private fun updateCircle() {
        val s = runtime ?: return
        val circle = floatArrayOf(
            38f * density - width * 0.5f, 38f * density - height * 0.5f,
            0.6f, 1000f, 0.5f, 1f, 1f, 1f, 0.1f, -1f, 700f, 0f, radius, 50f
        )
        s.setFloatUniform("u_circleArray", circle)
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) { super.onSizeChanged(w, h, oldw, oldh); updateUniforms() }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val s = runtime
        if (Build.VERSION.SDK_INT >= 33 && s != null && width > 0 && height > 0) {
            if (pulseActive) {
                val elapsed = (SystemClock.uptimeMillis() - pulseStart).coerceAtLeast(0L)
                val t = (elapsed / 1666.6667f).coerceIn(0f, 1f)
                radius = 2000f + (200f - 2000f) * t
                updateCircle()
                if (elapsed >= 1667L) {
                    pulseActive = false
                    s.setFloatUniform("u_circle", 0f)
                } else postInvalidateOnAnimation()
            }
            runCatching {
                val elapsed = if (pulseStart == 0L) 0L else (SystemClock.uptimeMillis() - pulseStart).coerceAtLeast(0L)
                s.setFloatUniform("u_time", 1.25f + elapsed / 1000f)
                paint.shader = s
                // Additive: the OEM light only ever brightens the frosted glass underneath, so transparent areas
                // of the shader leave the card's smoke-to-glass gradient (and the blur behind it) untouched.
                paint.blendMode = BlendMode.SCREEN
                canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), paint)
            }
            paint.shader = null
            paint.blendMode = BlendMode.SRC_OVER
        }
        // RuntimeShader is API 33+. Below that there is simply no light: no fake gradient and no opaque fill,
        // the card's own glass drawable is what the user sees.
        if (Build.VERSION.SDK_INT >= 33 && width > 0 && height > 0) drawTouchLight(canvas)
    }

    private companion object {
        /**
         * Touch light, additive over the OEM MultiLight pass (the card's rounded outline clips it).
         * u_touch/u_intensity: soft radial aura. u_bloomCenter/u_bloomEnv/u_wave*: soft sideways light wave.
         */
        const val TOUCH_AGSL = """
            uniform float2 u_touch;
            uniform float u_intensity;
            uniform float u_auraRadius;
            uniform float2 u_bloomCenter;
            uniform float u_bloomEnv;
            uniform float u_waveSpread;
            uniform float u_waveSigma;
            uniform float u_cardHeight;
            uniform float3 u_color;

            half4 main(float2 p) {
                // Finger glow: very soft gaussian, follows the (smoothed) touch point.
                float dt = length(p - u_touch) / max(u_auraRadius, 1.0);
                float aura = exp(-dt * dt * 2.4) * (1.0 - smoothstep(1.0, 1.6, dt)) * u_intensity;

                // Tap wave: a feathered band that rolls out left and right from the tap, plus a calm warm core.
                // Vertical falloff is wide, so it reads as a soft gradient across the card, never a ring or disc.
                float dx = abs(p.x - u_bloomCenter.x);
                float dy = abs(p.y - u_bloomCenter.y);
                float sigma = max(u_waveSigma, 1.0);
                float front = exp(-pow(dx - u_waveSpread, 2.0) / (2.0 * sigma * sigma));
                float core = exp(-dx * dx / (2.0 * (u_waveSpread * 0.55 + sigma) * (u_waveSpread * 0.55 + sigma)));
                float vert = exp(-dy * dy / (2.0 * u_cardHeight * u_cardHeight * 0.30));
                float wave = u_bloomEnv * (0.55 * front + 0.45 * core) * vert;

                float a = clamp(aura * 0.30 + wave * 0.26, 0.0, 1.0);
                return half4(float4(u_color * a, a));
            }
        """
    }
}

/**
 * Port of OEM DirectionAwareSeekBar -> COUIIntentSeekBar -> ConicLightEffectRenderer.
 * Uses the verbatim C0394n7 COUI RuntimeShader AGSL and C0366m7 source-derived modes/spring targets.
 * The COUI View, spring and Paint host are adapted to public Android APIs.
 */
class SeedlingConicSeekBar @JvmOverloads constructor(context: Context, attrs: AttributeSet? = null) : View(context, attrs) {
    private enum class Mode { OFF, PLAYING, DRAGGING }
    private data class Shape(val h: Float, val falloff: Float, val cone: Float, val cone2: Float, val w0: Float)
    private data class Alpha(val a1: Float, val a2: Float)
    private data class Spring<T>(val from: T, val to: T, val start: Long, val response: Float)

    private val density = resources.displayMetrics.density
    private val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(0x26, 255, 255, 255) }
    private val progressPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val effectPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { if (Build.VERSION.SDK_INT >= 29) blendMode = BlendMode.SCREEN }
    private var runtime: RuntimeShader? = null
    private var shaderSource: String? = null
    private var accent = Color.WHITE
    private var duration = 0L
    private var position = 0L
    private var canSeek = false
    private var playing = false
    private var dragging = false
    private var downX = 0f
    private var lastX = 0f
    private var mode = Mode.OFF
    private var shape = Shape(0.1f, 0f, 0f, 0f, 0f)
    private var alpha = Alpha(0f, 0f)
    private var shapeSpring: Spring<Shape>? = null
    private var alphaSpring: Spring<Alpha>? = null
    var onSeek: ((Long) -> Unit)? = null

    /** Mirrors SeekBar.OnSeekBarChangeListener for the OEM DirectionAwareSeekBar port. */
    interface OnScrubListener {
        fun onStartTrackingTouch()
        /** [progress]/[max] are in milliseconds; thumb fraction is progress.toFloat() / max. */
        fun onProgressChanged(progress: Long, max: Long, fromUser: Boolean)
        fun onStopTrackingTouch()
    }
    var onScrubListener: OnScrubListener? = null

    // ---- scrub glow boost (0..1) ----
    private var scrubGain = 0f
    private var scrubAnimator: ValueAnimator? = null

    // ---- track-switch light wave (second RuntimeShader instance so both passes keep their own uniforms) ----
    private var waveRuntime: RuntimeShader? = null
    private var waveProgress = 0f
    private var waveActive = false
    private var waveForward = true
    private var waveAnimator: ValueAnimator? = null

    private fun animateScrubGain(target: Float, durationMs: Long) {
        scrubAnimator?.cancel()
        if (scrubGain == target) return
        scrubAnimator = ValueAnimator.ofFloat(scrubGain, target).apply {
            duration = durationMs
            interpolator = PathInterpolator(0.2f, 0f, 0f, 1f)
            addUpdateListener { scrubGain = it.animatedValue as Float; invalidate() }
            start()
        }
    }

    /**
     * Horizontal light-wave sweep across the progress track: 0 -> 1 over 500 ms. Forward (Next) sweeps in the
     * reading direction, backward (Previous) sweeps the opposite way with the cone trail mirrored.
     */
    fun startLightWave(forward: Boolean) {
        if (Build.VERSION.SDK_INT < 33 || waveRuntime == null) return
        waveAnimator?.cancel()
        waveForward = forward
        waveProgress = 0f
        waveActive = true
        waveAnimator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 500L
            interpolator = PathInterpolator(0.33f, 0f, 0.67f, 1f)
            addUpdateListener { waveProgress = it.animatedValue as Float; invalidate() }
            addListener(object : AnimatorListenerAdapter() {
                override fun onAnimationEnd(animation: Animator) {
                    if (waveAnimator === animation) {
                        waveActive = false
                        waveProgress = 0f
                        invalidate()
                    }
                }
            })
            start()
        }
    }

    private fun beginScrub() {
        animateScrubGain(1f, 140L)
        onScrubListener?.onStartTrackingTouch()
    }

    private fun endScrub() {
        animateScrubGain(0f, 380L)
        onScrubListener?.onStopTrackingTouch()
    }

    private fun notifyUserProgress() {
        onScrubListener?.onProgressChanged(position, duration, true)
    }

    fun setArtworkColor(color: Int) { accent = color; progressPaint.color = color; invalidate() }
    fun setTrackPosition(positionMs: Long, durationMs: Long, seekable: Boolean) {
        position = positionMs.coerceAtLeast(0L); duration = durationMs.coerceAtLeast(0L)
        canSeek = seekable && duration > 0L
        if (!dragging) {
            transition(if (playing && duration > 0L) Mode.PLAYING else Mode.OFF)
            onScrubListener?.onProgressChanged(position, duration, false)
        }
        invalidate()
    }
    fun setPlaybackState(isPlaying: Boolean) {
        playing = isPlaying
        if (!dragging) transition(if (playing && duration > 0L) Mode.PLAYING else Mode.OFF)
        invalidate()
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        if (Build.VERSION.SDK_INT >= 33) {
            runCatching { runtime = RuntimeShader(readShader()) }
            runCatching { waveRuntime = RuntimeShader(readShader()) }
        }
        transition(if (playing && duration > 0L) Mode.PLAYING else Mode.OFF)
    }
    override fun onDetachedFromWindow() {
        scrubAnimator?.cancel(); scrubAnimator = null; scrubGain = 0f
        waveAnimator?.cancel(); waveAnimator = null; waveActive = false; waveProgress = 0f
        super.onDetachedFromWindow()
    }

    private fun readShader(): String {
        shaderSource?.let { return it }
        return resources.openRawResource(R.raw.seedling_progress_conic).bufferedReader().use { it.readText() }.also { shaderSource = it }
    }

    // COUISpringForce: response r => stiffness=(2π/r)^2; zero bounce => critically damped.
    private fun springFraction(seconds: Float, response: Float): Float {
        val omega = (2.0 * Math.PI / response.coerceAtLeast(0.001f)).toFloat()
        val x = (omega * seconds).coerceAtLeast(0f)
        return (1f - (1f + x) * exp(-x.toDouble()).toFloat()).coerceIn(0f, 1f)
    }
    private fun nowShape(now: Long): Shape {
        val s = shapeSpring ?: return shape
        val t = (now - s.start).coerceAtLeast(0L) / 1000f
        val f = springFraction(t, s.response)
        val value = Shape(s.from.h + (s.to.h-s.from.h)*f, s.from.falloff+(s.to.falloff-s.from.falloff)*f,
            s.from.cone+(s.to.cone-s.from.cone)*f, s.from.cone2+(s.to.cone2-s.from.cone2)*f,
            s.from.w0+(s.to.w0-s.from.w0)*f)
        if (t >= s.response * 3f) { shape = s.to; shapeSpring = null }
        return value
    }
    private fun nowAlpha(now: Long): Alpha {
        val s = alphaSpring ?: return alpha
        val t = (now - s.start).coerceAtLeast(0L) / 1000f
        val f = springFraction(t, s.response)
        val value = Alpha(s.from.a1+(s.to.a1-s.from.a1)*f, s.from.a2+(s.to.a2-s.from.a2)*f)
        if (t >= s.response * 3f) { alpha = s.to; alphaSpring = null }
        return value
    }
    private fun transition(target: Mode) {
        if (mode == target) return
        val now = SystemClock.uptimeMillis()
        shape = nowShape(now); alpha = nowAlpha(now)
        shapeSpring = null; alphaSpring = null
        val previousActive = mode != Mode.OFF
        mode = target
        val destShape: Shape
        val destAlpha: Alpha
        val sr: Float; val ar: Float
        when (target) {
            Mode.PLAYING -> { destShape=Shape(0.6f,0.6f,0.2f,0.2f,0.008f); destAlpha=Alpha(1f,0.6f); sr=0.9f; ar=0.3f }
            Mode.DRAGGING -> { destShape=Shape(0.2f,2f,0f,0f,0.014f); destAlpha=Alpha(0.3f,0.3f); sr=0.4f; ar=0.4f }
            Mode.OFF -> {
                if (!previousActive) { shape=Shape(0.1f,0f,0f,0f,0f); alpha=Alpha(0f,0f); return }
                destShape=Shape(0.1f,0f,0f,0f,0f); destAlpha=Alpha(0f,0f); sr=0.4f; ar=0.4f
            }
        }
        shapeSpring = Spring(shape,destShape,now,sr); alphaSpring = Spring(alpha,destAlpha,now,ar)
        postInvalidateOnAnimation()
    }

    private fun applyShader(
        s: RuntimeShader, process: Float, trackWidth: Float, h: Float, falloff: Float,
        shapeNow: Shape, alphaNow: Alpha, rtlFlag: Float, gain: Float, spread: Float, coneBoost: Float
    ) {
        val r=Color.red(accent).toFloat(); val g=Color.green(accent).toFloat(); val b=Color.blue(accent).toFloat()
        s.setFloatUniform("u_resolution",trackWidth+600f,450f)
        s.setFloatUniform("u_startColor",r,g,b); s.setFloatUniform("u_endColor",r,g,b)
        s.setFloatUniform("u_progressHeightParams",process,trackWidth,h,falloff)
        // Wg(7) overrides C0394n7 defaults: [density=3, alpha=1, anti=2, threshold=0.2].
        // It also sets spotRadius=500 and w0=0.008; C0366m7 animates the remaining uniforms.
        s.setFloatUniform("u_basicParams",3f,1f,2f,0.2f)
        s.setFloatUniform("u_alphaParams",alphaNow.a1*gain,alphaNow.a2*gain,shapeNow.w0*spread,500f)
        s.setFloatUniform("u_coneParams",shapeNow.cone+coneBoost,shapeNow.cone2+coneBoost,2f,1f)
        s.setFloatUniform("u_miscParams",1f,rtlFlag,0f,0f)
    }

    /** Smooth ramp-in of the glow height near the left edge (matches the OEM behaviour). */
    private fun edgeMultiplier(process: Float): Float {
        if(process>0.2f) return 1f
        val v=(process/0.21f).coerceIn(0f,1f); var x=0.5f
        repeat(8) { val smooth=x*x*(3f-2f*x); val deriv=abs(6f*x-6f*x*x).coerceAtLeast(1e-6f); x=(x-(smooth-v)/deriv).coerceIn(0f,1f) }
        return x*x*(3f-2f*x)
    }

    private fun drawWave(canvas: Canvas, cy: Float) {
        val s=waveRuntime ?: return
        val env=sin(Math.PI.toFloat()*waveProgress)
        if(env<=0.002f) return
        val rtl=layoutDirection==LAYOUT_DIRECTION_RTL
        // Logical "forward" moves left->right in LTR and right->left in RTL.
        val movesRight = waveForward != rtl
        val process = if(movesRight) waveProgress else 1f-waveProgress
        val rtlFlag = if(movesRight) 0f else 1f   // mirrors the cone trail behind the moving spot
        val m=edgeMultiplier(process)
        val shape=Shape(0.7f,0.8f,0.22f,0.22f,0.010f)
        applyShader(s,process,width.toFloat(),shape.h*m,shape.falloff*m,shape,Alpha(1f,0.6f),rtlFlag,env*1.4f,1f,0f)
        val save=canvas.save(); canvas.translate(-300f,cy-225f)
        effectPaint.shader=s
        canvas.drawRect(0f,0f,width+600f,450f,effectPaint)
        effectPaint.shader=null; canvas.restoreToCount(save)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if(width<=0 || height<=0) return
        val now=SystemClock.uptimeMillis(); val sh=nowShape(now); val al=nowAlpha(now)
        val fraction=if(duration>0L)(position.toFloat()/duration).coerceIn(0f,1f) else 0f
        val rtl=layoutDirection==LAYOUT_DIRECTION_RTL
        val cy=height*0.5f; val played=width*fraction; val trackH=4f*density; val fillH=4f*density // real card: track and fill share one thickness
        canvas.drawRoundRect(0f,cy-trackH/2f,width.toFloat(),cy+trackH/2f,trackH/2f,trackH/2f,trackPaint)
        if(played>0f) {
            progressPaint.color=accent
            val progressLeft = if (rtl) width - played else 0f
            val progressRight = if (rtl) width.toFloat() else played
            canvas.drawRoundRect(progressLeft,cy-fillH/2f,progressRight,cy+fillH/2f,fillH/2f,fillH/2f,progressPaint)
        }
        // No separate white gradient segment is painted here: the OEM C0366m7/C0394n7
        // RuntimeShader itself produces the glowing leading edge over the normal COUI fill.
        val rt=runtime
        if(Build.VERSION.SDK_INT>=33 && rt!=null && duration>0L) {
            val process=if(rtl)1f-fraction else fraction
            val multiplier=edgeMultiplier(process)
            val g=scrubGain
            // Scrubbing boost around the thumb: taller, wider and brighter glow, eased in/out by scrubGain.
            applyShader(rt,process,width.toFloat(),(sh.h+0.45f*g)*multiplier,sh.falloff*multiplier,sh,al,
                if(rtl)1f else 0f,1f+2.2f*g,1f+0.9f*g,0.10f*g)
            val save=canvas.save(); canvas.translate(-300f,cy-225f)
            effectPaint.shader=rt
            canvas.drawRect(0f,0f,width+600f,450f,effectPaint)
            effectPaint.shader=null; canvas.restoreToCount(save)
        }
        if(Build.VERSION.SDK_INT>=33 && waveActive) drawWave(canvas,cy)
        if(shapeSpring!=null || alphaSpring!=null) postInvalidateOnAnimation()
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if(!canSeek || width<=0) return false
        when(event.actionMasked) {
            MotionEvent.ACTION_DOWN -> { downX=event.x; lastX=event.x; dragging=false; parent?.requestDisallowInterceptTouchEvent(false); return true }
            MotionEvent.ACTION_MOVE -> {
                val dx=event.x-downX; val dy=event.y-height*0.5f
                if(!dragging && abs(dx)>abs(dy) && abs(dx)>3f*density) {
                    dragging=true; transition(Mode.DRAGGING); parent?.requestDisallowInterceptTouchEvent(true)
                    beginScrub()
                }
                if(dragging) {
                    lastX=event.x
                    val physicalFraction=(event.x/width).coerceIn(0f,1f)
                    val logicalFraction=if(layoutDirection==LAYOUT_DIRECTION_RTL) 1f-physicalFraction else physicalFraction
                    position=(duration*logicalFraction).toLong()
                    notifyUserProgress()
                    invalidate()
                }
                return true
            }
            MotionEvent.ACTION_UP -> {
                if(dragging) {
                    val physicalFraction=(lastX/width).coerceIn(0f,1f)
                    val logicalFraction=if(layoutDirection==LAYOUT_DIRECTION_RTL) 1f-physicalFraction else physicalFraction
                    onSeek?.invoke((duration*logicalFraction).toLong())
                    parent?.requestDisallowInterceptTouchEvent(false); dragging=false; transition(if(playing)Mode.PLAYING else Mode.OFF)
                    endScrub()
                } else {
                    val dx=event.x-downX; val dy=event.y-height*0.5f
                    if(abs(dx)<=8f*density && abs(dy)<=8f*density) {
                        val physicalFraction=(event.x/width).coerceIn(0f,1f)
                        val logicalFraction=if(layoutDirection==LAYOUT_DIRECTION_RTL) 1f-physicalFraction else physicalFraction
                        val target=(duration*logicalFraction).toLong(); position=target
                        beginScrub(); notifyUserProgress(); onSeek?.invoke(target); endScrub(); invalidate()
                    }
                }
                performClick(); return true
            }
            MotionEvent.ACTION_CANCEL -> {
                val wasDragging=dragging
                dragging=false; parent?.requestDisallowInterceptTouchEvent(false); transition(if(playing)Mode.PLAYING else Mode.OFF)
                if(wasDragging) endScrub()
                return true
            }
        }
        return true
    }
    override fun performClick(): Boolean { super.performClick(); return true }
}
