package com.livealerts.capsule.ui

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ValueAnimator
import android.animation.AnimatorSet
import android.animation.ObjectAnimator
import android.view.animation.PathInterpolator
import android.graphics.RenderEffect
import android.graphics.Shader
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.Outline
import android.graphics.Rect
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.SystemClock
import android.view.LayoutInflater
import android.view.View
import android.view.ViewOutlineProvider
import android.widget.FrameLayout
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.palette.graphics.Palette
import androidx.core.graphics.ColorUtils
import androidx.core.view.doOnLayout
import androidx.appcompat.view.ContextThemeWrapper
import android.util.AttributeSet
import com.airbnb.lottie.LottieAnimationView
import com.livealerts.capsule.R
import com.livealerts.capsule.model.LiveAlert
import com.livealerts.capsule.model.MediaAction
import com.livealerts.capsule.model.MediaInfo
import kotlin.math.max
import kotlin.math.min

/**
 * Android-view host for the adapted OEM `media_card_section.xml` layout.
 * OEM-private view classes are replaced by platform views and the two app-owned AGSL hosts.
 */
class SeedlingMediaCardView private constructor(
    context: Context,
    attrs: AttributeSet?,
    defStyleAttr: Int,
    @Suppress("UNUSED_PARAMETER") marker: Boolean
) : FrameLayout(context, attrs, defStyleAttr) {

    @JvmOverloads
    constructor(
        context: Context,
        attrs: AttributeSet? = null,
        defStyleAttr: Int = 0
    ) : this(wrapTheme(context), attrs, defStyleAttr, true)

    companion object {
        private var paletteCacheArt: java.lang.ref.WeakReference<Bitmap>? = null
        private var paletteCacheColor: Int = Color.WHITE
        private const val NEUTRAL_ACCENT = 0xFFE9E9EF.toInt()

        fun wrapTheme(context: Context): Context {
            val a = context.obtainStyledAttributes(androidx.appcompat.R.styleable.AppCompatTheme)
            val hasAppCompat = a.hasValue(androidx.appcompat.R.styleable.AppCompatTheme_windowActionBar)
            a.recycle()
            return if (hasAppCompat) context else ContextThemeWrapper(context, R.style.Theme_LiveAlerts)
        }
    }
    private val bgLight: MultiLightCardBackground
    private val art: ImageView
    private val appIcon: ImageView
    private val contentLabel: ImageView
    private val title: TextView
    private val artist: TextView
    private val elapsed: TextView
    private val duration: TextView
    private val seek: SeedlingConicSeekBar
    private val left: ImageButton
    private val prev: ImageButton
    private val playPause: ImageButton
    private val next: ImageButton
    private val right: ImageButton
    private val leftAnim: LottieAnimationView
    private val prevAnim: LottieAnimationView
    private val playAnim: LottieAnimationView
    private val nextAnim: LottieAnimationView
    private val recommendationStrip: HorizontalScrollView
    private val recommendationRow: LinearLayout
    private val cardContent: View
    private val foregroundOverlay: View

    private var morphAnimator: AnimatorSet? = null
    private var isExpandedState: Boolean? = null
    private var lastArtwork: Bitmap? = null
    private var accentColor: Int = Color.WHITE
    private var accentInitialised = false
    private var colorAnimator: ValueAnimator? = null
    private var currentBlurActive: Boolean = false
    private var lastBoundPlaying: Boolean? = null
    private var pendingPlayingTarget: Boolean? = null
    private var boundAlert: LiveAlert? = null
    private var boundHandlers: CardHandlers? = null

    // SeekBar scrubbing -> background light
    private var scrubbing = false
    private var scrubLightX = 0f
    private var scrubLightY = 0f

    // Track-switch 3D flip
    private var flipAnimator: ObjectAnimator? = null
    private var lastFlipAt = 0L
    private var lastTrackKey: String? = null
    private var lastTrackAlertId: String? = null

    // What the last full bind() applied. bind() runs on every 250 ms position tick, so these let it
    // skip re-applying artwork, text, drawables and listeners when nothing but the position changed.
    private var staticAlert: LiveAlert? = null
    private var staticHandlers: CardHandlers? = null
    private var staticBlur: Boolean? = null
    private var shownArt: Bitmap? = null
    private var shownIcon: Bitmap? = null
    private var artSet = false
    private var iconSet = false

    // Frosted-glass background (smoke at the top -> translucent glass at the bottom) and a 1dp specular rim drawn
    // over the children. Both are updated in place instead of creating a new drawable per frame.
    private var backdropBlurCreated = false
    private val glassDrawable = FrostedGlassDrawable(resources.displayMetrics.density, SeedlingCardRadiusDp)
    private val rimDrawable = GlassRimDrawable(resources.displayMetrics.density, SeedlingCardRadiusDp)

    init {
        LayoutInflater.from(context).inflate(R.layout.seedling_media_card_port, this, true)
        clipChildren = false
        clipToPadding = false
        bgLight = findViewById(R.id.seedling_multilight_background)
        art = findViewById(R.id.img_album_art)
        appIcon = findViewById(R.id.img_top_right_icon)
        contentLabel = findViewById(R.id.img_content_label)
        title = findViewById(R.id.title_text_a)
        artist = findViewById(R.id.content_text_a)
        elapsed = findViewById(R.id.tv_time)
        duration = findViewById(R.id.tv_duration)
        seek = findViewById(R.id.seekbar_progress)
        left = findViewById(R.id.btn_left)
        prev = findViewById(R.id.btn_prev)
        playPause = findViewById(R.id.btn_play_pause)
        next = findViewById(R.id.btn_next)
        right = findViewById(R.id.btn_right)
        leftAnim = findViewById(R.id.btn_left_anim)
        prevAnim = findViewById(R.id.btn_prev_anim)
        playAnim = findViewById(R.id.btn_play_pause_anim)
        nextAnim = findViewById(R.id.btn_next_anim)
        recommendationStrip = findViewById(R.id.layout_recommend)
        recommendationRow = findViewById(R.id.recommend_row)
        cardContent = findViewById(R.id.seedling_media_card_content)
        foregroundOverlay = findViewById(R.id.seedling_foreground_overlay)
        // Natural perspective for the rotationY track-switch flip without clipping the card.
        cameraDistance = 8000f * resources.displayMetrics.density
        clipToOutline = true
        outlineProvider = object : ViewOutlineProvider() {
            private val smoothPath = android.graphics.Path()
            @Suppress("DEPRECATION")
            override fun getOutline(view: View, outline: Outline) {
                // Same superellipse contour as the glass, rim and shader light (ColorOS smooth corners).
                val r = SeedlingCardRadiusDp * resources.displayMetrics.density
                SmoothShape.path(0f, 0f, view.width.toFloat(), view.height.toFloat(), r, 3f, smoothPath)
                // The superellipse rounded rect is convex; fall back to a plain round rect if the platform refuses it.
                runCatching { outline.setConvexPath(smoothPath) }
                    .onFailure { outline.setRoundRect(0, 0, view.width, view.height, r) }
            }
        }

        background = glassDrawable
        foreground = rimDrawable

        // The real card shows zero-padded times (01:38 / 03:29). A fixed 5-character slot keeps the bar from shifting.
        val timeSlot = kotlin.math.ceil(elapsed.paint.measureText("00:00")).toInt()
        elapsed.minWidth = timeSlot
        duration.minWidth = timeSlot
        art.background = roundedDrawable(10f, Color.TRANSPARENT)
        art.clipToOutline = true
        appIcon.background = roundedDrawable(6f, Color.TRANSPARENT)
        appIcon.clipToOutline = true
        seek.onScrubListener = object : SeedlingConicSeekBar.OnScrubListener {
            override fun onStartTrackingTouch() {
                scrubbing = true
                bgLight.setScrubGlow(true)
            }

            override fun onProgressChanged(progress: Long, max: Long, fromUser: Boolean) {
                if (!fromUser || !scrubbing || max <= 0L) return
                val fraction = (progress.toFloat() / max.toFloat()).coerceIn(0f, 1f)
                updateScrubLight(fraction)
                bgLight.onTouchPoint(scrubLightX, scrubLightY, true)
            }

            override fun onStopTrackingTouch() {
                if (!scrubbing) return
                scrubbing = false
                bgLight.setScrubGlow(false)
                bgLight.onTouchPoint(scrubLightX, scrubLightY, false)
            }
        }
        seek.onSeek = seekCallback@ { millis ->
            val a = boundAlert ?: return@seekCallback
            val total = a.media?.durationMs ?: 0L
            val fraction = if (total > 0L) (millis.toFloat() / total.toFloat()).coerceIn(0f, 1f) else 0f
            boundHandlers?.onMedia?.invoke(a.id, MediaAction.SEEK, fraction)
        }
    }

    /**
     * The OEM layout has a match-parent MediaBackGroundView in a wrap-content card root.
     * In an app-owned FrameLayout, a match-parent child can otherwise claim the parent's
     * entire AT_MOST height. Measure the content first, then size the shader/foreground hosts
     * to that measured content rectangle, matching the SystemUI drawable bounds.
     */
    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        if (childCount == 0) {
            super.onMeasure(widthMeasureSpec, heightMeasureSpec)
            return
        }
        val backgroundVisibility = bgLight.visibility
        val foregroundVisibility = foregroundOverlay.visibility
        bgLight.visibility = View.GONE
        foregroundOverlay.visibility = View.GONE
        super.onMeasure(widthMeasureSpec, heightMeasureSpec)
        bgLight.visibility = backgroundVisibility
        foregroundOverlay.visibility = foregroundVisibility

        val exactWidth = View.MeasureSpec.makeMeasureSpec(measuredWidth, View.MeasureSpec.EXACTLY)
        val exactHeight = View.MeasureSpec.makeMeasureSpec(measuredHeight, View.MeasureSpec.EXACTLY)
        // The content was measured by super.onMeasure(). Re-measure only the two overlay
        // children after restoring visibility; otherwise a GONE foreground remains 0x0.
        bgLight.measure(exactWidth, exactHeight)
        foregroundOverlay.measure(exactWidth, exactHeight)
        setMeasuredDimension(measuredWidth, measuredHeight)
    }

    /**
     * Touch light API. The Compose parent feeds these from a pass-through pointer observer (see SeedlingMusicCard),
     * because a plain View only receives the rest of a touch stream when its DOWN was consumed; on the empty glass the
     * light used to get the DOWN and never the UP, so the glow stayed until the card closed.
     * Coordinates are in this view's local pixels.
     */
    fun lightTouch(x: Float, y: Float) {
        if (childCount == 0 || isExpandedState != true) return
        // While scrubbing, the seek bar drives the light from the thumb position instead of the raw finger.
        if (scrubbing) return
        bgLight.onTouchPoint(x - bgLight.left, y - bgLight.top, true)
    }

    fun lightRelease(x: Float, y: Float, tap: Boolean) {
        if (childCount == 0) return
        val lx = x - bgLight.left
        val ly = y - bgLight.top
        if (tap && isExpandedState == true) bgLight.onTapBloom(lx, ly)
        bgLight.onTouchPoint(lx, ly, false)
    }

    /** Thumb centre in bgLight-local pixels for a logical progress fraction (RTL aware). */
    private fun updateScrubLight(fraction: Float) {
        val rect = Rect(0, 0, seek.width, seek.height)
        runCatching { offsetDescendantRectToMyCoords(seek, rect) }
        val rtl = seek.layoutDirection == View.LAYOUT_DIRECTION_RTL
        val physical = if (rtl) 1f - fraction else fraction
        scrubLightX = rect.left + seek.width * physical - bgLight.left
        scrubLightY = rect.top + seek.height * 0.5f - bgLight.top
    }

    /**
     * Next/Previous: Y-axis tilt 0 -> -8 -> 0 (Next) or 0 -> 8 -> 0 (Previous) over 380 ms,
     * synchronised with the 500 ms horizontal light wave on the progress shader.
     */
    private fun triggerTrackSwitch(forward: Boolean) {
        lastFlipAt = SystemClock.uptimeMillis()
        flipAnimator?.cancel()
        val peak = if (forward) -8f else 8f
        flipAnimator = ObjectAnimator.ofFloat(this, View.ROTATION_Y, rotationY, peak, 0f).apply {
            duration = 380L
            interpolator = PathInterpolator(0.2f, 0f, 0f, 1f)
            addListener(object : AnimatorListenerAdapter() {
                override fun onAnimationEnd(animation: Animator) {
                    if (flipAnimator === animation) rotationY = 0f
                }
            })
            start()
        }
        seek.startLightWave(forward)
    }

    fun bind(
        alert: LiveAlert,
        positionMs: Long,
        blurActive: Boolean,
        handlers: CardHandlers,
        expanded: Boolean
    ) {
        boundHandlers = handlers
        if (isExpandedState == null) {
            isExpandedState = false
            scaleX = 0.4f
            scaleY = 0.4f
            // Stay invisible until the appear morph has moved the card onto the cutout. Otherwise the
            // first frame shows a small black card at its resting spot, which reads as a second capsule.
            this.alpha = 0f
            cardContent.alpha = 0f
            foregroundOverlay.alpha = 1f
            setContentBlur(12f)
        }
        if (isExpandedState != expanded) {
            // Set the state first: the morph helpers can run synchronously and check it.
            isExpandedState = expanded
            if (expanded) animateSeedlingAppear() else animateSeedlingCollapse()
        }
        val media = alert.media ?: return
        // Re-applying artwork, text, drawables and click listeners on every position tick re-lays-out
        // the card four times a second, which is what made it flicker. Only do it when something changed.
        if (alert != staticAlert || handlers !== staticHandlers || blurActive != staticBlur) {
            staticAlert = alert
            staticHandlers = handlers
            staticBlur = blurActive
            boundAlert = alert
            bindStatic(alert, media, positionMs, blurActive, handlers)
        }
        bindPosition(positionMs, media)
    }

    /** Cheap per-tick update: elapsed time and the seek bar only. */
    private fun bindPosition(positionMs: Long, media: MediaInfo) {
        setTextIfChanged(elapsed, formatClock(positionMs / 1000L))
        seek.setTrackPosition(positionMs, media.durationMs, media.seekEnabled)
    }

    private fun bindStatic(
        alert: LiveAlert,
        media: MediaInfo,
        positionMs: Long,
        blurActive: Boolean,
        handlers: CardHandlers
    ) {
        currentBlurActive = blurActive
        // Compare artwork by content: the session hands out a fresh Bitmap instance on every metadata
        // read, and an identity check re-fired the light pulse and colour animation on each refresh.
        if (!sameArtwork(lastArtwork, alert.art)) {
            val firstArtwork = lastArtwork == null && !accentInitialised
            lastArtwork = alert.art
            // Static artwork blur through the OEM libgaussgraphic.so (scale 0.25, radius 25, brightness 0.8).
            com.livealerts.capsule.util.StaticBlur.blurAsync(context, alert.art) { glassDrawable.setArtworkBlur(it) }
            val target = colorFromArtwork(alert.art)
            if (firstArtwork) {
                // First bind of this view: go straight to the artwork colour. Animating from the default WHITE made
                // every open flash white for 400 ms.
                accentInitialised = true
                colorAnimator?.cancel()
                accentColor = target
                bgLight.setArtworkColor(accentColor)
                seek.setArtworkColor(accentColor)
                updateSurfaceTint()
            } else {
                bgLight.triggerArtworkPulse()
                animateArtworkColor(target)
            }
        }
        bgLight.setArtworkColor(accentColor)
        seek.setArtworkColor(accentColor)
        updateSurfaceTint()

        if (!artSet || !sameArtwork(shownArt, alert.art)) {
            artSet = true
            shownArt = alert.art
            if (alert.art != null) art.setImageBitmap(alert.art) else art.setImageResource(R.drawable.seedling_artwork_dark)
        }
        if (!iconSet || !sameArtwork(shownIcon, alert.appIcon)) {
            iconSet = true
            shownIcon = alert.appIcon
            if (alert.appIcon != null) {
                appIcon.setImageBitmap(alert.appIcon)
            } else {
                // OEM appIconDark.svg is the original neutral fallback; real sessions supply their app icon.
                appIcon.setImageResource(R.drawable.seedling_app_icon_dark)
            }
        }
        appIcon.visibility = View.VISIBLE
        // Public MediaSession metadata does not expose the OEM-only content-label bitmap.
        // Keep the OEM slot collapsed rather than substituting a fabricated icon.
        if (contentLabel.drawable != null) contentLabel.setImageDrawable(null)
        contentLabel.visibility = View.GONE
        setTextIfChanged(title, alert.title)
        setTextIfChanged(artist, alert.subtitle.ifBlank { alert.appLabel })
        title.isSelected = true
        artist.isSelected = true
        // A track change that did not come from our own Next/Previous buttons (notification, headset,
        // auto-advance) still gets the flip + light wave.
        val trackKey = alert.title.toString() + "\u0000" + alert.subtitle.toString()
        if (lastTrackKey != null && lastTrackKey != trackKey && lastTrackAlertId == alert.id &&
            SystemClock.uptimeMillis() - lastFlipAt > 1500L
        ) {
            triggerTrackSwitch(true)
        }
        lastTrackKey = trackKey
        lastTrackAlertId = alert.id
        setTextIfChanged(duration, if (media.durationMs > 0L) formatClock(media.durationMs / 1000L) else "--:--")
        seek.setTrackPosition(positionMs, media.durationMs, media.seekEnabled)
        seek.setPlaybackState(media.isPlaying)
        seek.setArtworkColor(accentColor)
        if (lastBoundPlaying == null) {
            lastBoundPlaying = media.isPlaying
        } else if (lastBoundPlaying != media.isPlaying) {
            // MediaLiveAlertController plays the matching OEM transition when PlaybackState flips.
            if (pendingPlayingTarget != media.isPlaying) {
                playAnimation(playAnim, if (media.isPlaying) R.raw.seedling_pause_transition_dark else R.raw.seedling_play_transition_dark, playPause)
            }
            lastBoundPlaying = media.isPlaying
            pendingPlayingTarget = null
        }
        seek.alpha = if (media.seekEnabled) 1f else 0.88f
        // Recommendations are an optional host extension not exposed by this app's public model.
        bindRecommendations(emptyList())

        // `CardBackgroundView` used ViewRootManager blur(radius = 100 or 540 * alpha).
        // The actual blur is provided by the card-sized blur window owned by CapsuleWindowHost.
        // This parameter only picks the glass gradient: translucent over real blur, denser without it.
        setLayerType(View.LAYER_TYPE_NONE, null) // backdrop blur cannot live inside an offscreen layer

        val custom = media.customActions.firstOrNull()
        val secondaryCustom = media.customActions.getOrNull(1)
        val rating = media.rating
        when {
            custom != null -> {
                left.visibility = View.VISIBLE
                left.isEnabled = true
                left.alpha = 1f
                left.clearColorFilter()
                left.setImageBitmap(custom.icon)
                left.contentDescription = custom.name
                left.setOnClickListener { handlers.onMediaCustom(alert.id, custom.id) }
            }
            rating != null -> {
                left.visibility = View.VISIBLE
                left.isEnabled = true
                left.alpha = 1f
                left.setImageResource(R.drawable.seedling_like_oem)
                left.setColorFilter(if (rating.liked) Color.rgb(255, 90, 118) else Color.WHITE)
                left.contentDescription = if (rating.liked) "Unlike" else "Like"
                left.setOnClickListener { handlers.onMedia(alert.id, MediaAction.TOGGLE_LIKE, 0f) }
            }
            else -> {
                // The OEM card reserves this leading action slot. Keep its heart glyph visible
                // even when this player does not expose a rating/custom action; disable interaction.
                left.visibility = View.VISIBLE
                left.isEnabled = false
                left.alpha = 0.78f
                left.setImageResource(R.drawable.seedling_like_oem)
                left.setColorFilter(Color.WHITE)
                left.contentDescription = "Favourite unavailable for this player"
                left.setOnClickListener(null)
            }
        }

        prev.isEnabled = media.canPrev
        prev.alpha = if (media.canPrev) 1f else 0.42f
        prev.setImageResource(if (media.canPrev) R.drawable.seedling_previous_dark else R.drawable.seedling_previous_dark_disable)
        prev.setOnClickListener {
            playAnimation(prevAnim, R.raw.seedling_previous_anim, prev)
            triggerTrackSwitch(false)
            handlers.onMedia(alert.id, MediaAction.PREVIOUS, 0f)
        }

        playPause.setImageResource(if (media.isPlaying) R.drawable.seedling_pause_dark else R.drawable.seedling_play_dark)
        playPause.setOnClickListener {
            pendingPlayingTarget = !media.isPlaying
            playAnimation(playAnim, if (media.isPlaying) R.raw.seedling_play_transition_dark else R.raw.seedling_pause_transition_dark, playPause)
            handlers.onMedia(alert.id, MediaAction.PLAY_PAUSE, 0f)
        }

        next.isEnabled = media.canNext
        next.alpha = if (media.canNext) 1f else 0.42f
        next.setImageResource(if (media.canNext) R.drawable.seedling_next_dark else R.drawable.seedling_next_dark_disable)
        next.setOnClickListener {
            playAnimation(nextAnim, R.raw.seedling_next_anim, next)
            triggerTrackSwitch(true)
            handlers.onMedia(alert.id, MediaAction.NEXT, 0f)
        }

        when {
            secondaryCustom != null -> {
                right.visibility = if (secondaryCustom.icon != null) View.VISIBLE else View.INVISIBLE
                right.clearColorFilter()
                right.setImageBitmap(secondaryCustom.icon)
                right.contentDescription = secondaryCustom.name
                right.setOnClickListener { handlers.onMediaCustom(alert.id, secondaryCustom.id) }
            }
            handlers.outputAvailable -> {
                right.visibility = View.VISIBLE
                right.setImageResource(outputGlyph(alert))
                right.setColorFilter(Color.WHITE)
                right.contentDescription = "Audio output"
                right.setOnClickListener { handlers.onOutput(alert) }
            }
            else -> {
                // Keep the OEM output-device glyph in its fixed right-hand slot, as in the
                // reference UI. Without a resolvable Android output panel it is display-only.
                right.visibility = View.VISIBLE
                right.isEnabled = false
                right.alpha = 0.55f
                right.setImageResource(outputGlyph(alert))
                right.setColorFilter(Color.WHITE)
                right.contentDescription = "Audio output unavailable"
                right.setOnClickListener(null)
            }
        }
    }

    /**
     * Source-derived port of the normal OEM card fragment (H.java):
     * scale 0.4 -> 1.03 over 300ms, content alpha 0 -> 1 and blur 12dp -> 0
     * over 300ms, foreground alpha 1 -> 0 over 200ms after a 100ms delay.
     * OEM cardStartLocation/window coordination is adapted to this app-owned overlay host.
     */
    private fun animateSeedlingAppear() {
        morphAnimator?.cancel()
        // Wait for the AndroidView to be measured so the cutout-to-card translation is
        // calculated from real screen geometry, as the OEM H fragment does.
        doOnLayout {
            if (isExpandedState != true) return@doOnLayout
            if (width <= 0 || height <= 0) { alpha = 1f; return@doOnLayout }
            val origin = boundHandlers
            val location = IntArray(2)
            getLocationOnScreen(location)
            // getLocationOnScreen includes the current view translation. Remove it to
            // recover the stable layout-space centre before calculating the target delta;
            // this keeps repeated collapse/reopen cycles from losing their morph origin.
            val layoutCenterX = location[0] + width / 2f - translationX
            val layoutCenterY = location[1] + height / 2f - translationY
            val startX = if (origin?.capsuleCenterXOnScreen?.isFinite() == true) {
                origin.capsuleCenterXOnScreen - layoutCenterX
            } else 0f
            val startY = if (origin?.capsuleCenterYOnScreen?.isFinite() == true) {
                origin.capsuleCenterYOnScreen - layoutCenterY
            } else 0f

            translationX = startX
            translationY = startY
            // Positioned on the cutout: safe to show now. A short fade (not a pop) so the card never flashes as a
            // black blob while the capsule is still folding into the hole.
            val showFade = ObjectAnimator.ofFloat(this, View.ALPHA, alpha, 1f).apply { duration = 90L }
            val scaleCurve = PathInterpolator(0.3f, 0f, 0.1f, 1f) // original g.c
            val fadeCurve = PathInterpolator(0.33f, 0f, 0.67f, 1f) // original g.b
            val scaleXAnim = ObjectAnimator.ofFloat(this, View.SCALE_X, scaleX, 1.03f).apply {
                duration = 300L
                interpolator = scaleCurve
            }
            val scaleYAnim = ObjectAnimator.ofFloat(this, View.SCALE_Y, scaleY, 1.03f).apply {
                duration = 300L
                interpolator = scaleCurve
            }
            val translateX = ObjectAnimator.ofFloat(this, View.TRANSLATION_X, translationX, 0f).apply {
                duration = 300L
                interpolator = PathInterpolator(0.6f, 0f, 0.1f, 1f) // original g.e
            }
            val translateY = ObjectAnimator.ofFloat(this, View.TRANSLATION_Y, translationY, 0f).apply {
                duration = 300L
                interpolator = PathInterpolator(0.6f, 0f, 0.1f, 1f) // original g.e
            }
            val contentFade = ObjectAnimator.ofFloat(cardContent, View.ALPHA, cardContent.alpha, 1f).apply {
                duration = 300L
                interpolator = fadeCurve
            }
            val foregroundFade = ObjectAnimator.ofFloat(foregroundOverlay, View.ALPHA, foregroundOverlay.alpha, 0f).apply {
                duration = 200L
                startDelay = 100L
                interpolator = fadeCurve
            }
            val blur = ValueAnimator.ofFloat(12f, 0f).apply {
                duration = 300L
                interpolator = fadeCurve
                addUpdateListener { setContentBlur(it.animatedValue as Float) }
            }
            morphAnimator = AnimatorSet().apply {
                playTogether(scaleXAnim, scaleYAnim, translateX, translateY, contentFade, foregroundFade, blur, showFade)
                start()
            }
        }
    }

    /**
     * Source-derived port of the normal OEM card-collapse fragment (I.java):
     * current scale -> 0.4 over 400ms; content alpha -> 0 over 150ms;
     * blur -> 12dp over 400ms; black foreground -> 1 over 150ms.
     * The actual capsule geometry target is supplied by the app-owned overlay boundary.
     */
    private fun animateSeedlingCollapse() {
        morphAnimator?.cancel()
        bgLight.clearTouchLight()
        doOnLayout {
            // The user may have re-opened the card before this layout callback ran.
            if (isExpandedState != false) return@doOnLayout
            if (width <= 0 || height <= 0) return@doOnLayout
            val origin = boundHandlers
            val location = IntArray(2)
            getLocationOnScreen(location)
            val layoutCenterX = location[0] + width / 2f - translationX
            val layoutCenterY = location[1] + height / 2f - translationY
            val endX = if (origin?.capsuleCenterXOnScreen?.isFinite() == true) {
                origin.capsuleCenterXOnScreen - layoutCenterX
            } else 0f
            val endY = if (origin?.capsuleCenterYOnScreen?.isFinite() == true) {
                origin.capsuleCenterYOnScreen - layoutCenterY
            } else 0f

            val curve = PathInterpolator(0.33f, 0f, 0.67f, 1f) // original g.b
            val translationCurve = PathInterpolator(0.6f, 0f, 0.1f, 1f) // original g.e
            val scaleXAnim = ObjectAnimator.ofFloat(this, View.SCALE_X, scaleX, 0.4f).apply {
                duration = 400L
                interpolator = curve
            }
            val scaleYAnim = ObjectAnimator.ofFloat(this, View.SCALE_Y, scaleY, 0.4f).apply {
                duration = 400L
                interpolator = curve
            }
            val translateX = ObjectAnimator.ofFloat(this, View.TRANSLATION_X, translationX, endX).apply {
                duration = 400L
                interpolator = translationCurve
            }
            val translateY = ObjectAnimator.ofFloat(this, View.TRANSLATION_Y, translationY, endY).apply {
                duration = 400L
                interpolator = translationCurve
            }
            val contentFade = ObjectAnimator.ofFloat(cardContent, View.ALPHA, cardContent.alpha, 0f).apply {
                duration = 150L
            }
            val foregroundFade = ObjectAnimator.ofFloat(foregroundOverlay, View.ALPHA, foregroundOverlay.alpha, 1f).apply {
                duration = 150L
            }
            val blur = ValueAnimator.ofFloat(0f, 12f).apply {
                duration = 400L
                addUpdateListener { setContentBlur(it.animatedValue as Float) }
            }
            // The folded card is still a 0.4-scale black rectangle, far bigger than the capsule. Fade it out over the
            // tail of the collapse so it never lingers as a "second capsule" while the real pill returns.
            val tailFade = ObjectAnimator.ofFloat(this, View.ALPHA, alpha, 0f).apply {
                duration = 170L
                startDelay = 210L
            }
            morphAnimator = AnimatorSet().apply {
                playTogether(scaleXAnim, scaleYAnim, translateX, translateY, contentFade, foregroundFade, blur, tailFade)
                start()
            }
        }
    }

    private fun setContentBlur(radiusDp: Float) {
        if (Build.VERSION.SDK_INT >= 31) {
            val radius = radiusDp * resources.displayMetrics.density
            cardContent.setRenderEffect(
                if (radiusDp <= 0.01f) null
                else RenderEffect.createBlurEffect(radius, radius, Shader.TileMode.CLAMP)
            )
        }
    }

    private fun playAnimation(view: LottieAnimationView, rawRes: Int, underlying: View? = null) {
        runCatching {
            view.cancelAnimation()
            view.removeAllAnimatorListeners()
            view.setAnimation(rawRes)
            view.repeatCount = 0
            view.progress = 0f
            view.visibility = View.VISIBLE
            // Hide the static glyph for the length of the animation. Leaving both visible drew every
            // control twice (the "ghost" icon) until the Lottie finished.
            underlying?.visibility = View.INVISIBLE
            view.addAnimatorListener(object : AnimatorListenerAdapter() {
                override fun onAnimationEnd(animation: Animator) {
                    view.visibility = View.GONE
                    underlying?.visibility = View.VISIBLE
                }
                override fun onAnimationCancel(animation: Animator) {
                    view.visibility = View.GONE
                    underlying?.visibility = View.VISIBLE
                }
            })
            view.playAnimation()
        }.onFailure {
            view.visibility = View.GONE
            underlying?.visibility = View.VISIBLE
        }
    }

    /** Spotify keeps its own "devices" glyph; every other player gets the generic ColorOS output (broadcast) glyph. */
    private fun outputGlyph(alert: LiveAlert): Int =
        if (alert.packageName == com.livealerts.capsule.data.SupportedApps.SPOTIFY) R.drawable.seedling_spotify_devices
        else R.drawable.seedling_output_dark

    private fun setTextIfChanged(view: TextView, value: CharSequence) {
        // TextView.setText always re-lays-out and restarts the marquee, even for identical text.
        if (view.text.toString() != value.toString()) view.text = value
    }

    private fun sameArtwork(a: Bitmap?, b: Bitmap?): Boolean {
        if (a === b) return true
        if (a == null || b == null) return false
        return runCatching {
            !a.isRecycled && !b.isRecycled && a.width == b.width && a.height == b.height && a.sameAs(b)
        }.getOrDefault(false)
    }

    private fun updateSurfaceTint() {
        glassDrawable.setMaterial(
            com.livealerts.capsule.util.OplusMaterial.spec(
                com.livealerts.capsule.util.OplusMaterial.Card.NORMAL, com.livealerts.capsule.util.OplusMaterial.isDark(this)
            )
        )
        glassDrawable.update(currentBlurActive, accentColor)
        syncBackdropBlur()
        if (background !== glassDrawable) background = glassDrawable
        if (foreground !== rimDrawable) foreground = rimDrawable
    }

    private fun bindRecommendations(images: List<Bitmap>) {
        if (images.isEmpty() && recommendationStrip.visibility == View.GONE && recommendationRow.childCount == 0) return
        recommendationRow.removeAllViews()
        if (images.isEmpty()) {
            recommendationStrip.visibility = View.GONE
            return
        }
        val itemSize = (65f * resources.displayMetrics.density).toInt()
        val gap = (4f * resources.displayMetrics.density).toInt()
        images.take(6).forEachIndexed { index, bitmap ->
            val image = ImageView(context).apply {
                setImageBitmap(bitmap)
                scaleType = ImageView.ScaleType.CENTER_CROP
                background = roundedDrawable(8f, Color.TRANSPARENT)
                clipToOutline = true
                contentDescription = "Recommended media ${index + 1}"
            }
            val params = LinearLayout.LayoutParams(itemSize, itemSize)
            if (index > 0) params.marginStart = gap
            recommendationRow.addView(image, params)
        }
        recommendationStrip.visibility = View.VISIBLE
    }

    private fun animateArtworkColor(target: Int) {
        colorAnimator?.cancel()
        val start = accentColor
        if (start == target) return
        colorAnimator = ValueAnimator.ofArgb(start, target).apply {
            duration = 420L
            addUpdateListener { animator ->
                accentColor = animator.animatedValue as Int
                bgLight.setArtworkColor(accentColor)
                seek.setArtworkColor(accentColor)
                updateSurfaceTint()
            }
            start()
        }
    }

    private fun colorFromArtwork(bitmap: Bitmap?): Int {
        if (bitmap == null || bitmap.isRecycled || bitmap.width <= 0 || bitmap.height <= 0) {
            return NEUTRAL_ACCENT
        }
        // Palette generation is slow enough to delay the first frame of the open animation, and this view is
        // recreated on every open. Reuse the colour of the last artwork if it is the same picture.
        val cachedArt = paletteCacheArt?.get()
        if (cachedArt != null && sameArtwork(cachedArt, bitmap)) return paletteCacheColor
        return runCatching { pastelAccent(bitmap) }.getOrDefault(NEUTRAL_ACCENT).also {
            paletteCacheArt = java.lang.ref.WeakReference(bitmap)
            paletteCacheColor = it
        }
    }

    /**
     * Accent used for the progress bar, the edge light and the glass tint. Like the real card it is the most vivid
     * colour of the artwork (not just the most common one: white-heavy covers still give their pink/blue), lifted to
     * a soft pastel so it glows on the black glass instead of turning into a dark, muddy fill.
     */
    private fun pastelAccent(bitmap: Bitmap): Int {
        val palette = Palette.from(bitmap).maximumColorCount(24).generate()
        val hsl = FloatArray(3)
        var best = 0
        var bestScore = 0f
        var bestSat = 0f
        for (sw in palette.swatches) {
            ColorUtils.colorToHSL(sw.rgb, hsl)
            val sat = hsl[1]; val light = hsl[2]
            if (light < 0.10f || light > 0.97f) continue // pure black / white are not accent colours
            val v = 0.12f + sat
            val score = sw.population * v * v
            if (score > bestScore) { bestScore = score; best = sw.rgb; bestSat = sat }
        }
        if (best == 0 || bestSat < 0.10f) return NEUTRAL_ACCENT // grey / monochrome artwork
        ColorUtils.colorToHSL(best, hsl)
        hsl[1] = hsl[1].coerceIn(0.50f, 0.90f)
        hsl[2] = 0.72f
        return ColorUtils.HSLToColor(hsl)
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        syncBackdropBlur()
    }

    /** Creates/removes the backdrop blur to match [currentBlurActive]. Safe to call any time (bind order vs attach order). */
    private fun syncBackdropBlur() {
        if (!isAttachedToWindow) return
        if (currentBlurActive) {
            if (backdropBlurCreated) return
            val d = resources.displayMetrics.density
            val spec = com.livealerts.capsule.util.OplusMaterial.spec(
                com.livealerts.capsule.util.OplusMaterial.Card.NORMAL, com.livealerts.capsule.util.OplusMaterial.isDark(this)
            )
            glassDrawable.setMaterial(spec)
            val blur = com.livealerts.capsule.util.BackdropBlur.create(this, (32f * d).toInt(), (SeedlingCardRadiusDp - BlurInsetDp) * d, spec)
            if (blur != null) { glassDrawable.setBackdropBlur(blur); backdropBlurCreated = true }
        } else if (backdropBlurCreated) {
            glassDrawable.setBackdropBlur(null)
            backdropBlurCreated = false
        }
    }

    override fun onDetachedFromWindow() {
        glassDrawable.setBackdropBlur(null)
        backdropBlurCreated = false
        colorAnimator?.cancel()
        colorAnimator = null
        morphAnimator?.cancel()
        morphAnimator = null
        flipAnimator?.cancel()
        flipAnimator = null
        rotationY = 0f
        scrubbing = false
        bgLight.clearTouchLight()
        super.onDetachedFromWindow()
    }

    private fun roundedDrawable(radiusDp: Float, color: Int): GradientDrawable =
        roundedDrawable(radiusDp, color, Color.TRANSPARENT, resources.displayMetrics.density)

    private fun roundedDrawable(radiusDp: Float, color: Int, strokeColor: Int, density: Float): GradientDrawable =
        GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            setColor(color)
            cornerRadius = radiusDp * density
            if (strokeColor != Color.TRANSPARENT) setStroke((density).toInt().coerceAtLeast(1), strokeColor)
        }

    private fun formatClock(seconds: Long): String {
        val safe = seconds.coerceAtLeast(0L)
        val minutes = safe / 60L
        val remainder = safe % 60L
        return if (minutes >= 60L) String.format("%d:%02d:%02d", minutes / 60L, minutes % 60L, remainder)
        else String.format("%02d:%02d", minutes, remainder)
    }
}
