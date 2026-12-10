package com.bunker.onpulse.vpn

import com.bunker.onpulse.ServerConfig
import java.net.HttpURLConnection
import java.net.InetSocketAddress
import java.net.Proxy
import java.net.URL
import java.util.concurrent.Callable
import java.util.concurrent.ExecutorCompletionService
import java.util.concurrent.Executors

data class ServerTestResult(
    val server: ServerConfig,
    val passed: Boolean,
    val averageMs: Long,
    val detail: String,
    val serviceResults: Map<String, Boolean> = emptyMap()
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

    private const val MAX_PARALLEL_REQUESTS = 32

    fun testAll(
        servers: List<ServerConfig>,
        onProgress: (String) -> Unit,
        onServerResult: (ServerTestResult) -> Unit = {}
    ): List<ServerTestResult> {
        if (servers.isEmpty()) return emptyList()

        val results = mutableListOf<ServerTestResult>()
        var engineRunning = false
        val executor = Executors.newFixedThreadPool(MAX_PARALLEL_REQUESTS)
        try {
            onProgress("Подготовка проверки: ${servers.size} серверов")
            val batch = XrayEngine.buildProbeBatchConfig(servers.map { it.raw })
            batch.errors.forEach { (index, reason) ->
                val result = ServerTestResult(
                    servers[index], false, Long.MAX_VALUE,
                    "Конфигурация отклонена: $reason",
                    targets.associate { it.first to false }
                )
                results.add(result)
                onServerResult(result)
            }
            if (batch.validIndices.isEmpty()) return sortResults(results)

            XrayEngine.startProbeBatch(batch.config)
            engineRunning = true
            Thread.sleep(250)

            val completion = ExecutorCompletionService<EndpointResult>(executor)
            var submitted = 0
            servers.forEachIndexed { index, _ ->
                if (index !in batch.validIndices) return@forEachIndexed
                val proxyPort = 20000 + index
                targets.forEach { (name, endpoint) ->
                    completion.submit(Callable { checkEndpoint(index, name, endpoint, proxyPort) })
                    submitted++
                }
            }

            val collected = mutableMapOf<Int, MutableList<EndpointResult>>()
            repeat(submitted) { completed ->
                val result = runCatching { completion.take().get() }.getOrElse {
                    EndpointResult(-1, "Проверка", null, it.message ?: "Ошибка потока")
                }
                if (result.serverIndex >= 0) {
                    val checks = collected.getOrPut(result.serverIndex) { mutableListOf() }
                    checks.add(result)
                    if (checks.size == targets.size) {
                        val server = servers[result.serverIndex]
                        val times = checks.mapNotNull { it.elapsedMs }
                        val failures = checks.filter { it.failure != null }
                        val passed = failures.isEmpty() && times.size == targets.size
                        val serviceResults = targets.associate { target ->
                            target.first to checks.any { it.service == target.first && it.failure == null }
                        }
                        val serverResult = ServerTestResult(
                            server = server,
                            passed = passed,
                            averageMs = if (times.size == targets.size) times.average().toLong() else Long.MAX_VALUE,
                            detail = if (passed) "Все сервисы доступны"
                                else failures.joinToString("; ") { it.failure.orEmpty() }.ifBlank { "Не все сервисы ответили" },
                            serviceResults = serviceResults
                        )
                        results.add(serverResult)
                        onServerResult(serverResult)
                    }
                }
                if ((completed + 1) % 4 == 0 || completed == submitted - 1) {
                    onProgress("Проверено запросов: ${completed + 1}/$submitted")
                }
            }
        } catch (error: Exception) {
            val reason = error.message ?: error.javaClass.simpleName
            servers.forEach { server ->
                if (results.none { it.server.id == server.id }) {
                    val failed = ServerTestResult(
                        server, false, Long.MAX_VALUE, "Ошибка проверки: $reason",
                        targets.associate { it.first to false }
                    )
                    results.add(failed)
                    onServerResult(failed)
                }
            }
        } finally {
            executor.shutdownNow()
            if (engineRunning) XrayEngine.stop()
        }

        return sortResults(results)
    }

    private fun sortResults(results: List<ServerTestResult>): List<ServerTestResult> =
        results.sortedWith(compareByDescending<ServerTestResult> { it.passed }.thenBy { it.averageMs })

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
