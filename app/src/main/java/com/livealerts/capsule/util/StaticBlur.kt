package com.livealerts.capsule.util

import android.content.Context
import android.graphics.Bitmap
import com.oplus.launcher.graphic.GaussianBlur
import java.util.concurrent.Executors

/**
 * Static wallpaper / artwork blur through the OEM libgaussgraphic.so (GaussianBlur JNI bridge).
 * OEM defaults: scale 0.25, radius 25, brightness 0.8. Never touches the main thread.
 * [available] is false when the library cannot load (non-arm64 device), callers then keep their existing look.
 */
object StaticBlur {
    const val SCALE = 0.25f
    const val RADIUS = 25
    const val BRIGHTNESS = 0.8f

    private val executor = Executors.newSingleThreadExecutor { r -> Thread(r, "static-blur").apply { isDaemon = true } }

    @Volatile private var loadFailed = false
    val available: Boolean get() = !loadFailed

    /** Blocking; call off the main thread. Does not recycle [src]. Returns null on any failure. */
    fun blur(context: Context, src: Bitmap?): Bitmap? {
        if (src == null || src.isRecycled || loadFailed) return null
        return try {
            GaussianBlur.setScreenWidth(context.applicationContext)
            val soft = if (src.config == Bitmap.Config.HARDWARE) src.copy(Bitmap.Config.ARGB_8888, false) else src
            val scaled = GaussianBlur.scaleBitmap(soft, SCALE) ?: return null
            // recycle = true only recycles our private scaled copy.
            GaussianBlur.getInstance().generateGaussianBitmap(scaled, RADIUS, BRIGHTNESS, true)
        } catch (e: UnsatisfiedLinkError) {
            loadFailed = true; null
        } catch (e: ExceptionInInitializerError) {
            loadFailed = true; null
        } catch (e: Throwable) {
            null
        }
    }

    fun blurAsync(context: Context, src: Bitmap?, onDone: (Bitmap?) -> Unit) {
        val app = context.applicationContext
        val handler = android.os.Handler(android.os.Looper.getMainLooper())
        executor.execute {
            val out = blur(app, src)
            handler.post { onDone(out) }
        }
    }
}
