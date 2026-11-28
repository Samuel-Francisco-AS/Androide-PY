package com.samuel.androidepy.accessibility

/**
 * Diagnostic-only exception context. Deliberately omits exception messages,
 * which may contain framework object descriptions or dynamic application data.
 */
internal fun diagnosticExceptionDetails(error: Exception): String {
    val frames = error.stackTrace.take(30).joinToString(" <- ") { it.toString() }
    return "type=${error.javaClass.name};stack=$frames"
}
