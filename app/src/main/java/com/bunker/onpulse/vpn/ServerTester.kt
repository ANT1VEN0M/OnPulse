package com.bunker.onpulse.vpn

import com.bunker.onpulse.ServerConfig
import java.net.HttpURLConnection
import java.net.InetSocketAddress
import java.net.Proxy
import java.net.URL

data class ServerTestResult(
    val server: ServerConfig,
    val passed: Boolean,
    val averageMs: Long,
    val detail: String
)

object ServerTester {
    private val targets = listOf(
        "Telegram" to "https://web.telegram.org/",
        "YouTube" to "https://www.youtube.com/generate_204",
        "ChatGPT" to "https://chatgpt.com/",
        "Gemini" to "https://gemini.google.com/"
    )

    fun testAll(
        servers: List<ServerConfig>,
        onProgress: (String) -> Unit
    ): List<ServerTestResult> {
        if (servers.isEmpty()) return emptyList()

        val results = mutableListOf<ServerTestResult>()
        var engineRunning = false
        try {
            onProgress("Подготовка проверки: ${servers.size} серверов")
            val batch = XrayEngine.buildProbeBatchConfig(servers.map { it.raw })
            batch.errors.forEach { (index, reason) ->
                val server = servers[index]
                results.add(ServerTestResult(server, false, Long.MAX_VALUE, "Конфигурация отклонена: $reason"))
            }
            if (batch.validIndices.isEmpty()) {
                return results.sortedBy { it.server.name }
            }
            XrayEngine.startProbeBatch(batch.config)
            engineRunning = true
            Thread.sleep(500)

            servers.forEachIndexed { index, server ->
                if (index !in batch.validIndices) return@forEachIndexed
                onProgress("Проверка ${index + 1}/${servers.size}: ${server.name}")
                val times = mutableListOf<Long>()
                val failures = mutableListOf<String>()
                val proxyPort = 20000 + index

                targets.forEach { (name, endpoint) ->
                    var connection: HttpURLConnection? = null
                    try {
                        val started = System.nanoTime()
                        connection = URL(endpoint).openConnection(
                            Proxy(Proxy.Type.SOCKS, InetSocketAddress("127.0.0.1", proxyPort))
                        ) as HttpURLConnection
                        connection.requestMethod = "GET"
                        connection.connectTimeout = 3500
                        connection.readTimeout = 3500
                        connection.instanceFollowRedirects = true
                        connection.setRequestProperty("User-Agent", "OnPulse-Android/1.0")
                        val status = connection.responseCode
                        val elapsed = (System.nanoTime() - started) / 1_000_000
                        if (status in 200..399) times.add(elapsed)
                        else failures.add("$name: HTTP $status")
                    } catch (error: Exception) {
                        failures.add("$name: ${error.message ?: error.javaClass.simpleName}")
                    } finally {
                        runCatching { connection?.disconnect() }
                    }
                }

                val passed = failures.isEmpty() && times.size == targets.size
                val average = if (times.isEmpty()) Long.MAX_VALUE else times.average().toLong()
                results.add(
                    ServerTestResult(
                        server = server,
                        passed = passed,
                        averageMs = average,
                        detail = if (passed) "Все сервисы доступны" else failures.joinToString("; ")
                    )
                )
            }
        } catch (error: Exception) {
            val reason = error.message ?: error.javaClass.simpleName
            servers.forEach { server ->
                if (results.none { it.server.id == server.id }) {
                    results.add(ServerTestResult(server, false, Long.MAX_VALUE, "Ошибка запуска проверки: $reason"))
                }
            }
        } finally {
            if (engineRunning) XrayEngine.stop()
        }

        return results.sortedWith(
            compareByDescending<ServerTestResult> { it.passed }.thenBy { it.averageMs }
        )
    }
}
