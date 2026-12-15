package com.bunker.onpulse

import android.content.Context
import android.os.Build
import android.os.Process
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Bounded persistent event journal; copied by the user from the home screen. Never log raw profiles, credentials or Xray JSON. */
internal object DiagnosticsLog {
    private const val FILE_NAME = "onpulse_diagnostics.log"
    private const val MAX_FILE_BYTES = 512 * 1024L
    private const val MAX_LINES = 900
    private val lock = Any()
    private val memory = ArrayDeque<String>()
    @Volatile private var appContext: Context? = null
    private val formatter = ThreadLocal.withInitial { SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS", Locale.US) }

    fun initialize(context: Context) {
        appContext = context.applicationContext
        info("APP", "Diagnostics initialized; Android=${Build.VERSION.RELEASE} API=${Build.VERSION.SDK_INT} device=${Build.MANUFACTURER}/${Build.MODEL} pid=${Process.myPid()}")
    }

    fun info(tag: String, message: String) = record(tag, "I", message)
    fun warn(tag: String, message: String, error: Throwable? = null) = record(tag, "W", message + suffix(error))
    fun error(tag: String, message: String, error: Throwable? = null) = record(tag, "E", message + suffix(error))

    private fun suffix(error: Throwable?): String {
        if (error == null) return ""
        val cause = error.cause?.let { " | cause=${it.javaClass.simpleName}: ${it.message}" }.orEmpty()
        return " | ${error.javaClass.simpleName}: ${error.message}$cause"
    }

    private fun sanitize(value: String): String = value
        .replace(Regex("(?i)(vless|vmess|trojan|ss)://\\S+"), "<profile-redacted>")
        .replace(Regex("(?i)(https?://[^\\s?#]+)\\?[^\\s#]+")) { "${it.groupValues[1]}?<query-redacted>" }
        .replace(Regex("(?i)(authorization\\s*[:=]\\s*)(?:bearer\\s+)?[^\\s,;]+")) { "${it.groupValues[1]}<redacted>" }
        .replace(Regex("(?i)(bearer\\s+)[^\\s,;]+")) { "${it.groupValues[1]}<redacted>" }
        .replace(Regex("(?i)(password|passwd|token|secret|api[_-]?key|uuid)(\\s*[:=]\\s*|\\s+)[^\\s,;]+")) { "${it.groupValues[1]}=<redacted>" }

    private fun record(tag: String, level: String, message: String) {
        val safeTag = tag.replace(Regex("[^A-Za-z0-9_.-]"), "_").take(32)
        val safeMessage = sanitize(message).take(1400)
        val line = "${formatter.get().format(Date())} [$level] [$safeTag] $safeMessage"
        synchronized(lock) {
            memory.addLast(line)
            while (memory.size > MAX_LINES) memory.removeFirst()
            val context = appContext ?: return
            runCatching {
                val file = File(context.filesDir, FILE_NAME)
                if (file.exists() && file.length() > MAX_FILE_BYTES) {
                    file.writeText(file.readLines(Charsets.UTF_8).takeLast(450).joinToString("\n") + "\n", Charsets.UTF_8)
                }
                file.appendText(line + "\n", Charsets.UTF_8)
            }
        }
    }

    fun export(context: Context, previousCrash: String = "", filteredLogcat: String = ""): String {
        // Export only the latest useful slice; the on-device journal remains
        // bounded separately for troubleshooting without producing huge reports.
        val own = synchronized(lock) {
            runCatching { File(context.applicationContext.filesDir, FILE_NAME).readLines(Charsets.UTF_8).takeLast(220).joinToString("\n") }
                .getOrDefault(memory.takeLast(220).joinToString("\n"))
        }
        return buildString {
            append("=== ONPULSE DIAGNOSTICS ===\n")
            append("App version: ").append(runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull() ?: "unknown").append('\n')
            append("Android: ").append(Build.VERSION.RELEASE).append(" (API ").append(Build.VERSION.SDK_INT).append(")\n")
            append("Device: ").append(Build.MANUFACTURER).append(' ').append(Build.MODEL).append('\n')
            append("PID: ").append(Process.myPid()).append("\n\n")
            append("=== APP EVENT LOG ===\n").append(sanitize(own).ifBlank { "No app events recorded." }).append('\n')
            if (previousCrash.isNotBlank()) append("\n=== PREVIOUS PROCESS CRASH ===\n").append(sanitize(previousCrash).takeLast(5000)).append('\n')
            if (filteredLogcat.isNotBlank()) append("\n=== FILTERED NATIVE LOGCAT ===\n").append(sanitize(filteredLogcat).takeLast(5000)).append('\n')
        }.takeLast(28000)
    }

    fun clear(context: Context) {
        synchronized(lock) {
            memory.clear()
            runCatching { File(context.applicationContext.filesDir, FILE_NAME).delete() }
            record("APP", "I", "Diagnostic journal cleared by user")
        }
    }
}
