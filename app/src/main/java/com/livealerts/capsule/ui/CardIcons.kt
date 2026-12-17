package com.livealerts.capsule.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Hand-drawn glyphs that match the reference artwork better than stock Material icons. */

@Composable
fun SkipGlyph(forward: Boolean, modifier: Modifier = Modifier, size: Dp = 26.dp, color: Color = Color.White) {
    Canvas(modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val barW = w * 0.15f
        val tri = Path().apply {
            if (forward) {
                moveTo(0f, h * 0.10f); lineTo(w * 0.78f, h * 0.5f); lineTo(0f, h * 0.90f)
            } else {
                moveTo(w, h * 0.10f); lineTo(w * 0.22f, h * 0.5f); lineTo(w, h * 0.90f)
            }
            close()
        }
        drawPath(tri, color)
        drawRoundRect(
            color,
            topLeft = Offset(if (forward) w - barW else 0f, h * 0.10f),
            size = Size(barW, h * 0.80f),
            cornerRadius = CornerRadius(barW / 3f)
        )
    }
}

/** Audio-output / cast glyph: two rings, a dot and a base triangle. */
@Composable
fun AudioOutputGlyph(modifier: Modifier = Modifier, size: Dp = 28.dp, color: Color = Color.White) {
    Canvas(modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val c = Offset(w / 2f, h * 0.42f)
        val sw = 2.dp.toPx()
        drawCircle(color, radius = w * 0.44f, center = c, style = Stroke(sw))
        drawCircle(color, radius = w * 0.21f, center = c, style = Stroke(sw))
        drawCircle(color, radius = w * 0.06f, center = c)
        val p = Path().apply {
            moveTo(w * 0.25f, h * 0.98f); lineTo(w * 0.75f, h * 0.98f); lineTo(c.x, h * 0.62f); close()
        }
        drawPath(p, color)
    }
}

@Composable
fun StopwatchGlyph(modifier: Modifier = Modifier, size: Dp = 44.dp, ring: Color = Color(0xFF7FA6FF)) {
    Canvas(modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val c = Offset(w / 2f, h * 0.57f)
        val r = w * 0.38f
        val sw = 2.2.dp.toPx()
        drawCircle(ring, radius = r, center = c, style = Stroke(sw))
        drawLine(ring, Offset(c.x, c.y - r), Offset(c.x, h * 0.14f), strokeWidth = sw, cap = StrokeCap.Round)
        drawRoundRect(ring, Offset(w * 0.40f, h * 0.05f), Size(w * 0.20f, h * 0.09f), CornerRadius(2.dp.toPx()))
        drawLine(
            Color.White, c, Offset(c.x + r * 0.34f, c.y - r * 0.72f),
            strokeWidth = 2.6.dp.toPx(), cap = StrokeCap.Round
        )
        drawCircle(Color.White, radius = 2.6.dp.toPx(), center = c)
    }
}
