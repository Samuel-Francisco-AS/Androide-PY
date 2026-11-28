package com.samuel.androidepy.accessibility

/**
 * Converts the remaining total B3 timeout into the visible session duration.
 * The outer Handler deadline remains authoritative; ceiling avoids displaying
 * zero while a positive sub-second budget remains.
 */
internal fun remainingTimeoutDurationSeconds(remainingTimeoutMs: Long): Int? {
    if (remainingTimeoutMs !in 1L..MAX_CAPTURE_TIMEOUT_MS) return null
    return ((remainingTimeoutMs + MILLIS_PER_SECOND - 1L) / MILLIS_PER_SECOND).toInt()
}

private const val MILLIS_PER_SECOND = 1_000L
private const val MAX_CAPTURE_TIMEOUT_MS = 300_000L
