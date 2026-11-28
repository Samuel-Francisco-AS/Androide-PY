package com.samuel.androidepy.accessibility

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OverlayWindowLifecycleTest {

    @Test
    fun acceptedWindowIsRemovedEvenWhenViewAttachmentFlagIsInitiallyFalse() {
        var attached = false
        var removeCalls = 0
        val lifecycle = OverlayWindowLifecycle<String>(
            isAttached = { attached },
            removeImmediately = {
                removeCalls += 1
                attached = false
            }
        )
        lifecycle.onAddSucceeded("overlay")

        assertTrue(lifecycle.owns("overlay"))
        assertTrue(lifecycle.remove("overlay"))
        assertEquals(1, removeCalls)
        assertFalse(lifecycle.owns("overlay"))
    }

    @Test
    fun failedRemovalRetainsOwnershipForRetry() {
        var attached = true
        var removeCalls = 0
        var failOnce = true
        val lifecycle = OverlayWindowLifecycle<String>(
            isAttached = { attached },
            removeImmediately = {
                removeCalls += 1
                if (failOnce) {
                    failOnce = false
                    throw IllegalStateException("transient WindowManager failure")
                }
                attached = false
            }
        )
        lifecycle.onAddSucceeded("overlay")

        try {
            lifecycle.remove("overlay")
            throw AssertionError("Expected removal failure.")
        } catch (_: IllegalStateException) {
            // Expected: attached window remains owned.
        }
        assertTrue(lifecycle.owns("overlay"))

        assertTrue(lifecycle.remove("overlay"))
        assertEquals(2, removeCalls)
        assertFalse(lifecycle.owns("overlay"))
    }

    @Test
    fun removalThatReturnsButLeavesViewAttachedIsRejected() {
        var attached = true
        val lifecycle = OverlayWindowLifecycle<String>(
            isAttached = { attached },
            removeImmediately = { /* Simulate a broken host postcondition. */ }
        )
        lifecycle.onAddSucceeded("overlay")

        try {
            lifecycle.remove("overlay")
            throw AssertionError("Expected attached-window postcondition failure.")
        } catch (_: IllegalStateException) {
            // Expected.
        }
        assertTrue(lifecycle.owns("overlay"))
    }

    @Test
    fun failedAddWithoutAttachedWindowDoesNotInventOwnership() {
        var attached = false
        var removeCalls = 0
        val lifecycle = OverlayWindowLifecycle<String>(
            isAttached = { attached },
            removeImmediately = { removeCalls += 1 }
        )
        lifecycle.retainIfAttached("overlay")

        assertFalse(lifecycle.owns("overlay"))
        assertFalse(lifecycle.remove("overlay"))
        assertEquals(0, removeCalls)
    }

    @Test
    fun exceptionAfterWindowWasDetachedIsTreatedAsConfirmedRemoval() {
        var attached = true
        val lifecycle = OverlayWindowLifecycle<String>(
            isAttached = { attached },
            removeImmediately = {
                attached = false
                throw IllegalArgumentException("already removed")
            }
        )
        lifecycle.onAddSucceeded("overlay")

        assertTrue(lifecycle.remove("overlay"))
        assertFalse(lifecycle.owns("overlay"))
    }
}
