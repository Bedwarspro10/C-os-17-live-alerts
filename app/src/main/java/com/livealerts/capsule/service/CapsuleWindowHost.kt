package com.livealerts.capsule.service

import android.content.Context
import android.content.Intent
import android.graphics.PixelFormat
import android.provider.Settings
import android.view.Gravity
import android.view.MotionEvent
import android.view.WindowInsets
import android.view.WindowManager
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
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
import com.livealerts.capsule.util.OverlayLifecycleOwner
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import java.util.function.Consumer
import kotlin.math.abs
import kotlin.math.roundToInt

data class CutoutInfo(val centerX: Float, val centerY: Float, val width: Float, val height: Float) {
    val bottom: Float get() = centerY + height / 2f
}

/**
 * Owns the overlay for the whole feature – the single manager, created once by [LiveAlertsOverlayService]:
 *  - the **capsule window**: tiny, pinned to the real display cutout;
 *  - the **stack window**: the stacked glass cards, placed just below the cutout. It is a separate window so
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
    private var capsuleView: ComposeView? = null
    private var stackView: ComposeView? = null
    private var blurListenerRegistered = false

    private val blurListener = Consumer<Boolean> { enabled -> blurEnabled.value = enabled }

    private val baseFlags =
        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
            WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
            WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS

    private val capsuleParams = WindowManager.LayoutParams(
        WindowManager.LayoutParams.WRAP_CONTENT,
        WindowManager.LayoutParams.WRAP_CONTENT,
        windowType, baseFlags, PixelFormat.TRANSLUCENT
    ).apply {
        gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
        layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
        title = "LiveAlertsCapsule"
    }

    private val stackParams = WindowManager.LayoutParams(
        WindowManager.LayoutParams.WRAP_CONTENT,
        WindowManager.LayoutParams.WRAP_CONTENT,
        windowType, baseFlags or WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH, PixelFormat.TRANSLUCENT
    ).apply {
        gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
        layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
        title = "LiveAlertsStack"
    }

    fun attach() {
        if (capsuleView != null) return
        owner.start()
        cutout.value = readCutout(null)
        blurEnabled.value = readBlurEnabled()

        val capsule = newComposeView { CapsuleContent() }
        val stack = newComposeView { StackContent() }.apply {
            // Tapping anywhere outside the cards folds the stack back into the capsule.
            setOnTouchListener { _, ev ->
                if (ev.action == MotionEvent.ACTION_OUTSIDE) AlertRepository.setExpanded(false)
                false
            }
        }
        capsuleView = capsule
        stackView = stack
        applyParams()

        // Stack first so it sits below the capsule in z-order.
        val ok = runCatching {
            wm.addView(stack, stackParams)
            wm.addView(capsule, capsuleParams)
        }.isSuccess
        if (!ok) {
            runCatching { wm.removeViewImmediate(stack) }
            capsuleView = null; stackView = null
            owner.stop()
            return
        }

        runCatching {
            wm.addCrossWindowBlurEnabledListener(context.mainExecutor, blurListener)
            blurListenerRegistered = true
        }

        scope.launch {
            combine(cutout, SettingsStore.state, AlertRepository.expanded, blurEnabled) { _, _, _, _ -> }
                .collect { applyParams() }
        }
    }

    fun detach() {
        scope.cancel()
        if (blurListenerRegistered) {
            runCatching { wm.removeCrossWindowBlurEnabledListener(blurListener) }
            blurListenerRegistered = false
        }
        capsuleView?.let { v -> runCatching { wm.removeViewImmediate(v) } }
        stackView?.let { v ->
            v.setOnTouchListener(null)
            runCatching { wm.removeViewImmediate(v) }
        }
        capsuleView = null
        stackView = null
        owner.stop()
    }

    fun refreshCutout() {
        cutout.value = readCutout(null)
    }

    private fun newComposeView(content: @Composable () -> Unit) = ComposeView(context).apply {
        setViewTreeLifecycleOwner(owner)
        setViewTreeSavedStateRegistryOwner(owner)
        setViewTreeViewModelStoreOwner(owner)
        setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnDetachedFromWindow)
        setContent(content)
    }

    // ---------------------------------------------------------------- window params

    private var capsuleKey: List<Int>? = null
    private var stackKey: List<Int>? = null

    private fun applyParams() {
        val s = SettingsStore.state.value
        val c = cutout.value
        val d = density
        val screenW = wm.currentWindowMetrics.bounds.width()
        val pillH = CapsuleSpec.CompactHeight.value * d

        // Capsule: centred on the detected cutout (never a hard-coded device position).
        capsuleParams.x = (c.centerX - screenW / 2f + s.offsetXDp * d).roundToInt()
        capsuleParams.y = (c.centerY - pillH / 2f + s.offsetYDp * d).roundToInt()
        // Fixed window size (widest case incl. both badge gutters): Compose animates inside it, so the
        // window is never re-measured mid-animation and cannot jitter. Even pixel width keeps it pixel-exact.
        val slotDp = CapsuleSpec.CompactSlot.value + s.extraWidthDp
        val cutDp = c.width / d + CapsuleSpec.EarMargin.value * 2f
        val gutterDp = CapsuleSpec.CompactHeight.value + 6f
        capsuleParams.width = ((cutDp + slotDp * 2f + gutterDp * 2f) * d).roundToInt() and 1.inv()
        capsuleParams.height = pillH.roundToInt()

        // Stack: centred on the screen, directly under the cutout.
        stackParams.x = 0
        stackParams.y = (c.bottom + 2f * d + s.offsetYDp * d).roundToInt()

        // Android 12+ blur-behind (window level). Only while the stack is open, on the stack window only.
        if (s.blur && blurEnabled.value && AlertRepository.expanded.value) {
            stackParams.flags = stackParams.flags or WindowManager.LayoutParams.FLAG_BLUR_BEHIND
            stackParams.blurBehindRadius = (CapsuleSpec.BlurRadius.value * d).roundToInt()
        } else {
            stackParams.flags = stackParams.flags and WindowManager.LayoutParams.FLAG_BLUR_BEHIND.inv()
            stackParams.blurBehindRadius = 0
        }

        val ck = listOf(capsuleParams.x, capsuleParams.y, capsuleParams.width, capsuleParams.height)
        if (ck != capsuleKey) {
            capsuleKey = ck
            capsuleView?.takeIf { it.isAttachedToWindow }?.let { runCatching { wm.updateViewLayout(it, capsuleParams) } }
        }
        val sk = listOf(stackParams.x, stackParams.y, stackParams.flags, stackParams.blurBehindRadius)
        if (sk != stackKey) {
            stackKey = sk
            stackView?.takeIf { it.isAttachedToWindow }?.let { runCatching { wm.updateViewLayout(it, stackParams) } }
        }
    }

    private fun readBlurEnabled(): Boolean = runCatching { wm.isCrossWindowBlurEnabled }.getOrDefault(false)

    // ---------------------------------------------------------------- cutout

    private fun fallbackCutout(): CutoutInfo {
        val d = context.resources.displayMetrics
        return CutoutInfo(d.widthPixels / 2f, 20f * d.density, 24f * d.density, 24f * d.density)
    }

    private fun readCutout(insets: WindowInsets?): CutoutInfo {
        val bounds = wm.currentWindowMetrics.bounds
        // Absolute (display) coordinates only. View insets are relative to the window's own position, so
        // reading them after moving the window moved the cutout again -> the capsule kept shifting/shaking.
        val cut = runCatching { context.display?.cutout }.getOrNull()
            ?: runCatching { wm.currentWindowMetrics.windowInsets.displayCutout }.getOrNull()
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
        val alerts by AlertRepository.alerts.collectAsState()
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

        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            LiveAlertCapsule(
                alerts = alerts,
                primaryIndex = AlertRepository.primaryIndex(alerts, selected),
                expanded = expanded,
                layout = layout,
                glowEnabled = settings.contourGlow,
                onToggleExpand = { AlertRepository.toggleExpanded() },
                onCycle = { AlertRepository.cycle(it) }
            )
        }
    }

    @Composable
    private fun StackContent() {
        val alerts by AlertRepository.alerts.collectAsState()
        val expanded by AlertRepository.expanded.collectAsState()
        val settings by SettingsStore.state.collectAsState()
        val blurOn by blurEnabled.collectAsState()

        if (!settings.enabled) return

        // Cards are authored for a ~411dp-wide phone. On displays with a lower density (wider in dp) they
        // looked tiny, so the whole stack (cards, text, icons) is scaled up to fill the width. 0 = auto.
        val baseDensity = LocalDensity.current
        val screenDp = wm.currentWindowMetrics.bounds.width() / baseDensity.density
        val autoScale = ((screenDp - 8f) /
            (CapsuleSpec.CardWidthMax.value + CapsuleSpec.StackSideInset.value * 2f)).coerceIn(1f, 1.8f)
        val scale = if (settings.uiScale > 0f) settings.uiScale else autoScale
        val totalWidth = minOf(
            CapsuleSpec.CardWidthMax + CapsuleSpec.StackSideInset * 2,
            ((screenDp / scale) - 8f).dp
        )
        val handlers = remember {
            CardHandlers(
                onAction = { AlertRepository.perform(it) },
                onMedia = { id, action, frac -> AlertRepository.mediaAction(id, action, frac) },
                onOutput = { openAudioOutput(it) }
            )
        }

        CompositionLocalProvider(
            LocalDensity provides Density(baseDensity.density * scale, baseDensity.fontScale)
        ) {
            LiveAlertStack(
                alerts = alerts,
                visible = expanded,
                blurActive = settings.blur && blurOn,
                width = totalWidth,
                handlers = handlers,
                onCollapse = { AlertRepository.setExpanded(false) },
                onDismiss = { AlertRepository.dismiss(it) },
                onOpen = { open(it) }
            )
        }
    }
}
