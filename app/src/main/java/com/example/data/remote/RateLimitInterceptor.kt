package com.example.data.remote

import okhttp3.Interceptor
import okhttp3.Response

/**
 * Sends every request through its server's [RequestGate] queue, so requests to one server are paced
 * (minimum gap, limited number at once) to stay under its rate limit. Each server has its own queue:
 * waiting for one server never holds up another.
 *
 * If a server still answers "too many requests" (HTTP 429), that server's whole queue pauses (the
 * server's Retry-After, otherwise 3 s, 6 s, 12 s) and the request goes back into the queue to try again.
 */
class RateLimitInterceptor(
    private val maxRetries: Int = 3,
    private val firstWaitMs: Long = 3_000L,
    private val maxWaitMs: Long = 20_000L
) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val gate = RequestGates.forHost(chain.request().url.host)
        var attempt = 0
        while (true) {
            gate.enter { chain.call().isCanceled() }
            val response = try {
                chain.proceed(chain.request())
            } finally {
                gate.leave()
            }
            if (response.code != TOO_MANY_REQUESTS) {
                gate.accepted()
                return response
            }
            if (attempt >= maxRetries) return response
            val waitMs = retryAfterMs(response) ?: (firstWaitMs shl attempt)
            response.close()
            gate.coolDown(waitMs.coerceAtMost(maxWaitMs))
            attempt++
        }
    }

    private fun retryAfterMs(response: Response): Long? =
        response.header("Retry-After")?.trim()?.toLongOrNull()?.times(1_000L)

    private companion object {
        const val TOO_MANY_REQUESTS = 429
    }
}
