package com.bunker.onpulse.vpn

import com.bunker.onpulse.ServerConfig
import java.net.HttpURLConnection
import java.net.InetSocketAddress
import java.net.Proxy
import java.net.URL
import java.util.concurrent.Callable
import java.util.concurrent.Executors
import java.util.concurrent.Future

data class ServerTestResult(
    val server: ServerConfig,
    val passed: Boolean,
    val averageMs: Long,
    val detail: String
)

private data class EndpointResult(
    val serverIndex: Int,
    val service: String,
    val elapsedMs: Long?,
    val failure: String?
)

object ServerTester {
    private val targets = listOf(
        "Telegram" to "https://web.telegram.org/",
        "YouTube" to "https://www.youtube.com/generate_204",
        "ChatGPT" to "https://chatgpt.com/",
        "Gemini" to "https://gemini.google.com/"
    )

    // Все сервисы проверяются параллельно, а общий пул ограничивает нагрузку.
    // 32 одновременных GET-запроса вместо четырёх последовательных запросов на сервер.
    private const val MAX_PARALLEL_REQUESTS = 32

    fun testAll(
        servers: List<ServerConfig>,
        onProgress: (String) -> Unit
    ): List<ServerTestResult> {
        if (servers.isEmpty()) return emptyList()

        val results = mutableListOf<ServerTestResult>()
        var engineRunning = false
        val executor = Executors.newFixedThreadPool(MAX_PARALLEL_REQUESTS)
        try {
            onProgress("Подготовка проверки: ${servers.size} серверов")
            val batch = XrayEngine.buildProbeBatchConfig(servers.map { it.raw })
            batch.errors.forEach { (index, reason) ->
                results.add(ServerTestResult(servers[index], false, Long.MAX_VALUE, "Конфигурация отклонена: $reason"))
            }
            if (batch.validIndices.isEmpty()) return results.sortedBy { it.server.name }

            XrayEngine.startProbeBatch(batch.config)
            engineRunning = true
            Thread.sleep(250)

            val jobs = mutableListOf<Future<EndpointResult>>()
            servers.forEachIndexed { index, server ->
                if (index !in batch.validIndices) return@forEachIndexed
                val proxyPort = 20000 + index
                targets.forEach { (name, endpoint) ->
                    jobs += executor.submit(Callable {
                        checkEndpoint(index, name, endpoint, proxyPort)
                    })
                }
            }

            val collected = mutableListOf<EndpointResult>()
            jobs.forEachIndexed { completed, future ->
                val result = try {
                    future.get()
                } catch (error: Exception) {
                    EndpointResult(-1, "Проверка", null, error.message ?: "Ошибка потока")
                }
                if (result.serverIndex >= 0) collected += result
                if ((completed + 1) % 4 == 0 || completed == jobs.lastIndex) {
                    onProgress("Проверено сервисов: ${completed + 1}/${jobs.size}")
                }
            }

            servers.forEachIndexed { index, server ->
                if (index !in batch.validIndices) return@forEachIndexed
                val checks = collected.filter { it.serverIndex == index }
                val failures = checks.filter { it.failure != null }.mapNotNull { it.failure }
                val times = checks.mapNotNull { it.elapsedMs }
                val passed = checks.size == targets.size && failures.isEmpty() && times.size == targets.size
                val average = if (times.isEmpty()) Long.MAX_VALUE else times.average().toLong()
                results.add(
                    ServerTestResult(
                        server = server,
                        passed = passed,
                        averageMs = average,
                        detail = if (passed) "Все сервисы доступны" else failures.joinToString("; ").ifBlank { "Не все сервисы ответили" }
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
            executor.shutdownNow()
            if (engineRunning) XrayEngine.stop()
        }

        return results.sortedWith(compareByDescending<ServerTestResult> { it.passed }.thenBy { it.averageMs })
    }

    private fun checkEndpoint(
        serverIndex: Int,
        name: String,
        endpoint: String,
        proxyPort: Int
    ): EndpointResult {
        var connection: HttpURLConnection? = null
        return try {
            val started = System.nanoTime()
            connection = URL(endpoint).openConnection(
                Proxy(Proxy.Type.SOCKS, InetSocketAddress("127.0.0.1", proxyPort))
            ) as HttpURLConnection
            connection.requestMethod = "GET"
            connection.connectTimeout = 2500
            connection.readTimeout = 3000
            // 3xx тоже считается доступностью; не тратим время на цепочки редиректов.
            connection.instanceFollowRedirects = false
            connection.setRequestProperty("User-Agent", "OnPulse-Android/1.0")
            val status = connection.responseCode
            val elapsed = (System.nanoTime() - started) / 1_000_000
            if (status in 200..399) EndpointResult(serverIndex, name, elapsed, null)
            else EndpointResult(serverIndex, name, null, "$name: HTTP $status")
        } catch (error: Exception) {
            EndpointResult(serverIndex, name, null, "$name: ${error.message ?: error.javaClass.simpleName}")
        } finally {
            runCatching { connection?.disconnect() }
        }
    }
}
