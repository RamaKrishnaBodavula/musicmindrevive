package com.raincoatmouse.musicmind.core.common

import okhttp3.Interceptor
import okhttp3.Response

/**
 * Simple synchronized rate-limit interceptor to respect MusicBrainz's 1 req/sec policy.
 */
class RateLimiterInterceptor(
    private val minIntervalMs: Long = 1_100L,
    private val userAgent: String,
) : Interceptor {
    private var lastRequestTimestampMs: Long = 0L

    override fun intercept(chain: Interceptor.Chain): Response {
        synchronized(this) {
            val now = System.currentTimeMillis()
            val waitTime = (lastRequestTimestampMs + minIntervalMs) - now
            if (waitTime > 0L) {
                Thread.sleep(waitTime)
            }
            lastRequestTimestampMs = System.currentTimeMillis()
        }

        val request =
            chain.request()
                .newBuilder()
                .header("User-Agent", userAgent)
                .build()
        return chain.proceed(request)
    }
}
