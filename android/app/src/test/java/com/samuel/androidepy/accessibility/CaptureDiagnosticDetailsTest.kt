package com.samuel.androidepy.accessibility

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CaptureDiagnosticDetailsTest {
    @Test
    fun recordsExceptionTypeAndFramesWithoutExceptionMessage() {
        val details = diagnosticExceptionDetails(IllegalStateException("private dynamic message"))

        assertTrue(details.contains("java.lang.IllegalStateException"))
        assertTrue(details.contains("recordsExceptionTypeAndFramesWithoutExceptionMessage"))
        assertFalse(details.contains("private dynamic message"))
    }
}
