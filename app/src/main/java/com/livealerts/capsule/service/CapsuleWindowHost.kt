package com.livealerts.capsule.service

import android.animation.ValueAnimator
import android.content.Context
import android.content.Intent
import android.graphics.PixelFormat
import android.provider.Settings
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowInsets
import android.view.WindowManager
import android.view.animation.DecelerateInterpolator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.livealerts.capsule.data.AlertRepository
import com.livealerts.capsule.data.SettingsStore
import com.livealerts.capsule.model.AlertKind
import com.livealerts.capsule.model.LiveAlert
import com.livealerts.capsule.ui.CapsuleLayout
import com.livealerts.capsule.ui.CapsuleSpec
import com.livealerts.capsule.ui.CardHandlers
import com.livealerts.capsule.ui.LiveAlertCapsule
import com.livealerts.capsule.ui.LiveAlertStack
import com.livealerts.capsule.ui.capsuleBadgeCandidates
import com.livealerts.capsule.util.OverlayLifecycleOwner
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.launch
import java.util.function.Consumer
import kotlin.math.abs
import kotlin.math.roundToInt

data class CutoutInfo(val centerX: Float, val centerY: Float, val width: Float, val height: Float) {
    val bottom: Float get() = centerY + height / 2f
}

/**
 * Owns the overlay for the whole feature – the single manager, created once by [LiveAlertsOverlayService]:
 *  - the **capsule window**: small and FIXED in size, pinned to the real display cutout. The pill morphs inside it
 *    (see LiveAlertCapsule); the window is only re-sized on discrete changes (badge added/removed, calibration), never
 *    per animation frame, and it stops being touchable whenever there is no pill to touch;
 *  - the **stack window**: the stacked glass cards, placed just below the cutout, with a FIXED width (the widest card
 *    plus its side margin) centred at the top. It is a separate window so
 *    that the window-level blur-behind (the only public blur API for overlays) covers the cards and not the
 *    status-bar strip around the capsule.
 * Both share one lifecycle owner and are removed together in [detach].
 *
 * [context] must be a window context (TYPE_APPLICATION_OVERLAY) or an AccessibilityService.
 */
class CapsuleWindowHost(private val context: Context, private val windowType: Int) {

    private val wm: WindowManager = context.getSystemService(WindowManager::class.java)
    private val density get() = context.resources.displayMetrics.density
    private val owner = OverlayLifecycleOwner()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val cutout = MutableStateFlow(fallbackCutout())
    private val blurEnabled = MutableStateFlow(readBlurEnabled())

    /**
     * 0..1 strength of the backdrop blur. It follows the card's own open (300 ms) / collapse (400 ms) morph, so the
     * blur grows and fades with the card instead of popping in or out at full size.
     */
    private var blurFraction = 0f
    private var blurAnimator: ValueAnimator? = null
    private var blurView: View? = null
    private var capsuleView: ComposeView? = null
    private var stackView: ComposeView? = null
    private var blurListenerRegistered = false
    private var capsuleShrinkJob: Job? = null
    private var capsuleShrinkTarget = -1

    // Last geometry actually handed to WindowManager for each window. updateViewLayout() is an IPC that forces a
    // relayout; calling it with unchanged params (it used to run on every alert update and on EVERY frame of the
    // blur ramp) stalls the frames of the open/close morph and is a main source of the stutter.
    private var lastStackKey: List<Int>? = null
    private var lastCapsuleKey: List<Int>? = null
    private var lastBlurKey: List<Int>? = null

    private fun keyOf(p: WindowManager.LayoutParams) =
        listOf(p.x, p.y, p.width, p.height, p.flags, p.blurBehindRadius)

    private val blurListener = Consumer<Boolean> { enabled -> blurEnabled.value = enabled && com.livealerts.capsule.util.BackdropBlur.supported }

    private val baseFlags =
        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
            WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
            WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS

    // Real size is set in applyCapsuleWindow() before the view is added; it is never WRAP_CONTENT, so the pill's
    // width/height spring cannot trigger a window relayout.
    private val capsuleParams = WindowManager.LayoutParams(
        1,
        1,
        windowType, baseFlags, PixelFormat.TRANSLUCENT
    ).apply {
        gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
        layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
        title = "LiveAlertsCapsule"
    }

    // Fixed width (set in applyParams); height wraps the cards. FLAG_NOT_TOUCH_MODAL + FLAG_WATCH_OUTSIDE_TOUCH:
    // touches outside the window reach the apps below and also arrive here as ACTION_OUTSIDE to fold the stack.
    private val stackParams = WindowManager.LayoutParams(
        1,
        WindowManager.LayoutParams.WRAP_CONTENT,
        windowType, baseFlags or WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH, PixelFormat.TRANSLUCENT
    ).apply {
        gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
        layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
        title = "LiveAlertsStack"
    }

    /**
     * The backdrop-blur window. It is separate from the stack window on purpose: FLAG_BLUR_BEHIND blurs the whole
     * frame of the window that carries it, so it lives on a content-free, untouchable window that is sized to the
     * card rectangle only (no shadow margin, no swipe-nudge margin). Everything outside it stays sharp.
     */
    private val blurParams = WindowManager.LayoutParams(
        1, 1,
        windowType,
        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
            WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
            WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
            WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
        PixelFormat.TRANSLUCENT
    ).apply {
        gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
        layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
        title = "LiveAlertsBlur"
    }

    fun attach() {
        if (capsuleView != null) return
        lastStackKey = null; lastCapsuleKey = null; lastBlurKey = null
        owner.start()
        cutout.value = readCutout(null)
        blurEnabled.value = readBlurEnabled()

        // Cutout is read from the display / window metrics only. Reading it from this window's own insets
        // fed window-local coordinates back into the window position and made the capsule drift sideways.
        val capsule = newComposeView { CapsuleContent() }
        val blur = View(context)
        val stack = newComposeView { StackContent() }.apply {
            // The blur window tracks the laid-out size of the stack, so re-fit it when that changes.
            addOnLayoutChangeListener { _, l, t, r, b, ol, ot, or2, ob ->
                if (r - l != or2 - ol || b - t != ob - ot) applyBlurWindow()
            }
            // Tapping anywhere outside the cards folds the stack back into the capsule.
            setOnTouchListener { _, ev ->
                if (ev.action == MotionEvent.ACTION_OUTSIDE) AlertRepository.setExpanded(false)
                false
            }
        }
        capsuleView = capsule
        stackView = stack
        blurView = blur
        applyParams()

        // z-order, bottom to top: blur backing, stack, capsule.
        val ok = runCatching {
            wm.addView(blur, blurParams)
            wm.addView(stack, stackParams)
            wm.addView(capsule, capsuleParams)
        }.isSuccess
        if (!ok) {
            runCatching { wm.removeViewImmediate(blur) }
            runCatching { wm.removeViewImmediate(stack) }
            capsuleView = null; stackView = null; blurView = null
            owner.stop()
            return
        }

        runCatching {
            wm.addCrossWindowBlurEnabledListener(context.mainExecutor, blurListener)
            blurListenerRegistered = true
        }

        // Blur strength follows the card morph: ramp up with the 300 ms open, ramp down with the 400 ms collapse.
        scope.launch {
            AlertRepository.expanded.collect { open ->
                animateBlurTo(if (open) 1f else 0f, if (open) 300L else 400L)
            }
        }

        // Window geometry depends on the cutout, settings, blur availability, which alerts exist (badge slot, card
        // width), the selected alert and the expanded state (touchability). All of these are discrete changes.
        scope.launch {
            merge<Any?>(
                cutout, SettingsStore.state, blurEnabled,
                AlertRepository.alerts, AlertRepository.selectedId, AlertRepository.expanded
            ).collect { applyParams() }
        }
    }

    fun detach() {
        capsuleShrinkJob?.cancel()
        capsuleShrinkJob = null
        scope.cancel()
        blurAnimator?.cancel()
        blurAnimator = null
        if (blurListenerRegistered) {
            runCatching { wm.removeCrossWindowBlurEnabledListener(blurListener) }
            blurListenerRegistered = false
        }
        capsuleView?.let { v -> runCatching { wm.removeViewImmediate(v) } }
        stackView?.let { v ->
            v.setOnTouchListener(null)
            runCatching { wm.removeViewImmediate(v) }
        }
        blurView?.let { v -> runCatching { wm.removeViewImmediate(v) } }
        capsuleView = null
        stackView = null
        blurView = null
        owner.stop()
    }

    fun refreshCutout() {
        cutout.value = readCutout(null)
    }

    private fun newComposeView(content: @Composable () -> Unit) =
        ComposeView(androidx.appcompat.view.ContextThemeWrapper(context, com.livealerts.capsule.R.style.Theme_LiveAlerts)).apply {
            setViewTreeLifecycleOwner(owner)
            setViewTreeSavedStateRegistryOwner(owner)
            setViewTreeViewModelStoreOwner(owner)
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnDetachedFromWindow)
            setContent(content)
        }

    // ---------------------------------------------------------------- window params

    private fun screenWidthDp(): Dp = (wm.currentWindowMetrics.bounds.width() / density).dp

    /** Fixed stack window width: the widest card (+ side margin), capped to the screen. */
    private fun stackWindowWidthDp(): Dp =
        minOf(CapsuleSpec.CardWidthMax + CapsuleSpec.StackSideInset * 2, screenWidthDp() - 8.dp)

    /** Width of the cards themselves (+ side margin): a lone music card is 328 dp, not 392. */
    private fun stackContentWidthDp(alerts: List<LiveAlert>): Dp {
        val mediaOnly = alerts.take(CapsuleSpec.MaxStackCards)
            .let { shown -> shown.isNotEmpty() && shown.all { it.kind == AlertKind.MEDIA && it.media != null } }
        val cardWidth = if (mediaOnly) SeedlingCardWidth else CapsuleSpec.CardWidthMax
        return minOf(cardWidth + CapsuleSpec.StackSideInset * 2, screenWidthDp() - 8.dp)
    }

    private fun applyParams() {
        val s = SettingsStore.state.value
        val c = cutout.value
        val d = density
        val screenW = wm.currentWindowMetrics.bounds.width()

        applyCapsuleWindow(s.enabled, c, d, screenW)

        // Stack: fixed width, centred on the screen, directly under the cutout. (Blur lives on its own window,
        // see applyBlurWindow.)
        stackParams.width = (stackWindowWidthDp().value * d).roundToInt()
        stackParams.x = 0
        stackParams.y = (c.bottom + 2f * d + s.offsetYDp * d).roundToInt()

        stackView?.takeIf { it.isAttachedToWindow }?.let {
            val key = keyOf(stackParams)
            if (key != lastStackKey) { lastStackKey = key; runCatching { wm.updateViewLayout(it, stackParams) } }
        }
        applyBlurWindow()
    }

    /**
     * Capsule window: centred on the detected cutout (never a hard-coded device position), fixed height, and a
     * width that only follows DISCRETE state (calibration, badge slot). Growing is immediate; shrinking waits for
     * the badge's exit animation. While there is no visible pill (no alert, feature off, stack open) the window is
     * FLAG_NOT_TOUCHABLE so it can never swallow a touch.
     */
    private fun applyCapsuleWindow(enabled: Boolean, c: CutoutInfo, d: Float, screenW: Int) {
        val s = SettingsStore.state.value
        val visible = AlertRepository.alerts.value.filter { it.capsuleVisible }
        val hasCapsule = enabled && visible.isNotEmpty()
        val hasBadge = hasCapsule &&
            capsuleBadgeCandidates(visible, AlertRepository.primaryIndex(visible, AlertRepository.selectedId.value))
                .isNotEmpty()
        val layout = CapsuleLayout(
            cutoutWidth = (c.width / d).dp + CapsuleSpec.EarMargin * 2,
            extraWidth = s.extraWidthDp.dp,
            screenWidth = screenWidthDp()
        )
        val windowH = CapsuleSpec.CapsuleWindowHeight.value * d
        val desiredW = (CapsuleSpec.capsuleWindowWidth(layout.compactWidth, hasBadge).value * d)
            .roundToInt().coerceIn(1, screenW)

        capsuleParams.height = windowH.roundToInt()
        capsuleParams.x = (c.centerX - screenW / 2f + s.offsetXDp * d).roundToInt()
        capsuleParams.y = (c.centerY - windowH / 2f + s.offsetYDp * d).roundToInt()

        if (desiredW >= capsuleParams.width) {
            capsuleShrinkJob?.cancel()
            capsuleShrinkJob = null
            capsuleShrinkTarget = -1
            capsuleParams.width = desiredW
        } else if (capsuleShrinkTarget != desiredW) {
            capsuleShrinkTarget = desiredW
            capsuleShrinkJob?.cancel()
            capsuleShrinkJob = scope.launch {
                delay(CapsuleSpec.WindowShrinkDelayMs)
                capsuleParams.width = desiredW
                capsuleShrinkTarget = -1
                capsuleShrinkJob = null
                pushCapsuleWindow()
            }
        }

        val interactive = hasCapsule && !AlertRepository.expanded.value
        capsuleParams.flags = if (interactive) {
            capsuleParams.flags and WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE.inv()
        } else {
            capsuleParams.flags or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
        }
        pushCapsuleWindow()
    }

    private fun pushCapsuleWindow() {
        capsuleView?.takeIf { it.isAttachedToWindow }?.let {
            val key = keyOf(capsuleParams)
            if (key != lastCapsuleKey) { lastCapsuleKey = key; runCatching { wm.updateViewLayout(it, capsuleParams) } }
        }
    }

    private fun animateBlurTo(target: Float, durationMs: Long) {
        blurAnimator?.cancel()
        if (blurFraction == target) { applyBlurWindow(); return }
        blurAnimator = ValueAnimator.ofFloat(blurFraction, target).apply {
            duration = durationMs
            interpolator = DecelerateInterpolator(1.5f)
            addUpdateListener { blurFraction = it.animatedValue as Float; applyBlurWindow() }
            start()
        }
    }

    /**
     * Fits the blur window to the card rectangle (stack window minus its shadow / nudge margins) and sets the
     * blur strength. With no cards, blur off or blur unavailable the flag is cleared and nothing behind the
     * overlay is blurred at all.
     */
    private fun applyBlurWindow() {
        val d = density
        val stack = stackView
        val sideInset = CapsuleSpec.StackSideInset.value * d
        val topInset = CapsuleSpec.StackTopInset.value * d
        val stackW = stack?.width ?: 0
        val stackH = stack?.height ?: 0

        blurParams.x = 0
        blurParams.y = stackParams.y + topInset.roundToInt()
        // The card rectangle, not the (fixed, wider) window: a lone music card is narrower than the stack window.
        val contentWidthPx = stackContentWidthDp(AlertRepository.alerts.value).value * d
        blurParams.width = (contentWidthPx - 2f * sideInset).roundToInt().coerceAtLeast(1)
        blurParams.height = (stackH - 2f * topInset).roundToInt().coerceAtLeast(1)

        val radius = (CapsuleSpec.BlurRadius.value * d * blurFraction).roundToInt()
        // Window-level blur-behind is gone on purpose: it blurred the whole screen. Blur is now drawn per card
        // (see BackdropBlur / FrostedGlassDrawable / GlassSurface), clipped to the card shape.
        val on = false
        if (on) {
            blurParams.flags = blurParams.flags or WindowManager.LayoutParams.FLAG_BLUR_BEHIND
            blurParams.blurBehindRadius = radius
        } else {
            blurParams.flags = blurParams.flags and WindowManager.LayoutParams.FLAG_BLUR_BEHIND.inv()
            blurParams.blurBehindRadius = 0
        }
        blurView?.takeIf { it.isAttachedToWindow }?.let {
            val key = keyOf(blurParams)
            if (key != lastBlurKey) { lastBlurKey = key; runCatching { wm.updateViewLayout(it, blurParams) } }
        }
    }

    /** The media-output panel is only offered when some activity on this device can handle it. */
    private val outputPanelAvailable: Boolean by lazy {
        val pm = context.packageManager
        listOf(
            Intent("com.android.settings.panel.action.MEDIA_OUTPUT"),
            Intent(Settings.Panel.ACTION_VOLUME)
        ).any { pm.resolveActivity(it, 0) != null }
    }

    private fun readBlurEnabled(): Boolean =
        com.livealerts.capsule.util.BackdropBlur.supported && runCatching { wm.isCrossWindowBlurEnabled }.getOrDefault(false)

    // ---------------------------------------------------------------- cutout

    private fun fallbackCutout(): CutoutInfo {
        val d = context.resources.displayMetrics
        return CutoutInfo(d.widthPixels / 2f, 20f * d.density, 24f * d.density, 24f * d.density)
    }

    @Suppress("UNUSED_PARAMETER")
    private fun readCutout(insets: WindowInsets?): CutoutInfo {
        val bounds = wm.currentWindowMetrics.bounds
        // Display.getCutout() is in screen coordinates; window insets are relative to the window frame.
        val cut = runCatching { context.display?.cutout }.getOrNull()
            ?: wm.currentWindowMetrics.windowInsets.displayCutout
        val rect = cut?.boundingRects
            ?.filter { it.top <= 1 && it.width() > 0 }
            ?.minByOrNull { abs(it.exactCenterX() - bounds.width() / 2f) }
        return if (rect != null) {
            CutoutInfo(rect.exactCenterX(), rect.exactCenterY(), rect.width().toFloat(), rect.height().toFloat())
        } else {
            fallbackCutout().copy(centerX = bounds.width() / 2f)
        }
    }

    // ---------------------------------------------------------------- actions

    private fun startOutsideApp(intent: Intent): Boolean =
        runCatching { context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }.isSuccess

    private fun open(alert: LiveAlert) {
        val sent = alert.contentIntent?.let { runCatching { it.send() }.isSuccess } ?: false
        // Hotspot notifications usually carry a tether-settings intent; if not, open wireless settings.
        if (!sent && alert.kind == AlertKind.HOTSPOT) startOutsideApp(Intent(Settings.ACTION_WIRELESS_SETTINGS))
        AlertRepository.setExpanded(false)
    }

    /** Opens the system media-output picker; falls back to the public volume panel. Behaviour is OEM dependent. */
    private fun openAudioOutput(alert: LiveAlert) {
        val switcher = Intent("com.android.settings.panel.action.MEDIA_OUTPUT")
            .putExtra("com.android.settings.panel.extra.PACKAGE_NAME", alert.packageName)
        if (!startOutsideApp(switcher)) startOutsideApp(Intent(Settings.Panel.ACTION_VOLUME))
    }

    // ---------------------------------------------------------------- content

    @Composable
    private fun CapsuleContent() {
        val all by AlertRepository.alerts.collectAsState()
        val alerts = all.filter { it.capsuleVisible }
        val selected by AlertRepository.selectedId.collectAsState()
        val expanded by AlertRepository.expanded.collectAsState()
        val settings by SettingsStore.state.collectAsState()
        val cut by cutout.collectAsState()

        if (alerts.isEmpty() || !settings.enabled) return

        val d = density
        val screenWidthDp = (wm.currentWindowMetrics.bounds.width() / d).dp
        val layout = CapsuleLayout(
            cutoutWidth = (cut.width / d).dp + CapsuleSpec.EarMargin * 2,
            extraWidth = settings.extraWidthDp.dp,
            screenWidth = screenWidthDp
        )

        LiveAlertCapsule(
            alerts = alerts,
            primaryIndex = AlertRepository.primaryIndex(alerts, selected),
            expanded = expanded,
            layout = layout,
            glowEnabled = settings.contourGlow,
            onToggleExpand = { AlertRepository.toggleExpanded() },
            onCycle = { AlertRepository.cycle(it) },
            hasSeedlingCard = all.any { it.kind == AlertKind.MEDIA && it.media != null }
        )
    }

    @Composable
    private fun StackContent() {
        val alerts by AlertRepository.alerts.collectAsState()
        val expanded by AlertRepository.expanded.collectAsState()
        val settings by SettingsStore.state.collectAsState()
        val blurOn by blurEnabled.collectAsState()
        val cut by cutout.collectAsState()

        if (!settings.enabled) return

        val d = density
        val screenWidthDp = (wm.currentWindowMetrics.bounds.width() / d).dp
        // The window itself has a fixed width (widest card + side margin). The cards are as wide as they need to be
        // (a lone music card is 328 dp, not 392) and centred in it; the blur window follows the card width.
        val windowWidth = stackWindowWidthDp()
        val totalWidth = stackContentWidthDp(alerts)
        val handlers = remember(cut.centerX, cut.centerY) {
            CardHandlers(
                onAction = { AlertRepository.perform(it) },
                onMedia = { id, action, frac -> AlertRepository.mediaAction(id, action, frac) },
                onOutput = { openAudioOutput(it) },
                onMediaCustom = { id, action -> AlertRepository.mediaCustom(id, action) },
                outputAvailable = outputPanelAvailable,
                capsuleCenterXOnScreen = cut.centerX,
                capsuleCenterYOnScreen = cut.centerY
            )
        }

        LiveAlertStack(
            alerts = alerts,
            visible = expanded,
            blurActive = settings.blur && blurOn,
            width = totalWidth,
            windowWidth = windowWidth,
            handlers = handlers,
            onCollapse = { AlertRepository.setExpanded(false) },
            onDismiss = { AlertRepository.dismiss(it) },
            onOpen = { open(it) }
        )
    }
}

/** Expanded Seedling media card width (MediaControl.upk designWidth). */
private val SeedlingCardWidth = 328.dp
