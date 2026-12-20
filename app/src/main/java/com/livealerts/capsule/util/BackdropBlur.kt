package com.livealerts.capsule.util

import android.graphics.drawable.Drawable
import android.util.Log
import android.os.Build
import android.view.View
import org.lsposed.hiddenapibypass.HiddenApiBypass
import java.util.Collections
import java.util.WeakHashMap

/**
 * Per-view backdrop blur, clipped to a rounded rectangle.
 *
 * Path 1 (ColorOS, preferred): com.oplus.view.ViewRootManager, exactly like COUIBackgroundBlurBuilder.applyBlurBackground:
 *   getBackgroundBlurDrawable() + setBlurParams(OplusBlurParam{type FAST_KAWASE, material(bottom, top, mode),
 *   smooth corner weight 2.0, G2 corner type}) + setBlurRadius(). The compositor does the ColorDodge/Overlay mix.
 * Path 2 (any device): ViewRootImpl.createBackgroundBlurDrawable() (AOSP), blur only. The caller paints the
 *   two OEM layers on top with [OplusMaterial.drawFallbackLayers].
 *
 * Both are hidden APIs and need the exemption from [init]. If neither is available [supported] is false.
 */
object BackdropBlur {
    @Volatile var supported: Boolean = false
        private set

    // Keeps each ViewRootManager alive as long as its drawable, and records which drawables got the OEM material.
    private val oemHandles: MutableMap<Drawable, Any> = Collections.synchronizedMap(WeakHashMap())

    fun init() {
        supported = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) HiddenApiBypass.addHiddenApiExemptions("L")
            Class.forName("android.view.ViewRootImpl").getMethod("createBackgroundBlurDrawable")
            true
        }.getOrDefault(false)
    }

    /** True when [d] was created through the OEM path, i.e. the compositor already applies the two-layer material. */
    fun hasOemMaterial(d: Drawable?): Boolean = d != null && oemHandles.containsKey(d)

    /** Must be called while [view] is attached to a window. Returns null when unsupported. */
    @Volatile private var oemMissing = false

    /**
     * ColorOS only: returns the ViewRootManager blur drawable (compositor applies the two-layer material).
     * On every other device this returns null and the backdrop comes from the overlay window's FLAG_BLUR_BEHIND
     * (see CapsuleWindowHost). [allowAosp] re-enables the old per-card AOSP blur (it would double-blur on top of the window blur).
     */
    fun create(view: View, radiusPx: Int, cornerPx: Float, material: OplusMaterial.Spec? = null, allowAosp: Boolean = false): Drawable? {
        if (!supported || oemMissing && !allowAosp) return null
        if (material != null && !oemMissing) {
            createOem(view, radiusPx, cornerPx, material)?.let {
                Log.i(TAG, "path=OEM ViewRootManager mode=${material.blendMode} top=#${Integer.toHexString(material.topLayer)} bottom=#${Integer.toHexString(material.bottomLayer)}")
                return it
            }
            oemMissing = true
            Log.i(TAG, "path=window FLAG_BLUR_BEHIND backdrop (ViewRootManager unavailable)")
        }
        return if (allowAosp) createAosp(view, radiusPx, cornerPx) else null
    }

    private const val TAG = "OplusGlass"

    private fun createOem(view: View, radiusPx: Int, cornerPx: Float, m: OplusMaterial.Spec): Drawable? = runCatching {
        val paramCls = Class.forName("com.oplus.graphics.OplusBlurParam")
        val param = paramCls.getConstructor().newInstance()
        paramCls.getMethod("setBlurType", Int::class.javaPrimitiveType)
            .invoke(param, OplusMaterial.BLUR_TYPE_FAST_KAWASE)
        paramCls.getMethod("setMaterialParams", Int::class.javaPrimitiveType, FloatArray::class.java, FloatArray::class.java)
            .invoke(param, m.blendMode, m.bottomFloats, m.topFloats)
        paramCls.getMethod("setSmoothCornerWeight", Float::class.javaPrimitiveType)
            .invoke(param, OplusMaterial.DEFAULT_SMOOTH_CORNER_WEIGHT)
        runCatching {
            paramCls.getMethod("setSmoothCornerType", Int::class.javaPrimitiveType)
                .invoke(param, OplusMaterial.SMOOTH_CORNER_TYPE_G2)
        }

        val vrmCls = Class.forName("com.oplus.view.ViewRootManager")
        val vrm = vrmCls.getConstructor(View::class.java).newInstance(view)
        val d = vrmCls.getMethod("getBackgroundBlurDrawable").invoke(vrm) as? Drawable
            ?: return@runCatching null
        vrmCls.getMethod("setBlurParams", paramCls).invoke(vrm, param)
        vrmCls.getMethod("setBlurRadius", Int::class.javaPrimitiveType).invoke(vrm, radiusPx)
        runCatching { d.javaClass.getMethod("setCornerRadius", Float::class.javaPrimitiveType).invoke(d, cornerPx) }
        oemHandles[d] = vrm
        d
    }.onFailure { Log.w(TAG, "OEM path failed: $it") }.getOrNull()

    private fun createAosp(view: View, radiusPx: Int, cornerPx: Float): Drawable? = runCatching {
        val root = View::class.java.getMethod("getViewRootImpl").invoke(view) ?: return@runCatching null
        val d = root.javaClass.getMethod("createBackgroundBlurDrawable").invoke(root) as Drawable
        val c = d.javaClass
        c.getMethod("setBlurRadius", Int::class.javaPrimitiveType).invoke(d, radiusPx)
        c.getMethod("setCornerRadius", Float::class.javaPrimitiveType).invoke(d, cornerPx)
        c.getMethod("setColor", Int::class.javaPrimitiveType).invoke(d, 0)
        d
    }.getOrNull()
}
