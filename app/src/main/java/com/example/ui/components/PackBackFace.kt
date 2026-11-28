package com.example.ui.components

import android.graphics.Bitmap
import android.graphics.Canvas as NativeCanvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.LinearGradient
import android.graphics.Paint as NativePaint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import com.example.model.MegaPackConfig
import com.example.model.PackSatinTheme
import kotlin.math.min

/**
 * The back face of a booster pack, made from the front art so both sides clearly belong to the same
 * pack: the front mirrored, blurred and darkened, the very same crimped seals, a quiet folded seal fin,
 * the brand crest, a pull-odds panel at its real width and a white barcode label.
 */
internal object PackBackFace {

    private val ODDS = listOf(
        "1-of-1 Misprint" to "0.005%",
        "Legend" to "0.01%",
        "Collector" to "1.0%",
        "Luckybox" to "3.0%",
        "Epic" to "8.0%",
        "Special" to "19.0%",
        "Uncommon" to "36.0%",
        "Common" to "32.99%"
    )
    private val ODDS_DOTS = listOf(
        0xFFF43F5E, 0xFFF59E0B, 0xFFFACC15, 0xFF22D3EE, 0xFFA855F7, 0xFF3B82F6, 0xFF22C55E, 0xFF94A3B8
    ).map { it.toInt() }
    private val BARS = floatArrayOf(2f, 4f, 1.5f, 3f, 2f, 5f, 1.5f, 2.5f, 4f, 1.5f, 3f, 2f, 1.5f, 4f, 2.5f, 2f, 3.5f, 1.5f)

    /**
     * [front] = the finished front texture (theme colours already applied); [centerU] = centre of the
     * pack body in it; [bodyHalfU] = half the body's width as a fraction of the texture width.
     */
    fun render(theme: PackSatinTheme, packCount: Int, front: Bitmap, centerU: Float, bodyHalfU: Float): Bitmap {
        val bmp = Bitmap.createBitmap(front.width, front.height, Bitmap.Config.ARGB_8888)
        val c = NativeCanvas(bmp)
        val w = front.width.toFloat()
        val h = front.height.toFloat()
        val top = (h * BoosterPouchPhysics.TOP_CRIMP_FRAC).toInt()
        val bottom = (h * BoosterPouchPhysics.BOTTOM_CRIMP_FRAC).toInt()

        drawBlurredArt(c, front, theme)
        drawCrimps(c, front, top, bottom)
        drawSealFin(c, theme, w, top.toFloat(), bottom.toFloat())
        drawCrest(c, front, centerU, w, h)

        val panelW = min(w * bodyHalfU * 2f * 0.84f, 250f)
        c.drawText("${MegaPackConfig.CARDS_PER_PACK} COLLECTOR CARDS", w / 2f, h * 0.265f, textPaint(theme.crestTint, 13f, bold = true))
        val panelBottom = drawOddsPanel(c, theme, w / 2f - panelW / 2f, h * 0.29f, panelW)
        val label = if (packCount > 1) "${packCount}x BUNDLE · ${theme.label.uppercase()}" else theme.label.uppercase()
        drawBarcodeLabel(c, w / 2f, panelBottom + 22f, panelW * 0.62f, label)
        return bmp
    }

    /** Front art mirrored (seen from behind), blurred by shrinking and re-enlarging, then darkened. */
    private fun drawBlurredArt(c: NativeCanvas, front: Bitmap, theme: PackSatinTheme) {
        c.drawColor(theme.baseColor.toArgb())   // opaque base: the blurred art fades out at its edges
        val small = Bitmap.createScaledBitmap(front, (front.width / 12).coerceAtLeast(1), (front.height / 12).coerceAtLeast(1), true)
        val blurred = Bitmap.createScaledBitmap(small, front.width, front.height, true)
        small.recycle()
        val darken = ColorMatrix().apply {
            setSaturation(1.15f)
            postConcat(ColorMatrix().apply { setScale(0.42f, 0.42f, 0.42f, 1f) })
        }
        val paint = NativePaint(NativePaint.FILTER_BITMAP_FLAG).apply { colorFilter = ColorMatrixColorFilter(darken) }
        c.save()
        c.scale(-1f, 1f, front.width / 2f, 0f)
        c.drawBitmap(blurred, 0f, 0f, paint)
        c.restore()
        blurred.recycle()
    }

    /** The same crimped seals as the front, copied and mirrored, so the edges match exactly. */
    private fun drawCrimps(c: NativeCanvas, front: Bitmap, top: Int, bottom: Int) {
        c.save()
        c.scale(-1f, 1f, front.width / 2f, 0f)
        c.drawBitmap(front, Rect(0, 0, front.width, top), Rect(0, 0, front.width, top), null)
        c.drawBitmap(front, Rect(0, bottom, front.width, front.height), Rect(0, bottom, front.width, front.height), null)
        c.restore()
    }

    private fun drawSealFin(c: NativeCanvas, theme: PackSatinTheme, w: Float, top: Float, bottom: Float) {
        val fin = 9f
        val paint = NativePaint(NativePaint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                w / 2f - fin, 0f, w / 2f + fin, 0f,
                intArrayOf(
                    android.graphics.Color.TRANSPARENT,
                    android.graphics.Color.argb(90, 0, 0, 0),
                    theme.sheenHighlight.copy(alpha = 0.22f).toArgb(),
                    Color.White.copy(alpha = 0.18f).toArgb(),
                    android.graphics.Color.argb(100, 0, 0, 0),
                    android.graphics.Color.TRANSPARENT
                ),
                null,
                Shader.TileMode.CLAMP
            )
        }
        c.drawRect(w / 2f - fin, top, w / 2f + fin, bottom, paint)
    }

    /** The brand crest, cut from the front art (not mirrored, so it reads the right way round). */
    private fun drawCrest(c: NativeCanvas, front: Bitmap, centerU: Float, w: Float, h: Float) {
        val srcW = w * 0.34f
        val srcH = h * 0.2f
        val srcLeft = centerU * w - srcW / 2f
        val src = Rect(srcLeft.toInt(), (h * 0.29f).toInt(), (srcLeft + srcW).toInt(), (h * 0.49f).toInt())
        val dstW = srcW * 0.64f
        val dst = RectF(w / 2f - dstW / 2f, h * 0.115f, w / 2f + dstW / 2f, h * 0.115f + srcH * 0.64f)
        c.drawBitmap(front, src, dst, NativePaint(NativePaint.FILTER_BITMAP_FLAG))
    }

    /** Draws the odds table; returns its bottom edge. */
    private fun drawOddsPanel(c: NativeCanvas, theme: PackSatinTheme, left: Float, top: Float, width: Float): Float {
        val rowH = 25f
        val rect = RectF(left, top, left + width, top + 50f + ODDS.size * rowH)
        c.drawRoundRect(rect, 14f, 14f, NativePaint(NativePaint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.argb(199, 8, 6, 18) })
        c.drawRoundRect(rect, 14f, 14f, NativePaint(NativePaint.ANTI_ALIAS_FLAG).apply {
            style = NativePaint.Style.STROKE
            strokeWidth = 1.5f
            color = theme.crestTint.copy(alpha = 0.7f).toArgb()
        })
        c.drawText("PULL ODDS", rect.centerX(), top + 27f, textPaint(theme.crestTint, 14f, bold = true))
        val label = textPaint(Color(0xFFE2E8F0), 14f, bold = false, align = NativePaint.Align.LEFT)
        val pct = textPaint(theme.crestTint, 14f, bold = true, align = NativePaint.Align.RIGHT)
        val dot = NativePaint(NativePaint.ANTI_ALIAS_FLAG)
        ODDS.forEachIndexed { i, (name, odds) ->
            val y = top + 54f + i * rowH
            dot.color = ODDS_DOTS[i]
            c.drawCircle(left + 18f, y - 5f, 4.5f, dot)
            c.drawText(name, left + 30f, y, label)
            c.drawText(odds, rect.right - 16f, y, pct)
        }
        return rect.bottom
    }

    private fun drawBarcodeLabel(c: NativeCanvas, centerX: Float, top: Float, width: Float, text: String) {
        val rect = RectF(centerX - width / 2f, top, centerX + width / 2f, top + 58f)
        c.drawRoundRect(rect, 6f, 6f, NativePaint(NativePaint.ANTI_ALIAS_FLAG).apply { color = 0xFFF1F5F9.toInt() })
        val ink = NativePaint().apply { color = 0xFF0F172A.toInt() }
        val gap = 2.6f
        var x = centerX - (BARS.sum() + gap * (BARS.size - 1)) / 2f
        BARS.forEach { bar ->
            c.drawRect(x, top + 9f, x + bar, top + 37f, ink)
            x += bar + gap
        }
        c.drawText(text, centerX, top + 50f, NativePaint(NativePaint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF0F172A.toInt()
            textSize = 9f
            typeface = Typeface.MONOSPACE
            textAlign = NativePaint.Align.CENTER
        })
    }

    private fun textPaint(color: Color, size: Float, bold: Boolean, align: NativePaint.Align = NativePaint.Align.CENTER) =
        NativePaint(NativePaint.ANTI_ALIAS_FLAG).apply {
            this.color = color.toArgb()
            textSize = size
            typeface = Typeface.create(Typeface.DEFAULT, if (bold) Typeface.BOLD else Typeface.NORMAL)
            textAlign = align
        }
}
