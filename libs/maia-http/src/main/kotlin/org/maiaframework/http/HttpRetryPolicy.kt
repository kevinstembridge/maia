package org.maiaframework.http

import java.time.Duration
import kotlin.random.Random

/**
 * Retries throttled calls. A retry waits for the exponential backoff (`baseDelay * 2^attempt`) multiplied by a random
 * jitter between [jitterMin] and [jitterMax], and never less than the response's `Retry-After`, which is a minimum.
 * If the wait would exceed [maxDelay] the call is not retried, so a huge `Retry-After` fails fast.
 *
 * Only retry idempotent requests with this.
 */
class HttpRetryPolicy(
    val maxRetries: Int = 4,
    val baseDelay: Duration = Duration.ofSeconds(2),
    val maxDelay: Duration = Duration.ofSeconds(60),
    val retryOnStatuses: Set<Int> = setOf(429),
    val jitterMin: Double = 0.7,
    val jitterMax: Double = 1.3,
    private val random: Random = Random.Default,
    val sleeper: (Duration) -> Unit = { Thread.sleep(it.toMillis()) }
) {


    init {
        require(maxRetries >= 0) { "maxRetries must not be negative" }
        require(jitterMin <= jitterMax) { "jitterMin must not exceed jitterMax" }
    }


    /** The time to wait before retry number [attempt] (0 for the first retry), or null if the call should not be retried. */
    fun delayBeforeRetry(attempt: Int, retryAfterHeader: String?): Duration? {

        val jitter = if (this.jitterMin == this.jitterMax) this.jitterMin else this.random.nextDouble(this.jitterMin, this.jitterMax)
        val backoffMillis = (this.baseDelay.toMillis() * Math.pow(2.0, attempt.toDouble()) * jitter).toLong()
        val retryAfterMillis = (retryAfterHeader?.trim()?.toLongOrNull() ?: 0L) * 1000L
        val waitMillis = maxOf(backoffMillis, retryAfterMillis)

        return if (waitMillis > this.maxDelay.toMillis()) null else Duration.ofMillis(waitMillis)

    }


}
