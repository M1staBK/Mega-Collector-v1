package com.example.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color as AColor
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RadialGradient
import android.graphics.Shader
import android.graphics.drawable.BitmapDrawable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import coil.Coil
import coil.request.CachePolicy
import coil.request.ImageRequest
import coil.request.SuccessResult
import coil.size.Size
import com.example.model.SkinCatalogItem
import java.io.File
import java.security.MessageDigest
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sqrt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * Which skins get a full-art card. At most [MAX_FULL_ARTS] in the whole catalog: the highest rarities first
 * (Legend, Collector, then Luckybox, Epic), and the same skins on every phone because ties are broken by a
 * stable hash of the names.
 */
object FullArtRoster {
    const val MAX_FULL_ARTS = 100

    /** Changes whenever the roster is rebuilt, so cards that read it redraw. */
    var version by mutableStateOf(0)
        private set

    private var keys: Set<String> = emptySet()
    private var urlByKey: Map<String, String> = emptyMap()

    private fun keyOf(hero: String, skin: String) = "$hero|$skin"

    fun contains(hero: String, skin: String): Boolean = keyOf(hero, skin) in keys

    fun imageUrls(): List<String> = urlByKey.values.toList()

    fun rebuild(catalog: List<SkinCatalogItem>) {
        val picked = catalog
            .filter { it.imageUrl.isNotBlank() && it.rarity.tierRank >= 4 }
            .sortedWith(
                compareByDescending<SkinCatalogItem> { it.rarity.tierRank }
                    .thenBy { keyOf(it.heroName, it.skinName).hashCode() }
            )
            .take(MAX_FULL_ARTS)
        keys = picked.map { keyOf(it.heroName, it.skinName) }.toSet()
        urlByKey = picked.associate { keyOf(it.heroName, it.skinName) to it.imageUrl }
        version += 1
    }
}

/**
 * Builds the filled-in full-art picture for a skin ONCE and keeps it in the app's own storage
 * (filesDir/generated_art). Nothing is sent anywhere and no outside service or key is used: the picture is
 * extended with plain image maths (mirrored continuation, soft colour field, feathered edges), so it is free,
 * works offline once the art is downloaded, and every later view just reads the saved file.
 */
object GeneratedArtCache {
    private const val OUT_W = 864
    private const val OUT_H = 1296
    private val mutex = Mutex()
    @Volatile private var oldFolderCleaned = false

    /** The first version made smaller, softer pictures; drop them once so the sharper ones replace them. */
    private fun cleanOldFolder(context: Context) {
        if (oldFolderCleaned) return
        oldFolderCleaned = true
        runCatching { File(context.filesDir, "generated_art").deleteRecursively() }
    }

    private fun fileFor(context: Context, url: String): File {
        val digest = MessageDigest.getInstance("SHA-1").digest(url.toByteArray())
        val name = digest.joinToString("") { "%02x".format(it) }
        return File(File(context.filesDir, "generated_art_v2"), "$name.jpg")
    }

    fun existing(context: Context, url: String): File? =
        fileFor(context.applicationContext, url).takeIf { it.exists() && it.length() > 0L }

    suspend fun ensure(context: Context, url: String): File? = withContext(Dispatchers.Default) {
        val app = context.applicationContext
        cleanOldFolder(app)
        val file = fileFor(app, url)
        if (file.exists() && file.length() > 0L) return@withContext file
        mutex.withLock {
            if (file.exists() && file.length() > 0L) return@withLock file
            val source = loadSource(app, url) ?: return@withLock null
            val composed = runCatching { compose(source) }.getOrNull() ?: return@withLock null
            file.parentFile?.mkdirs()
            val tmp = File(file.parentFile, file.name + ".tmp")
            val ok = runCatching {
                tmp.outputStream().use { composed.compress(Bitmap.CompressFormat.JPEG, 93, it) }
            }.getOrDefault(false)
            composed.recycle()
            if (ok && tmp.renameTo(file)) file else {
                tmp.delete()
                null
            }
        }
    }

    private suspend fun loadSource(context: Context, url: String): Bitmap? {
        val request = ImageRequest.Builder(context)
            .data(com.example.data.remote.ImageCdn.resized(url, 1800, 92))
            .addHeader("User-Agent", "Mozilla/5.0 (Linux; Android 14) MegaCollector/3.0")
            .addHeader("Accept", "image/webp,image/png,image/jpeg,*/*")
            .size(Size.ORIGINAL)
            .allowHardware(false)
            .memoryCachePolicy(CachePolicy.DISABLED)
            .build()
        val result = Coil.imageLoader(context).execute(request)
        return ((result as? SuccessResult)?.drawable as? BitmapDrawable)?.bitmap
    }

    private fun softBlur(b: Bitmap, factor: Int): Bitmap {
        val w = b.width
        val h = b.height
        val s1 = Bitmap.createScaledBitmap(b, max(1, w / factor), max(1, h / factor), true)
        val s2 = Bitmap.createScaledBitmap(s1, max(1, w / (factor * 2)), max(1, h / (factor * 2)), true)
        val up1 = Bitmap.createScaledBitmap(s2, max(1, w / factor), max(1, h / factor), true)
        return Bitmap.createScaledBitmap(up1, w, h, true)
    }


    /** Resizes in steps: upscales by at most 1.5x per step, downscales by at most 2x per step. */
    private fun scaleSmoothly(src: Bitmap, targetW: Int, targetH: Int): Bitmap {
        var current = src
        var guard = 0
        while ((current.width != targetW || current.height != targetH) && guard < 8) {
            guard++
            val fw = targetW.toFloat() / current.width
            val fh = targetH.toFloat() / current.height
            val stepW = when {
                fw > 1.5f -> (current.width * 1.5f).roundToInt()
                fw < 0.5f -> (current.width * 0.5f).roundToInt().coerceAtLeast(1)
                else -> targetW
            }
            val stepH = when {
                fh > 1.5f -> (current.height * 1.5f).roundToInt()
                fh < 0.5f -> (current.height * 0.5f).roundToInt().coerceAtLeast(1)
                else -> targetH
            }
            current = Bitmap.createScaledBitmap(current, stepW, stepH, true)
        }
        return current
    }

    /** Unsharp mask: adds back the difference between the picture and a blurred copy, which crisps up edges. */
    private fun unsharp(src: Bitmap, amount: Float): Bitmap {
        val w = src.width
        val h = src.height
        val px = IntArray(w * h)
        src.getPixels(px, 0, w, 0, 0, w, h)
        val r = 2
        val blurred = IntArray(px.size)
        val tmp = IntArray(px.size)
        // horizontal box blur
        for (y in 0 until h) {
            val row = y * w
            var sr = 0; var sg = 0; var sb = 0
            for (x in -r..r) {
                val c = px[row + x.coerceIn(0, w - 1)]
                sr += (c shr 16) and 255; sg += (c shr 8) and 255; sb += c and 255
            }
            for (x in 0 until w) {
                val n = 2 * r + 1
                tmp[row + x] = ((sr / n) shl 16) or ((sg / n) shl 8) or (sb / n)
                val add = px[row + (x + r + 1).coerceIn(0, w - 1)]
                val rem = px[row + (x - r).coerceIn(0, w - 1)]
                sr += ((add shr 16) and 255) - ((rem shr 16) and 255)
                sg += ((add shr 8) and 255) - ((rem shr 8) and 255)
                sb += (add and 255) - (rem and 255)
            }
        }
        // vertical box blur
        for (x in 0 until w) {
            var sr = 0; var sg = 0; var sb = 0
            for (y in -r..r) {
                val c = tmp[y.coerceIn(0, h - 1) * w + x]
                sr += (c shr 16) and 255; sg += (c shr 8) and 255; sb += c and 255
            }
            for (y in 0 until h) {
                val n = 2 * r + 1
                blurred[y * w + x] = ((sr / n) shl 16) or ((sg / n) shl 8) or (sb / n)
                val add = tmp[(y + r + 1).coerceIn(0, h - 1) * w + x]
                val rem = tmp[(y - r).coerceIn(0, h - 1) * w + x]
                sr += ((add shr 16) and 255) - ((rem shr 16) and 255)
                sg += ((add shr 8) and 255) - ((rem shr 8) and 255)
                sb += (add and 255) - (rem and 255)
            }
        }
        for (i in px.indices) {
            val c = px[i]
            val b = blurred[i]
            val a = (c ushr 24) and 255
            val nr = (((c shr 16) and 255) + amount * (((c shr 16) and 255) - ((b shr 16) and 255))).roundToInt().coerceIn(0, 255)
            val ng = (((c shr 8) and 255) + amount * (((c shr 8) and 255) - ((b shr 8) and 255))).roundToInt().coerceIn(0, 255)
            val nb = ((c and 255) + amount * ((c and 255) - (b and 255))).roundToInt().coerceIn(0, 255)
            px[i] = (a shl 24) or (nr shl 16) or (ng shl 8) or nb
        }
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        out.setPixels(px, 0, w, 0, 0, w, h)
        return out
    }

    private fun drawTile(canvas: Canvas, tile: Bitmap, left: Float, top: Float, flipVertically: Boolean) {
        canvas.save()
        if (flipVertically) {
            canvas.scale(1f, -1f, left + tile.width / 2f, top + tile.height / 2f)
        }
        canvas.drawBitmap(tile, left, top, null)
        canvas.restore()
    }

    private fun compose(src: Bitmap): Bitmap {
        val w = OUT_W
        val h = OUT_H
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val sw = src.width.toFloat()
        val sh = src.height.toFloat()

        // The hero is shown larger than "fit" but smaller than "cover": less zoom, less to fill in
        val contain = minOf(w / sw, h / sh)
        val cover = maxOf(w / sw, h / sh)
        val scale = sqrt(contain * cover)
        val fgW = (sw * scale).roundToInt().coerceAtLeast(1)
        val fgH = (sh * scale).roundToInt().coerceAtLeast(1)
        // Scale in steps of at most 1.5x (much cleaner than one big jump), then sharpen the hero art
        val fg = unsharp(scaleSmoothly(src, fgW, fgH), amount = 0.7f)
        val fgLeft = (w - fg.width) / 2f
        val fgTop = (h - fgH) * 0.42f

        // 1) base colour field from the whole picture, very soft and a little more saturated
        val coverW = (sw * cover).roundToInt().coerceAtLeast(1)
        val coverH = (sh * cover).roundToInt().coerceAtLeast(1)
        val coverBmp = Bitmap.createScaledBitmap(src, coverW, coverH, true)
        val base = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        Canvas(base).drawBitmap(coverBmp, (w - coverW) / 2f, (h - coverH) / 2f, null)
        val baseSoft = softBlur(base, 14)
        val saturated = Paint(Paint.FILTER_BITMAP_FLAG).apply {
            colorFilter = ColorMatrixColorFilter(ColorMatrix().apply { setSaturation(1.2f) })
        }
        canvas.drawBitmap(baseSoft, 0f, 0f, saturated)

        // 2) continuation: mirrored copies of the picture above and below, softened, so shapes and colours carry on
        if (fgH < h) {
            val ext = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            val extCanvas = Canvas(ext)
            drawTile(extCanvas, fg, fgLeft, fgTop, false)
            for (k in 1..4) {
                if (fgTop - (k - 1) * fgH > 0f) drawTile(extCanvas, fg, fgLeft, fgTop - k * fgH, k % 2 == 1)
                if (fgTop + k * fgH < h) drawTile(extCanvas, fg, fgLeft, fgTop + k * fgH, k % 2 == 1)
            }
            val extSoft = softBlur(ext, 5)
            canvas.drawBitmap(extSoft, 0f, 0f, Paint(Paint.FILTER_BITMAP_FLAG).apply { alpha = 235 })
        }

        // 3) the real art on top, feathered into the filled area at its top and bottom edges
        val layer = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val layerCanvas = Canvas(layer)
        layerCanvas.drawBitmap(fg, fgLeft, fgTop, null)
        if (fgH < h) {
            val mask = Paint().apply {
                xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_IN)
                shader = LinearGradient(
                    0f, fgTop, 0f, fgTop + fgH,
                    intArrayOf(AColor.argb(0, 255, 255, 255), AColor.WHITE, AColor.WHITE, AColor.argb(0, 255, 255, 255)),
                    floatArrayOf(0f, 0.22f, 0.78f, 1f),
                    Shader.TileMode.CLAMP
                )
            }
            layerCanvas.drawRect(0f, fgTop, w.toFloat(), fgTop + fgH, mask)
        }
        canvas.drawBitmap(layer, 0f, 0f, null)

        // 4) grade: soft vignette, and a darker foot so the quote and name stay readable
        canvas.drawRect(
            0f, 0f, w.toFloat(), h.toFloat(),
            Paint().apply {
                shader = RadialGradient(
                    w / 2f, h * 0.42f, h * 0.75f,
                    intArrayOf(AColor.TRANSPARENT, AColor.argb(110, 0, 0, 0)),
                    floatArrayOf(0.55f, 1f),
                    Shader.TileMode.CLAMP
                )
            }
        )
        canvas.drawRect(
            0f, h * 0.55f, w.toFloat(), h.toFloat(),
            Paint().apply {
                shader = LinearGradient(
                    0f, h * 0.55f, 0f, h.toFloat(),
                    AColor.TRANSPARENT, AColor.argb(179, 11, 12, 20),
                    Shader.TileMode.CLAMP
                )
            }
        )
        return out
    }
}

/** The saved filled-in picture for a skin (built in the background the first time), or null until it exists. */
@Composable
fun rememberGeneratedArt(url: String, enabled: Boolean): File? {
    val context = LocalContext.current
    val state = produceState<File?>(
        initialValue = if (enabled && url.isNotBlank()) GeneratedArtCache.existing(context, url) else null,
        key1 = url,
        key2 = enabled
    ) {
        if (enabled && url.isNotBlank() && value == null) {
            value = GeneratedArtCache.ensure(context, url)
        }
    }
    return state.value
}
