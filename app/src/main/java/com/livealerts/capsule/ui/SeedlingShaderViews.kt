package com.livealerts.capsule.ui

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
import com.livealerts.capsule.R
import kotlin.math.abs
import kotlin.math.exp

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
            updateUniforms()
        }
    }

    override fun onDetachedFromWindow() { pulseActive = false; super.onDetachedFromWindow() }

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
        val common = floatArrayOf(w, h, 0f, 0f, w, h, 70f, 70f, 70f, 70f, 3f, 0f)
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
            2f, 20f, 2f, 4f, 0.30f, 0.25f,
            0.20f, 0.14f, 0.25f, 0.15f,
            1.5f, 0.60f, 0f, 0f
        )
        runCatching {
            s.setIntUniform("u_cornerType", 2)
            s.setFloatUniform("u_commonArray", *common)
            s.setFloatUniform("u_shadow", 1f); s.setFloatUniform("u_shadowArray", *shadow)
            s.setFloatUniform("u_edge", 1f); s.setFloatUniform("u_edgeArray", *edge)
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
        s.setFloatUniform("u_circleArray", *circle)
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
                canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), paint)
            }
            paint.shader = null
        } else {
            // RuntimeShader is API 33+. Do not fake the OEM light with a generic radial gradient.
            val fallbackCorner = 26.6f * density
            paint.color = Color.argb(0xE8, 9, 10, 15)
            canvas.drawRoundRect(0f, 0f, width.toFloat(), height.toFloat(), fallbackCorner, fallbackCorner, paint)
        }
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

    fun setArtworkColor(color: Int) { accent = color; progressPaint.color = color; invalidate() }
    fun setTrackPosition(positionMs: Long, durationMs: Long, seekable: Boolean) {
        position = positionMs.coerceAtLeast(0L); duration = durationMs.coerceAtLeast(0L)
        canSeek = seekable && duration > 0L
        if (!dragging) transition(if (playing && duration > 0L) Mode.PLAYING else Mode.OFF)
        invalidate()
    }
    fun setPlaybackState(isPlaying: Boolean) {
        playing = isPlaying
        if (!dragging) transition(if (playing && duration > 0L) Mode.PLAYING else Mode.OFF)
        invalidate()
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        if (Build.VERSION.SDK_INT >= 33) runCatching { runtime = RuntimeShader(readShader()) }
        transition(if (playing && duration > 0L) Mode.PLAYING else Mode.OFF)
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

    private fun applyShader(process: Float, trackWidth: Float, h: Float, falloff: Float, shapeNow: Shape, alphaNow: Alpha) {
        val s=runtime ?: return
        val r=Color.red(accent).toFloat(); val g=Color.green(accent).toFloat(); val b=Color.blue(accent).toFloat()
        s.setFloatUniform("u_resolution",trackWidth+600f,450f)
        s.setFloatUniform("u_startColor",r,g,b); s.setFloatUniform("u_endColor",r,g,b)
        s.setFloatUniform("u_progressHeightParams",process,trackWidth,h,falloff)
        // Wg(7) overrides C0394n7 defaults: [density=3, alpha=1, anti=2, threshold=0.2].
        // It also sets spotRadius=500 and w0=0.008; C0366m7 animates the remaining uniforms.
        s.setFloatUniform("u_basicParams",3f,1f,2f,0.2f)
        s.setFloatUniform("u_alphaParams",alphaNow.a1,alphaNow.a2,shapeNow.w0,500f)
        s.setFloatUniform("u_coneParams",shapeNow.cone,shapeNow.cone2,2f,1f)
        s.setFloatUniform("u_miscParams",1f,if(layoutDirection==LAYOUT_DIRECTION_RTL)1f else 0f,0f,0f)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if(width<=0 || height<=0) return
        val now=SystemClock.uptimeMillis(); val sh=nowShape(now); val al=nowAlpha(now)
        val fraction=if(duration>0L)(position.toFloat()/duration).coerceIn(0f,1f) else 0f
        val rtl=layoutDirection==LAYOUT_DIRECTION_RTL
        val cy=height*0.5f; val played=width*fraction; val trackH=6f*density; val fillH=4f*density
        canvas.drawRoundRect(0f,cy-trackH/2f,width.toFloat(),cy+trackH/2f,trackH/2f,trackH/2f,trackPaint)
        if(played>0f) {
            progressPaint.color=accent
            val progressLeft = if (rtl) width - played else 0f
            val progressRight = if (rtl) width.toFloat() else played
            canvas.drawRoundRect(progressLeft,cy-fillH/2f,progressRight,cy+fillH/2f,fillH/2f,fillH/2f,progressPaint)
        }
        // No separate white gradient segment is painted here: the OEM C0366m7/C0394n7
        // RuntimeShader itself produces the glowing leading edge over the normal COUI fill.
        if(Build.VERSION.SDK_INT>=33 && runtime!=null && duration>0L) {
            val process=if(rtl)1f-fraction else fraction
            val multiplier=if(process>0.2f)1f else {
                val v=(process/0.21f).coerceIn(0f,1f); var x=0.5f
                repeat(8) { val smooth=x*x*(3f-2f*x); val deriv=abs(6f*x-6f*x*x).coerceAtLeast(1e-6f); x=(x-(smooth-v)/deriv).coerceIn(0f,1f) }
                x*x*(3f-2f*x)
            }
            applyShader(process,width.toFloat(),sh.h*multiplier,sh.falloff*multiplier,sh,al)
            val save=canvas.save(); canvas.translate(-300f,cy-225f)
            effectPaint.shader=runtime
            canvas.drawRect(0f,0f,width+600f,450f,effectPaint)
            effectPaint.shader=null; canvas.restoreToCount(save)
        }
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
                }
                if(dragging) {
                    lastX=event.x
                    val physicalFraction=(event.x/width).coerceIn(0f,1f)
                    val logicalFraction=if(layoutDirection==LAYOUT_DIRECTION_RTL) 1f-physicalFraction else physicalFraction
                    position=(duration*logicalFraction).toLong()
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
                } else {
                    val dx=event.x-downX; val dy=event.y-height*0.5f
                    if(abs(dx)<=8f*density && abs(dy)<=8f*density) {
                        val physicalFraction=(event.x/width).coerceIn(0f,1f)
                        val logicalFraction=if(layoutDirection==LAYOUT_DIRECTION_RTL) 1f-physicalFraction else physicalFraction
                        val target=(duration*logicalFraction).toLong(); position=target; onSeek?.invoke(target); invalidate()
                    }
                }
                performClick(); return true
            }
            MotionEvent.ACTION_CANCEL -> { dragging=false; parent?.requestDisallowInterceptTouchEvent(false); transition(if(playing)Mode.PLAYING else Mode.OFF); return true }
        }
        return true
    }
    override fun performClick(): Boolean { super.performClick(); return true }
}
