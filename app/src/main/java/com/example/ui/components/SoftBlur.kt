package com.example.ui.components

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import coil.size.Size
import coil.transform.Transformation
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Smooth blur without any blocky edges: a small copy of the picture goes through three box-blur passes
 * (which add up to a Gaussian-style blur), then is enlarged in several gentle steps instead of one big jump.
 */
object SoftBlur {

    /** Blurs the whole bitmap, keeping its size. [shrink] is how much it is reduced before blurring. */
    fun blurScaled(src: Bitmap, shrink: Int, radius: Int = 2): Bitmap {
        val w = src.width
        val h = src.height
        val tinyW = max(8, w / shrink.coerceAtLeast(1))
        val tinyH = max(8, h / shrink.coerceAtLeast(1))
        val tiny = Bitmap.createScaledBitmap(src, tinyW, tinyH, true)
        val blurred = blurPixels(tiny, radius)
        if (tiny !== src) tiny.recycle()
        return enlargeSmoothly(blurred, w, h)
    }

    /** A blurred, full-size backdrop built from a window of [src], used behind fitted card art. */
    fun backdrop(src: Bitmap, window: Rect, outW: Int, outH: Int): Bitmap {
        val tinyW = max(12, outW / 16)
        val tinyH = max(12, outH / 16)
        val tiny = Bitmap.createBitmap(tinyW, tinyH, Bitmap.Config.ARGB_8888)
        Canvas(tiny).drawBitmap(
            src, window, Rect(0, 0, tinyW, tinyH),
            Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG)
        )
        val blurred = blurPixels(tiny, 2)
        if (blurred !== tiny) tiny.recycle()
        return enlargeSmoothly(blurred, outW, outH)
    }

    private fun enlargeSmoothly(small: Bitmap, targetW: Int, targetH: Int): Bitmap {
        var current = small
        var guard = 0
        while ((current.width < targetW || current.height < targetH) && guard < 8) {
            guard++
            val nw = minOf(targetW, (current.width * 1.8f).roundToInt().coerceAtLeast(current.width + 1))
            val nh = minOf(targetH, (current.height * 1.8f).roundToInt().coerceAtLeast(current.height + 1))
            val next = Bitmap.createScaledBitmap(current, nw, nh, true)
            if (current !== small) current.recycle()
            current = next
        }
        if (current.width != targetW || current.height != targetH) {
            val next = Bitmap.createScaledBitmap(current, targetW, targetH, true)
            if (current !== small) current.recycle()
            current = next
        }
        if (current !== small) small.recycle()
        return current
    }

    /** Three box-blur passes over RGB (alpha is kept as is). */
    private fun blurPixels(src: Bitmap, radius: Int): Bitmap {
        val w = src.width
        val h = src.height
        val px = IntArray(w * h)
        src.getPixels(px, 0, w, 0, 0, w, h)
        val tmp = IntArray(px.size)
        repeat(3) {
            boxPass(px, tmp, w, h, radius, horizontal = true)
            boxPass(tmp, px, w, h, radius, horizontal = false)
        }
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        out.setPixels(px, 0, w, 0, 0, w, h)
        return out
    }

    private fun boxPass(input: IntArray, output: IntArray, w: Int, h: Int, r: Int, horizontal: Boolean) {
        val lines = if (horizontal) h else w
        val len = if (horizontal) w else h
        val n = 2 * r + 1
        for (line in 0 until lines) {
            fun at(i: Int): Int {
                val k = i.coerceIn(0, len - 1)
                return if (horizontal) input[line * w + k] else input[k * w + line]
            }
            var sr = 0; var sg = 0; var sb = 0
            for (i in -r..r) {
                val c = at(i)
                sr += (c shr 16) and 255; sg += (c shr 8) and 255; sb += c and 255
            }
            for (i in 0 until len) {
                val a = (at(i) ushr 24) and 255
                val v = (a shl 24) or ((sr / n) shl 16) or ((sg / n) shl 8) or (sb / n)
                if (horizontal) output[line * w + i] = v else output[i * w + line] = v
                val add = at(i + r + 1)
                val rem = at(i - r)
                sr += ((add shr 16) and 255) - ((rem shr 16) and 255)
                sg += ((add shr 8) and 255) - ((rem shr 8) and 255)
                sb += (add and 255) - (rem and 255)
            }
        }
    }
}

/** Coil transformation that turns a tiny decoded picture into a smooth, soft colour wash. */
class SmoothBlurTransformation : Transformation {
    override val cacheKey: String = "smooth_blur_v1"

    override suspend fun transform(input: Bitmap, size: Size): Bitmap {
        val src = if (input.config == Bitmap.Config.HARDWARE) {
            input.copy(Bitmap.Config.ARGB_8888, false) ?: return input
        } else input
        val blurred = SoftBlur.blurScaled(src, shrink = 1, radius = 2)
        // enlarge once more so the card scales a smooth image, not a 40-pixel one
        val bigger = Bitmap.createScaledBitmap(blurred, blurred.width * 3, blurred.height * 3, true)
        if (blurred !== bigger) blurred.recycle()
        return bigger
    }
}
