package com.livealerts.capsule.ui

import android.graphics.Path
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sign
import kotlin.math.sin

/**
 * ColorOS "smooth" rounded rectangle: each corner is a superellipse (exponent [n]), not a circular arc.
 * This is the same shape the OEM MultiLight shader uses for the card outline (sdRoundRect with weight 3), so the
 * clip, the glass, the rim and the shader light all share one contour and the edge glow never gets cut at the corners.
 */
object SmoothShape {
    private const val STEPS = 18

    fun path(left: Float, top: Float, right: Float, bottom: Float, radius: Float, n: Float = 3f, out: Path = Path()): Path {
        out.reset()
        val r = min(radius, min((right - left) / 2f, (bottom - top) / 2f)).coerceAtLeast(0f)
        if (r <= 0.5f) {
            out.addRect(left, top, right, bottom, Path.Direction.CW)
            return out
        }
        val e = 2f / n
        fun corner(cx: Float, cy: Float, fromDeg: Float, first: Boolean) {
            for (i in 0..STEPS) {
                val a = Math.toRadians((fromDeg + 90f * i / STEPS).toDouble())
                val c = cos(a).toFloat()
                val s = sin(a).toFloat()
                val x = cx + r * sign(c) * abs(c).pow(e)
                val y = cy + r * sign(s) * abs(s).pow(e)
                if (first && i == 0) out.moveTo(x, y) else out.lineTo(x, y)
            }
        }
        corner(left + r, top + r, 180f, true)      // top-left, ends at the top edge
        corner(right - r, top + r, 270f, false)    // top-right
        corner(right - r, bottom - r, 0f, false)   // bottom-right
        corner(left + r, bottom - r, 90f, false)   // bottom-left
        out.close()
        return out
    }
}
