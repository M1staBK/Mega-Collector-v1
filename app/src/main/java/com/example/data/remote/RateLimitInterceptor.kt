package com.example.data.remote

import okhttp3.Interceptor
import okhttp3.Response
import java.io.IOException

/**
 * Waits and tries again when a server says "too many requests" (HTTP 429) instead of failing straight
 * away. mlbbdex.com answers 429 to bursts of requests and lets them through again a few seconds later,
 * so a short back-off turns a dropped hero, card or picture into a slightly slower one.
 * Uses the server's Retry-After when it sends one, otherwise waits 3 s, 6 s, 12 s.
 */
class RateLimitInterceptor(
    private val maxRetries: Int = 3,
    private val firstWaitMs: Long = 3_000L,
    private val maxWaitMs: Long = 20_000L
) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        var response = chain.proceed(chain.request())
        var attempt = 0
        while (response.code == TOO_MANY_REQUESTS && attempt < maxRetries) {
            val waitMs = retryAfterMs(response) ?: (firstWaitMs shl attempt)
            response.close()
            sleep(chain, waitMs.coerceAtMost(maxWaitMs))
            attempt++
            response = chain.proceed(chain.request())
        }
        return response
    }

    private fun retryAfterMs(response: Response): Long? =
        response.header("Retry-After")?.trim()?.toLongOrNull()?.times(1_000L)

    /** Sleeps in small steps so a cancelled request (screen closed) stops waiting. */
    private fun sleep(chain: Interceptor.Chain, ms: Long) {
        var left = ms
        while (left > 0) {
            if (chain.call().isCanceled()) throw IOException("Canceled")
            val step = minOf(left, 250L)
            try {
                Thread.sleep(step)
            } catch (e: InterruptedException) {
                Thread.currentThread().interrupt()
                throw IOException("Interrupted", e)
            }
            left -= step
        }
    }

    private companion object {
        const val TOO_MANY_REQUESTS = 429
    }
}
