package com.livealerts.capsule.util

import android.graphics.drawable.Drawable
import android.os.Build
import android.view.View
import org.lsposed.hiddenapibypass.HiddenApiBypass

/**
 * Per-view backdrop blur, clipped to a rounded rectangle.
 *
 * This is what SystemUI (and ColorOS's ViewRootManager blur) uses: ViewRootImpl.createBackgroundBlurDrawable().
 * Unlike WindowManager.LayoutParams.FLAG_BLUR_BEHIND it blurs ONLY the area the drawable is drawn into
 * and follows the corner radius, so nothing outside the card gets blurred.
 *
 * It is a hidden API, so it needs the exemption from [init]. If it is unavailable [supported] is false and
 * the cards fall back to their denser no-blur glass.
 */
object BackdropBlur {
    @Volatile var supported: Boolean = false
        private set

    fun init() {
        supported = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) HiddenApiBypass.addHiddenApiExemptions("L")
            Class.forName("android.view.ViewRootImpl").getMethod("createBackgroundBlurDrawable")
            true
        }.getOrDefault(false)
    }

    /** Must be called while [view] is attached to a window. Returns null when unsupported. */
    fun create(view: View, radiusPx: Int, cornerPx: Float): Drawable? {
        if (!supported) return null
        return runCatching {
            val root = View::class.java.getMethod("getViewRootImpl").invoke(view) ?: return null
            val d = root.javaClass.getMethod("createBackgroundBlurDrawable").invoke(root) as Drawable
            val c = d.javaClass
            c.getMethod("setBlurRadius", Int::class.javaPrimitiveType).invoke(d, radiusPx)
            c.getMethod("setCornerRadius", Float::class.javaPrimitiveType).invoke(d, cornerPx)
            c.getMethod("setColor", Int::class.javaPrimitiveType).invoke(d, 0)
            d
        }.getOrNull()
    }
}
