package com.samuel.androidepy.accessibility

/**
 * Tracks ownership of a WindowManager view independently from its transient
 * View.isAttachedToWindow value. The host supplies Android-specific operations,
 * allowing lifecycle decisions to be verified on the local JVM.
 */
internal class OverlayWindowLifecycle<T : Any>(
    private val isAttached: (T) -> Boolean,
    private val removeImmediately: (T) -> Unit
) {
    private var ownedView: T? = null
    private var addAccepted = false

    fun onAddSucceeded(view: T) {
        check(ownedView == null) { "A window is already owned by this lifecycle." }
        ownedView = view
        addAccepted = true
    }

    /** Retain a partially-added view only when Android confirms it is attached. */
    fun retainIfAttached(view: T) {
        if (isAttached(view)) {
            ownedView = view
            addAccepted = true
        }
    }

    fun owns(view: T): Boolean = ownedView === view && addAccepted

    /**
     * Returns true when removal was requested/confirmed, false when the view
     * was already detached before this lifecycle acquired WindowManager ownership.
     */
    fun remove(view: T): Boolean {
        val current = ownedView
        if (current == null) {
            if (!isAttached(view)) return false
            ownedView = view
            addAccepted = true
        } else if (current !== view) {
            throw IllegalStateException("The supplied view is not the owned window.")
        }

        if (!addAccepted) {
            if (!isAttached(view)) {
                clear()
                return false
            }
            addAccepted = true
        }

        try {
            removeImmediately(view)
        } catch (error: Exception) {
            // A concurrent teardown may already have detached the same window.
            if (!isAttached(view)) {
                clear()
                return true
            }
            throw error
        }

        if (isAttached(view)) {
            throw IllegalStateException("WindowManager kept the view attached after immediate removal.")
        }

        clear()
        return true
    }

    private fun clear() {
        ownedView = null
        addAccepted = false
    }
}
