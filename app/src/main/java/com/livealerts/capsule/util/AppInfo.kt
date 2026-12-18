package com.livealerts.capsule.util

import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import androidx.core.graphics.drawable.toBitmap
import java.util.concurrent.ConcurrentHashMap

object AppInfo {
    private lateinit var pm: PackageManager
    private var selfPackage: String = ""
    private val labels = ConcurrentHashMap<String, String>()
    private val icons = ConcurrentHashMap<String, Bitmap>()

    fun init(context: Context) {
        pm = context.applicationContext.packageManager
        selfPackage = context.applicationContext.packageName
    }

    fun label(pkg: String): String = labels.getOrPut(pkg) {
        runCatching { pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString() }
            .getOrElse { pkg.substringAfterLast('.').replaceFirstChar { c -> c.uppercase() } }
    }

    fun icon(pkg: String): Bitmap? {
        icons[pkg]?.let { return it }
        val bmp = runCatching { pm.getApplicationIcon(pkg).toBitmap(192, 192) }.getOrNull() ?: return null
        icons[pkg] = bmp
        return bmp
    }

    /** The player's icon, or this app's own icon when the player is not installed (test cards). */
    fun iconOrSelf(pkg: String): Bitmap? = icon(pkg) ?: icon(selfPackage)
}
