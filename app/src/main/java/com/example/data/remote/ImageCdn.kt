package com.example.data.remote

import java.net.URLEncoder

/**
 * Small copies of remote pictures. The original card art is a full-size illustration (120-160 KB, often
 * 2-4 s from mlbbdex.com) while a binder slot or an icon only needs a few hundred pixels. wsrv.nl resizes
 * and re-encodes it as webp (about 6x smaller) and keeps the result on its CDN, so later loads are fast.
 * The hero icons from the meta service already come through wsrv.nl, so those only get the size added.
 */
object ImageCdn {
    private const val HOST = "https://wsrv.nl/"

    fun resized(url: String, widthPx: Int, quality: Int = 80): String {
        if (!url.startsWith("http")) return url
        val params = "w=$widthPx&output=webp&q=$quality"
        return when {
            url.startsWith(HOST) && url.contains("&w=") -> url
            url.startsWith(HOST) -> "$url&$params"
            else -> "$HOST?url=${URLEncoder.encode(url, "UTF-8")}&$params"
        }
    }
}
