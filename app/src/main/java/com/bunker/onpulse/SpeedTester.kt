package com.bunker.onpulse

import java.net.HttpURLConnection
import java.net.URL

data class SpeedTestResult(
    val latencyMs: Long,
    val downloadMbps: Double,
    val uploadMbps: Double
)

object SpeedTester {
    private const val DOWNLOAD_BYTES = 8 * 1024 * 1024
    private const val UPLOAD_BYTES = 2 * 1024 * 1024
    private const val MAX_RESPONSE_BYTES = 1024 * 1024
    private const val USER_AGENT = "OnPulse-Android/1.0"

    private fun HttpURLConnection.applyCommonHeaders() {
        setRequestProperty("User-Agent", USER_AGENT)
        setRequestProperty("Cache-Control", "no-cache")
    }

    private fun readLimited(input: java.io.InputStream, maxBytes: Int): Long {
        val buffer = ByteArray(64 * 1024)
        var total = 0L
        while (true) {
            val count = input.read(buffer)
            if (count < 0) break
            total += count
            check(total <= maxBytes) { "Ответ сервера превышает лимит" }
        }
        return total
    }

    fun run(onProgress: (String) -> Unit): SpeedTestResult {
        onProgress("Проверяю задержку…")
        val latency = measureLatency()

        onProgress("Измеряю загрузку…")
        val download = measureDownload()

        onProgress("Измеряю отдачу…")
        val upload = measureUpload()

        return SpeedTestResult(latency, download, upload)
    }

    private fun measureLatency(): Long {
        val connection = (URL("https://speed.cloudflare.com/__down?bytes=1000").openConnection() as HttpURLConnection)
        return try {
            connection.connectTimeout = 10000
            connection.readTimeout = 10000
            connection.applyCommonHeaders()
            val started = System.nanoTime()
            check(connection.responseCode in 200..299) { "Сервер теста не ответил" }
            connection.inputStream.use { readLimited(it, MAX_RESPONSE_BYTES) }
            ((System.nanoTime() - started) / 1_000_000).coerceAtLeast(1)
        } finally {
            connection.disconnect()
        }
    }

    private fun measureDownload(): Double {
        val connection = (URL("https://speed.cloudflare.com/__down?bytes=$DOWNLOAD_BYTES").openConnection() as HttpURLConnection)
        return try {
            connection.connectTimeout = 10000
            connection.readTimeout = 20000
            connection.applyCommonHeaders()
            check(connection.responseCode in 200..299) { "Не удалось загрузить тестовый файл" }
            val started = System.nanoTime()
            var total = 0L
            connection.inputStream.use { input ->
                val buffer = ByteArray(64 * 1024)
                while (true) {
                    val count = input.read(buffer)
                    if (count < 0) break
                    total += count
                }
            }
            throughputMbps(total, System.nanoTime() - started)
        } finally {
            connection.disconnect()
        }
    }

    private fun measureUpload(): Double {
        val payload = ByteArray(UPLOAD_BYTES) { index -> (index * 31).toByte() }
        val connection = (URL("https://speed.cloudflare.com/__up").openConnection() as HttpURLConnection)
        return try {
            connection.requestMethod = "POST"
            connection.doOutput = true
            connection.connectTimeout = 10000
            connection.readTimeout = 20000
            connection.setRequestProperty("User-Agent", USER_AGENT)
            connection.setRequestProperty("Content-Type", "application/octet-stream")
            connection.setFixedLengthStreamingMode(payload.size)
            val started = System.nanoTime()
            connection.outputStream.use { it.write(payload); it.flush() }
            check(connection.responseCode in 200..299) { "Сервер не принял тест загрузки" }
            connection.inputStream.use { readLimited(it, MAX_RESPONSE_BYTES) }
            throughputMbps(payload.size.toLong(), System.nanoTime() - started)
        } finally {
            connection.disconnect()
        }
    }

    private fun throughputMbps(bytes: Long, elapsedNanos: Long): Double {
        require(bytes > 0 && elapsedNanos > 0) { "Недостаточно данных для измерения скорости" }
        return bytes * 8.0 / (elapsedNanos / 1_000_000_000.0) / 1_000_000.0
    }
}
