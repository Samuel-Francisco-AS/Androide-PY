package com.samuel.androidepy.diagnostics

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.provider.MediaStore
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.util.ArrayDeque
import java.util.concurrent.ArrayBlockingQueue
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong

/** Persistent diagnostics writer independent from the accessibility overlay. */
class MobileDiagnostics(context: Context) {
    private val app = context.applicationContext
    private val queue = ArrayBlockingQueue<String>(512)
    private val dropped = AtomicLong(0)
    private val started = AtomicBoolean(false)
    private val stallReported = AtomicBoolean(false)
    private val lastHeartbeat = AtomicLong(SystemClock.elapsedRealtime())
    private val recent = ArrayDeque<String>()
    private val recentLock = Any()
    private val writeLock = Any()
    private val mainHandler = Handler(Looper.getMainLooper())
    private val mainThread = Looper.getMainLooper().thread
    private val watchdog = Executors.newSingleThreadScheduledExecutor { r ->
        Thread(r, "AndroidePY-DiagnosticsWatchdog").apply { isDaemon = true }
    }
    private val writer = Thread({ writerLoop() }, "AndroidePY-DiagnosticsWriter").apply { isDaemon = true }

    @Volatile private var uri: Uri? = null
    @Volatile private var fileName: String? = null
    @Volatile private var storage = "initializing"
    @Volatile private var writerReady = false
    private var fileBytes = 0L

    fun start() {
        if (!started.compareAndSet(false, true)) return
        writer.start()
        installCrashHandler()
        watchdog.scheduleAtFixedRate({
            val accepted = mainHandler.post { lastHeartbeat.set(SystemClock.elapsedRealtime()) }
            val delay = (SystemClock.elapsedRealtime() - lastHeartbeat.get()).coerceAtLeast(0L)
            if (!accepted || delay > 2_500L) {
                if (stallReported.compareAndSet(false, true)) {
                    val frames = mainThread.stackTrace.take(30).joinToString(" <- ") { it.toString() }
                    record("main_looper.stalled", "delay_ms=" + delay + ";stack=" + frames)
                }
            } else stallReported.set(false)
        }, 1, 1, TimeUnit.SECONDS)
        record("app.process_started", "sdk=" + Build.VERSION.SDK_INT)
    }

    fun record(event: String, detail: String? = null) {
        if (!started.get()) return
        val line = eventJson(event, detail)
        synchronized(recentLock) {
            if (recent.size >= 500) recent.removeFirst()
            recent.addLast(line)
        }
        if (!queue.offer(line)) dropped.incrementAndGet()
    }

    fun statusJson(): String {
        val age = (SystemClock.elapsedRealtime() - lastHeartbeat.get()).coerceAtLeast(0L)
        return JSONObject().put("ok", true).put("monitoring", started.get())
            .put("main_looper_responsive", age <= 2_500L).put("main_heartbeat_age_ms", age)
            .put("writer_ready", writerReady).put("dropped_events", dropped.get())
            .put("storage", storage).put("log_file_name", fileName ?: JSONObject.NULL)
            .put("log_uri", uri?.toString() ?: JSONObject.NULL)
            .put("log_directory", if (storage == "public_documents") "Documents/AndroidePY/diagnostics" else "files/diagnostics")
            .toString()
    }

    fun recentEventsJson(limit: Int): String {
        val items = synchronized(recentLock) { recent.toList().takeLast(limit.coerceIn(1, 500)) }
        return JSONObject().put("ok", true)
            .put("events", JSONArray(items.mapNotNull { try { JSONObject(it) } catch (_: Exception) { null } }))
            .put("dropped_events", dropped.get()).toString()
    }

    private fun eventJson(event: String, detail: String?) = JSONObject()
        .put("schema_version", 1).put("timestamp_epoch_ms", System.currentTimeMillis())
        .put("elapsed_realtime_ns", SystemClock.elapsedRealtimeNanos())
        .put("thread", Thread.currentThread().name).put("event", event.take(100))
        .put("detail", detail?.take(2_000) ?: JSONObject.NULL).toString()

    private fun writerLoop() {
        try { loadReference() } catch (_: Exception) { storage = "fallback_private" }
        record("diagnostics.started", "storage=" + storage)
        while (!Thread.currentThread().isInterrupted) {
            try { writeLine(queue.take()) }
            catch (_: InterruptedException) { Thread.currentThread().interrupt() }
            catch (_: Exception) { dropped.incrementAndGet() }
        }
    }

    private fun writeLine(line: String) {
        synchronized(writeLock) {
            val bytes = (line + "\n").toByteArray(Charsets.UTF_8)
            val target = ensureUri()
            if (target != null && Build.VERSION.SDK_INT >= 29) {
                try {
                    val descriptor = app.contentResolver.openFileDescriptor(target, "wa")
                        ?: throw IllegalStateException("MediaStore document unavailable")
                    descriptor.use { pfd ->
                        FileOutputStream(pfd.fileDescriptor).use { out ->
                            out.write(bytes); out.flush(); out.fd.sync()
                        }
                    }
                    fileBytes += bytes.size
                    app.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
                        .putLong(SIZE_KEY, fileBytes).apply()
                    writerReady = true
                    return
                } catch (_: Exception) {
                storage = "fallback_private"
                uri = null
                app.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().remove(URI_KEY).apply()
            }
            }
            val file = privateFile()
            FileOutputStream(file, true).use { out ->
                out.write(bytes); out.flush(); out.fd.sync()
            }
            fileBytes = file.length()
            fileName = file.name
            storage = "private_files"
            writerReady = true
        }
    }

    private fun ensureUri(): Uri? {
        if (Build.VERSION.SDK_INT >= 29 && (storage == "fallback_private" || storage == "private_files")) return null
        uri?.let { if (fileBytes < MAX_BYTES) return it else uri = null }
        if (Build.VERSION.SDK_INT < 29) return null
        val prefs = app.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val saved = prefs.getString(URI_KEY, null)?.let { Uri.parse(it) }
        if (saved != null && fileBytes < MAX_BYTES) {
            try {
                app.contentResolver.openFileDescriptor(saved, "wa")?.use {
                    uri = saved; fileName = prefs.getString(LOG_NAME_KEY, DEFAULT_NAME); storage = "public_documents"
                    return saved
                }
            } catch (_: Exception) { }
        }
        val name = if (fileBytes >= MAX_BYTES) "androidepy-diagnostics-" + System.currentTimeMillis() + ".jsonl" else DEFAULT_NAME
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, name)
            put(MediaStore.MediaColumns.MIME_TYPE, "application/x-ndjson")
            put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOCUMENTS + "/AndroidePY/diagnostics")
            put(MediaStore.MediaColumns.IS_PENDING, 0)
        }
        val created = app.contentResolver.insert(MediaStore.Files.getContentUri("external"), values) ?: return null
        prefs.edit().putString(URI_KEY, created.toString()).putString(LOG_NAME_KEY, name).putLong(SIZE_KEY, 0L).apply()
        uri = created; fileName = name; storage = "public_documents"; fileBytes = 0L
        return created
    }

    private fun loadReference() {
        if (Build.VERSION.SDK_INT < 29) { storage = "private_files"; return }
        val prefs = app.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        uri = prefs.getString(URI_KEY, null)?.let(Uri::parse)
        fileBytes = prefs.getLong(SIZE_KEY, 0L)
        fileName = if (uri != null) prefs.getString(LOG_NAME_KEY, DEFAULT_NAME) else null
        storage = "public_documents"
    }

    private fun privateFile(): File {
        val directory = File(app.filesDir, "diagnostics").apply { mkdirs() }
        return File(directory, DEFAULT_NAME)
    }

    private fun installCrashHandler() {
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
            val stack = error.stackTrace.take(30).joinToString(" <- ") { it.toString() }
            val line = eventJson("thread.uncaught_exception", "thread=" + thread.name + ";type=" + error.javaClass.name + ";stack=" + stack)
            synchronized(recentLock) { if (recent.size >= 500) recent.removeFirst(); recent.addLast(line) }
            try { writeLine(line) } catch (_: Exception) { dropped.incrementAndGet() }
            previous?.uncaughtException(thread, error)
        }
    }

    private companion object {
        const val PREFS = "mobile_diagnostics"
        const val URI_KEY = "log_uri"
        const val SIZE_KEY = "log_size"
        const val LOG_NAME_KEY = "log_name"
        const val DEFAULT_NAME = "androidepy-diagnostics.jsonl"
        const val MAX_BYTES = 5L * 1024L * 1024L
    }
}
