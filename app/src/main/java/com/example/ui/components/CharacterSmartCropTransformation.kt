package com.example.ui.components

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.Rect
import android.graphics.Shader
import coil.size.Size
import coil.transform.Transformation
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sqrt

internal data class SubjectBox(
    val cx: Float,
    val cy: Float,
    val x0: Float,
    val y0: Float,
    val x1: Float,
    val y1: Float
)

internal data class SmartCropPlan(
    val winL: Int,
    val winT: Int,
    val winW: Int,
    val winH: Int,
    val fit: Boolean,
    val fitL: Int = 0,
    val fitT: Int = 0,
    val fitW: Int = 0,
    val fitH: Int = 0
)

/**
 * Finds the hero in the artwork and frames them for a card of the given aspect (width / height).
 * If the hero fits, it crops around them with headroom. If the hero is too big for the frame,
 * the whole hero is shown over a soft blurred backdrop instead of being chopped.
 */
class CharacterSmartCropTransformation(
    imageKey: String,
    private val aspect: Float = CARD_ASPECT,
    private val outWidthPx: Int = 420,
    private val allowBlurFit: Boolean = true,
    private val preferWhole: Boolean = true
) : Transformation {

    override val cacheKey: String = "char_smart_crop_v2_${aspect}_${outWidthPx}_${allowBlurFit}_${preferWhole}_$imageKey"

    override suspend fun transform(input: Bitmap, size: Size): Bitmap {
        if (input.width <= 8 || input.height <= 8) return input
        val src: Bitmap = if (input.config == Bitmap.Config.HARDWARE) {
            input.copy(Bitmap.Config.ARGB_8888, false) ?: return input
        } else {
            input
        }
        val small = Bitmap.createScaledBitmap(src, GRID, GRID, true)
        val px = IntArray(GRID * GRID)
        small.getPixels(px, 0, GRID, 0, 0, GRID, GRID)
        if (small !== src) small.recycle()

        val plan = planCrop(src.width, src.height, aspect, detectSubject(px), allowBlurFit, preferWhole)
        val fullImage = !plan.fit && plan.winW >= src.width - 1 && plan.winH >= src.height - 1
        if (fullImage) {
            if (src !== input && !src.isRecycled) src.recycle()
            return input
        }
        val outW = outWidthPx.coerceAtLeast(64)
        val outH = (outW / aspect).roundToInt().coerceAtLeast(64)
        val out = render(src, plan, outW, outH)
        if (src !== input && !src.isRecycled) src.recycle()
        return out
    }

    private fun render(src: Bitmap, plan: SmartCropPlan, outW: Int, outH: Int): Bitmap {
        val out = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val paint = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG)
        val outRect = Rect(0, 0, outW, outH)
        val winRect = Rect(plan.winL, plan.winT, plan.winL + plan.winW, plan.winT + plan.winH)

        if (!plan.fit) {
            canvas.drawBitmap(src, winRect, outRect, paint)
            return out
        }

        // Soft blurred backdrop made from the plain crop window.
        val tiny = Bitmap.createBitmap(max(outW / 14, 2), max(outH / 14, 2), Bitmap.Config.ARGB_8888)
        Canvas(tiny).drawBitmap(src, winRect, Rect(0, 0, tiny.width, tiny.height), paint)
        val mid = Bitmap.createScaledBitmap(tiny, tiny.width * 4, tiny.height * 4, true)
        canvas.drawBitmap(mid, null, outRect, paint)
        canvas.drawColor(0x59000000)
        if (mid !== tiny) mid.recycle()
        tiny.recycle()

        // Whole hero, scaled to fit the frame, with feathered edges where it meets the backdrop.
        val fitRect = Rect(plan.fitL, plan.fitT, plan.fitL + plan.fitW, plan.fitT + plan.fitH)
        val scale = min(outW.toFloat() / plan.fitW, outH.toFloat() / plan.fitH)
        val fw = (plan.fitW * scale).roundToInt().coerceIn(1, outW)
        val fh = (plan.fitH * scale).roundToInt().coerceIn(1, outH)
        val fg = Bitmap.createBitmap(fw, fh, Bitmap.Config.ARGB_8888)
        val fgCanvas = Canvas(fg)
        fgCanvas.drawBitmap(src, fitRect, Rect(0, 0, fw, fh), paint)

        val vertical = fh < outH
        val feather = 0.10f
        val colors = intArrayOf(0x00000000, OPAQUE, OPAQUE, 0x00000000)
        val stops = floatArrayOf(0f, feather, 1f - feather, 1f)
        val mask = Paint()
        mask.xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_IN)
        mask.shader = if (vertical) {
            LinearGradient(0f, 0f, 0f, fh.toFloat(), colors, stops, Shader.TileMode.CLAMP)
        } else {
            LinearGradient(0f, 0f, fw.toFloat(), 0f, colors, stops, Shader.TileMode.CLAMP)
        }
        fgCanvas.drawRect(0f, 0f, fw.toFloat(), fh.toFloat(), mask)

        val fx = ((outW - fw) / 2f).roundToInt()
        val fy = if (vertical) ((outH - fh) * 0.35f).roundToInt() else 0
        canvas.drawBitmap(fg, fx.toFloat(), fy.toFloat(), paint)
        fg.recycle()
        return out
    }

    companion object {
        const val CARD_ASPECT = 0.665f
        private const val GRID = 64
        private const val MARGIN = 1.07f
        private const val MIN_ZOOM = 0.72f
        private const val OPAQUE = -0x1000000
        private val DEFAULT_BOX = SubjectBox(0.5f, 0.45f, 0.25f, 0.15f, 0.75f, 0.85f)

        internal fun detectSubject(px: IntArray): SubjectBox {
            val n = GRID * GRID
            if (px.size < n) return DEFAULT_BOX
            val r = FloatArray(n)
            val g = FloatArray(n)
            val b = FloatArray(n)
            for (i in 0 until n) {
                val c = px[i]
                r[i] = ((c shr 16) and 0xFF).toFloat()
                g[i] = ((c shr 8) and 0xFF).toFloat()
                b[i] = (c and 0xFF).toFloat()
            }
            val ring = GRID * GRID - (GRID - 6) * (GRID - 6)
            val ringR = FloatArray(ring)
            val ringG = FloatArray(ring)
            val ringB = FloatArray(ring)
            var k = 0
            for (y in 0 until GRID) {
                for (x in 0 until GRID) {
                    if (x < 3 || x >= GRID - 3 || y < 3 || y >= GRID - 3) {
                        val i = y * GRID + x
                        ringR[k] = r[i]
                        ringG[k] = g[i]
                        ringB[k] = b[i]
                        k++
                    }
                }
            }
            ringR.sort()
            ringG.sort()
            ringB.sort()
            val bgR = ringR[ring / 2]
            val bgG = ringG[ring / 2]
            val bgB = ringB[ring / 2]

            val dist = FloatArray(n)
            val luma = FloatArray(n)
            val sat = FloatArray(n)
            for (i in 0 until n) {
                val dr = r[i] - bgR
                val dg = g[i] - bgG
                val db = b[i] - bgB
                dist[i] = sqrt(dr * dr + dg * dg + db * db)
                luma[i] = 0.299f * r[i] + 0.587f * g[i] + 0.114f * b[i]
                val mx = max(r[i], max(g[i], b[i]))
                val mn = min(r[i], min(g[i], b[i]))
                sat[i] = if (mx > 0f) (mx - mn) / mx else 0f
            }
            val grad = FloatArray(n)
            for (y in 1 until GRID - 1) {
                for (x in 1 until GRID - 1) {
                    val i = y * GRID + x
                    grad[i] = abs(luma[i + 1] - luma[i - 1]) + abs(luma[i + GRID] - luma[i - GRID])
                }
            }
            val dN = normalize95(dist)
            val gN = normalize95(grad)
            val sN = normalize95(sat)

            val score = FloatArray(n)
            for (y in 0 until GRID) {
                val ny = (y + 0.5f) / GRID
                val priorY = exp(-((ny - 0.45f) * (ny - 0.45f)) / (2f * 0.40f * 0.40f))
                for (x in 0 until GRID) {
                    val nx = (x + 0.5f) / GRID
                    val priorX = exp(-((nx - 0.5f) * (nx - 0.5f)) / (2f * 0.34f * 0.34f))
                    val i = y * GRID + x
                    val base = 0.45f * dN[i] + 0.40f * gN[i] + 0.15f * sN[i]
                    score[i] = base * (0.5f + 0.5f * priorY * priorX)
                }
            }

            val sorted = score.copyOf()
            sorted.sort()
            val t = sorted[(n * 0.60f).toInt().coerceIn(0, n - 1)]
            val colW = FloatArray(GRID)
            val rowW = FloatArray(GRID)
            var total = 0f
            for (y in 0 until GRID) {
                for (x in 0 until GRID) {
                    val w = score[y * GRID + x] - t
                    if (w > 0f) {
                        colW[x] += w
                        rowW[y] += w
                        total += w
                    }
                }
            }
            if (total <= 1e-4f) return DEFAULT_BOX
            var cx = 0f
            var cy = 0f
            for (i in 0 until GRID) {
                cx += colW[i] * (i + 0.5f) / GRID
                cy += rowW[i] * (i + 0.5f) / GRID
            }
            cx /= total
            cy /= total
            return SubjectBox(
                cx,
                cy,
                massPercentile(colW, 0.06f),
                massPercentile(rowW, 0.06f),
                massPercentile(colW, 0.94f),
                massPercentile(rowW, 0.94f)
            )
        }

        internal fun planCrop(
            width: Int,
            height: Int,
            aspect: Float,
            s: SubjectBox,
            allowFit: Boolean,
            preferWhole: Boolean = false
        ): SmartCropPlan {
            val full = SmartCropPlan(0, 0, width, height, false)
            if (width <= 0 || height <= 0) return full
            val srcAspect = width.toFloat() / height.toFloat()
            if (abs(srcAspect - aspect) < 0.015f) return full

            // Never zoom into the art: when the picture is clearly a different shape than the frame,
            // show the WHOLE picture over a soft blurred backdrop instead of cropping to the face.
            if (preferWhole && allowFit && max(srcAspect / aspect, aspect / srcAspect) > 1.18f) {
                return SmartCropPlan(0, 0, width, height, true, 0, 0, width, height)
            }

            val bw = max(s.x1 - s.x0, 0.02f)
            val bh = max(s.y1 - s.y0, 0.02f)
            val bcx = (s.x0 + s.x1) / 2f

            if (srcAspect > aspect) {
                // Art is wider than the frame: slide a tall window sideways.
                val ww = height * aspect / width
                val needW = bw * MARGIN
                val fitNeeded = allowFit && needW > ww * 1.04f
                val zoom = if (fitNeeded) 1f else max(needW / ww, bh * MARGIN).coerceIn(MIN_ZOOM, 1f)
                val wwz = ww * zoom
                val center = if (bw >= wwz) bcx else 0.5f * s.cx + 0.5f * bcx
                val left = (center - wwz / 2f).coerceIn(0f, 1f - wwz)
                val slack = zoom - bh
                val top = (if (slack >= 0f) s.y0 - slack * 0.30f else s.y0 - 0.02f).coerceIn(0f, 1f - zoom)
                val win = SmartCropPlan(
                    (left * width).roundToInt(),
                    (top * height).roundToInt(),
                    (wwz * width).roundToInt().coerceAtLeast(1),
                    (zoom * height).roundToInt().coerceAtLeast(1),
                    false
                )
                if (!fitNeeded) return clampPlan(win, width, height)
                val need = min(needW, 1f)
                val fl = (bcx - need / 2f).coerceIn(0f, 1f - need)
                val fitL = (fl * width).roundToInt()
                val fitW = min((need * width).roundToInt().coerceAtLeast(1), width - fitL)
                return clampPlan(win.copy(fit = true, fitL = fitL, fitT = 0, fitW = fitW, fitH = height), width, height)
            }

            // Art is taller than the frame: slide a wide window up/down, keeping the head in.
            val wh = width / aspect / height
            val needH = bh * MARGIN
            val fitNeeded = allowFit && needH > wh * 1.04f
            val zoom = if (fitNeeded) 1f else max(bw * MARGIN, needH / wh).coerceIn(MIN_ZOOM, 1f)
            val whz = wh * zoom
            val center = 0.5f * s.cx + 0.5f * bcx
            val left = (center - zoom / 2f).coerceIn(0f, 1f - zoom)
            val slack = whz - bh
            val top = (if (slack >= 0f) s.y0 - slack * 0.30f else s.y0 - 0.03f * whz).coerceIn(0f, 1f - whz)
            val win = SmartCropPlan(
                (left * width).roundToInt(),
                (top * height).roundToInt(),
                (zoom * width).roundToInt().coerceAtLeast(1),
                (whz * height).roundToInt().coerceAtLeast(1),
                false
            )
            if (!fitNeeded) return clampPlan(win, width, height)
            val need = min(needH, 1f)
            val ft = (s.y0 - (need - bh) * 0.30f).coerceIn(0f, 1f - need)
            val fitT = (ft * height).roundToInt()
            val fitH = min((need * height).roundToInt().coerceAtLeast(1), height - fitT)
            return clampPlan(win.copy(fit = true, fitL = 0, fitT = fitT, fitW = width, fitH = fitH), width, height)
        }

        private fun clampPlan(p: SmartCropPlan, width: Int, height: Int): SmartCropPlan {
            val wl = p.winL.coerceIn(0, width - 1)
            val wt = p.winT.coerceIn(0, height - 1)
            val ww = min(p.winW, width - wl).coerceAtLeast(1)
            val wh = min(p.winH, height - wt).coerceAtLeast(1)
            if (!p.fit) return SmartCropPlan(wl, wt, ww, wh, false)
            val fl = p.fitL.coerceIn(0, width - 1)
            val ft = p.fitT.coerceIn(0, height - 1)
            val fw = min(p.fitW, width - fl).coerceAtLeast(1)
            val fh = min(p.fitH, height - ft).coerceAtLeast(1)
            return SmartCropPlan(wl, wt, ww, wh, true, fl, ft, fw, fh)
        }

        private fun normalize95(a: FloatArray): FloatArray {
            val s = a.copyOf()
            s.sort()
            val hi = max(s[(s.size * 0.95f).toInt().coerceIn(0, s.size - 1)], 1e-3f)
            return FloatArray(a.size) { (a[it] / hi).coerceIn(0f, 1f) }
        }

        private fun massPercentile(w: FloatArray, p: Float): Float {
            var total = 0f
            for (v in w) total += v
            if (total <= 0f) return 0.5f
            var acc = 0f
            for (i in w.indices) {
                acc += w[i]
                if (acc >= p * total) return (i + 0.5f) / w.size
            }
            return 0.5f
        }
    }
}
