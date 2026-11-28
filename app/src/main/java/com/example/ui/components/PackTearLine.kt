package com.example.ui.components

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke

/**
 * The tear line as it really sits on the pack: the mesh adds the projected points of the ripped edge each
 * frame, then [drawTearLine] puts a dashed guide on the part not torn yet, a gold glow along the torn part (fading
 * while the strip flies off) and a spark at the tip. Because it uses the projected points it stays on the
 * pack and on the rip, even while the pack turns.
 */
class PackTearLine(capacity: Int = 64) {
    private val xs = FloatArray(capacity)
    private val ys = FloatArray(capacity)
    private val along = FloatArray(capacity)
    private var count = 0
    private val path = Path()

    fun clear() {
        count = 0
    }

    /** A projected point (px) of the tear line at position [s] along the tear (0 = where it starts). */
    fun add(x: Float, y: Float, s: Float) {
        if (count == xs.size) return
        xs[count] = x
        ys[count] = y
        along[count] = s
        count++
    }

    fun DrawScope.drawTearLine(tearFront: Float, flyProgress: Float, gold: Color, sheen: Color) {
        if (count < 2) return
        sortByAlong()
        val dp = density
        if (tearFront < 1f) {
            drawPath(
                pathBetween(tearFront, 1f),
                color = sheen.copy(alpha = 0.75f),
                style = Stroke(width = 1.4f * dp, pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f * dp, 5f * dp)))
            )
        }
        if (tearFront <= 0.005f) return
        val fade = (1f - flyProgress * 1.6f).coerceIn(0f, 1f)
        if (fade > 0f) {
            val torn = pathBetween(0f, tearFront)
            drawPath(torn, gold.copy(alpha = 0.35f * fade), style = Stroke(6f * dp, cap = StrokeCap.Round, join = StrokeJoin.Round))
            drawPath(torn, Color(0xFFFDE68A).copy(alpha = fade), style = Stroke(2f * dp, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
        if (tearFront >= 1f) return
        val tip = pointAt(tearFront)
        val r = 12f * dp
        drawCircle(
            brush = Brush.radialGradient(
                0f to Color.White.copy(alpha = 0.95f),
                0.35f to gold.copy(alpha = 0.6f),
                1f to gold.copy(alpha = 0f),
                center = tip,
                radius = r
            ),
            radius = r,
            center = tip
        )
    }

    private fun sortByAlong() {
        for (k in 1 until count) {
            val s = along[k]
            val x = xs[k]
            val y = ys[k]
            var p = k - 1
            while (p >= 0 && along[p] > s) {
                along[p + 1] = along[p]; xs[p + 1] = xs[p]; ys[p + 1] = ys[p]
                p--
            }
            along[p + 1] = s; xs[p + 1] = x; ys[p + 1] = y
        }
    }

    private fun pointAt(s: Float): Offset {
        for (i in 1 until count) {
            if (s <= along[i]) {
                val k = (s - along[i - 1]) / (along[i] - along[i - 1]).coerceAtLeast(1e-6f)
                return Offset(xs[i - 1] + (xs[i] - xs[i - 1]) * k, ys[i - 1] + (ys[i] - ys[i - 1]) * k)
            }
        }
        return Offset(xs[count - 1], ys[count - 1])
    }

    private fun pathBetween(from: Float, to: Float): Path {
        path.reset()
        val start = pointAt(from)
        path.moveTo(start.x, start.y)
        for (i in 0 until count) if (along[i] > from && along[i] < to) path.lineTo(xs[i], ys[i])
        val end = pointAt(to)
        path.lineTo(end.x, end.y)
        return path
    }
}
