package com.samuel.androidepy.accessibility

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CaptureTimeoutTest {
    @Test
    fun convertsRemainingTotalTimeoutToVisibleSecondsUsingCeiling() {
        assertEquals(1, remainingTimeoutDurationSeconds(1L))
        assertEquals(1, remainingTimeoutDurationSeconds(1_000L))
        assertEquals(2, remainingTimeoutDurationSeconds(1_001L))
        assertEquals(30, remainingTimeoutDurationSeconds(30_000L))
        assertEquals(300, remainingTimeoutDurationSeconds(300_000L))
    }

    @Test
    fun rejectsExpiredAndOutOfContractTimeoutBudgets() {
        assertNull(remainingTimeoutDurationSeconds(0L))
        assertNull(remainingTimeoutDurationSeconds(-1L))
        assertNull(remainingTimeoutDurationSeconds(300_001L))
    }
}
