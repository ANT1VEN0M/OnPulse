package com.bunker.onpulse

import android.content.Context
import android.os.Process
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStreamWriter
import java.nio.charset.StandardCharsets

/**
 * Captures this app process' own logcat output while OnPulse is running.
 * The file is flushed line-by-line so it survives a native process abort.
 */
internal object CrashLogCollector {
    private const val FILE_NAME = "onpulse_crash_logcat.txt"
    private const val MAX_BYTES = 256 * 1024L
    private const val MAX_LINES = 700

    @Volatile private var started = false

    fun start(context: Context) {
        if (started) return
        started = true
        val file = File(context.filesDir, FILE_NAME)
        runCatching {
            file.writeText(
                "OnPulse filtered logcat capture\nPID: ${Process.myPid()}\n",
                StandardCharsets.UTF_8
            )
        }
        Thread({
            var logcatProcess: java.lang.Process? = null
            try {
                val pid = Process.myPid().toString()
                val process = ProcessBuilder(
                    "logcat", "-v", "threadtime", "--pid=$pid"
                ).redirectErrorStream(true).start().also { logcatProcess = it }
                var captureRemaining = 0
                var savedLines = 0
                OutputStreamWriter(FileOutputStream(file, true), StandardCharsets.UTF_8).buffered().use { writer ->
                    val reader = process.inputStream.bufferedReader(StandardCharsets.UTF_8)
                    try {
                        while (true) {
                            val line = reader.readLine() ?: break
                            val lower = line.lowercase()
                            val fatal = listOf(
                                "fatal error:", "panic:", "runtime:", "goroutine",
                                "sigabrt", "fatal signal", "checkptr", "tombstone"
                            ).any { lower.contains(it) }
                            val relevant = fatal || listOf(
                                "onpulse-vpn", "onpulse-xray", "libxray",
                                "go.seq", "xray", "art "
                            ).any { lower.contains(it) }

                            if (fatal) captureRemaining = 180
                            if (relevant || captureRemaining > 0) {
                                writer.append(line.take(1200))
                                writer.newLine()
                                writer.flush()
                                savedLines++
                                if (captureRemaining > 0) captureRemaining--
                                if (savedLines >= MAX_LINES || file.length() > MAX_BYTES) {
                                    writer.append("[capture limit reached]")
                                    writer.newLine()
                                    writer.flush()
                                    break
                                }
                            }
                        }
                    } finally {
                        reader.close()
                    }
                }
                if (process.isAlive) process.destroy()
                val exit = process.waitFor()
                appendStatus(file, "logcat reader exited: $exit")
            } catch (error: Throwable) {
                appendStatus(file, "LOGCAT CAPTURE ERROR: ${error.javaClass.simpleName}: ${error.message}")
            } finally {
                // If opening/writing the capture file or closing the reader fails,
                // do not leave the logcat child process running in the background.
                logcatProcess?.let { child ->
                    runCatching {
                        if (child.isAlive) child.destroyForcibly()
                        child.waitFor()
                    }
                }
                started = false
            }
        }, "OnPulse-CrashLogcat").apply { isDaemon = true }.start()
    }

    fun readPrevious(context: Context): String {
        val file = File(context.filesDir, FILE_NAME)
        if (!file.exists()) return ""
        return runCatching {
            file.readLines(StandardCharsets.UTF_8).takeLast(220).joinToString("\n").takeLast(24000)
        }.getOrDefault("")
    }

    private fun appendStatus(file: File, status: String) {
        runCatching {
            FileOutputStream(file, true).bufferedWriter(StandardCharsets.UTF_8).use {
                it.append(status).append('\n')
            }
        }
    }
}
