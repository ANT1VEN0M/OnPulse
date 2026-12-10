package com.bunker.onpulse.vpn

import com.bunker.onpulse.ServerConfig
import java.net.HttpURLConnection
import java.net.InetSocketAddress
import java.net.Proxy
import java.net.Socket
import java.net.URL
import java.util.concurrent.Callable
import java.util.concurrent.ExecutorCompletionService
import java.util.concurrent.Executors

data class ServiceCheckTarget(
    val name: String,
    val url: String,
    val enabled: Boolean = true,
    val custom: Boolean = false
) {
    companion object {
        val defaults = listOf(
            ServiceCheckTarget("Telegram", "https://web.telegram.org/"),
            ServiceCheckTarget("YouTube", "https://www.youtube.com/generate_204"),
            ServiceCheckTarget("ChatGPT", "https://chatgpt.com/"),
            ServiceCheckTarget("Gemini", "https://gemini.google.com/"),
            ServiceCheckTarget("ВКонтакте", "https://vk.com/", enabled = false),
            ServiceCheckTarget("Google", "https://www.google.com/generate_204", enabled = false),
            ServiceCheckTarget("Google Play", "https://play.google.com/store", enabled = false),
            ServiceCheckTarget("Яндекс Маркет", "https://market.yandex.ru/", enabled = false),
            ServiceCheckTarget("Ozon", "https://www.ozon.ru/", enabled = false),
            ServiceCheckTarget("Wildberries", "https://www.wildberries.ru/", enabled = false),
            ServiceCheckTarget("Avito", "https://www.avito.ru/", enabled = false),
            ServiceCheckTarget("Discord", "https://discord.com/app", enabled = false),
            ServiceCheckTarget("Steam", "https://store.steampowered.com/", enabled = false),
            ServiceCheckTarget("WhatsApp", "https://web.whatsapp.com/", enabled = false),
            ServiceCheckTarget("VK Видео", "https://vkvideo.ru/", enabled = false),
            ServiceCheckTarget("TikTok", "https://www.tiktok.com/", enabled = false),
            ServiceCheckTarget("Instagram", "https://www.instagram.com/", enabled = false),
            ServiceCheckTarget("Facebook", "https://www.facebook.com/", enabled = false),
            ServiceCheckTarget("X", "https://x.com/", enabled = false),
            ServiceCheckTarget("Reddit", "https://www.reddit.com/", enabled = false),
            ServiceCheckTarget("Netflix", "https://www.netflix.com/", enabled = false),
            ServiceCheckTarget("Spotify", "https://open.spotify.com/", enabled = false),
            ServiceCheckTarget("Twitch", "https://www.twitch.tv/", enabled = false),
            ServiceCheckTarget("GitHub", "https://github.com/", enabled = false),
            ServiceCheckTarget("RuTube", "https://rutube.ru/", enabled = false),
            ServiceCheckTarget("Мегамаркет", "https://megamarket.ru/", enabled = false),
            ServiceCheckTarget("DNS", "https://www.dns-shop.ru/", enabled = false),
            ServiceCheckTarget("AliExpress", "https://aliexpress.ru/", enabled = false),
            ServiceCheckTarget("Яндекс", "https://ya.ru/", enabled = false)
        )
    }
}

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
    private const val MAX_PARALLEL_REQUESTS = 12

    fun testAll(
        servers: List<ServerConfig>,
        targets: List<ServiceCheckTarget>,
        onProgress: (String) -> Unit,
        onServerResult: (ServerTestResult) -> Unit = {}
    ): List<ServerTestResult> {
        if (servers.isEmpty() || targets.isEmpty()) return emptyList()

        val results = mutableListOf<ServerTestResult>()
        var engineRunning = false
        var scanCompleted = false
        val executor = Executors.newFixedThreadPool(MAX_PARALLEL_REQUESTS)
        try {
            onProgress("Серверов: ${servers.size} · Сайтов на сервер: ${targets.size}")
            val batch = XrayEngine.buildProbeBatchConfig(servers.map { it.raw })
            val validServerCount = batch.validIndices.size
            val totalRequests = validServerCount * targets.size
            onProgress(
                "Подготовлено серверов: $validServerCount/${servers.size} · HTTP-запросов: $totalRequests"
            )
            batch.errors.forEach { (index, reason) ->
                val result = ServerTestResult(
                    servers[index], false, Long.MAX_VALUE,
                    "Конфигурация отклонена: $reason",
                    targets.associate { it.name to false }
                )
                results.add(result)
                onServerResult(result)
            }
            if (batch.validIndices.isEmpty()) return sortResults(results)

            // Do not turn a global Xray startup failure into hundreds of
            // misleading "dead server" results. A failed batch says nothing
            // about the individual subscriptions.
            XrayEngine.startProbeBatch(batch.config)
            engineRunning = true
            // runXray returning does not guarantee that every local SOCKS
            // inbound is already listening, especially after a previous VPN
            // session has just stopped. Never classify servers while the
            // shared probe engine is still bringing its listeners up.
            waitForProbeListeners(batch.validIndices)

            val completion = ExecutorCompletionService<EndpointResult>(executor)
            var submitted = 0
            servers.forEachIndexed { index, _ ->
                if (index !in batch.validIndices) return@forEachIndexed
                val proxyPort = 20000 + index
                targets.forEach { target ->
                    completion.submit(Callable { checkEndpoint(index, target.name, target.url, proxyPort) })
                    submitted++
                }
            }

            val collected = mutableMapOf<Int, MutableList<EndpointResult>>()
            var completedServers = 0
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
                            target.name to checks.any { it.service == target.name && it.failure == null }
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
                        completedServers++
                    }
                }
                if ((completed + 1) % 4 == 0 || completed == submitted - 1) {
                    onProgress(
                        "Серверов готово: $completedServers/$validServerCount · " +
                            "HTTP-запросы: ${completed + 1}/$submitted"
                    )
                }
            }

            // If every request failed while connecting to the local SOCKS
            // listeners, the probe engine died or its listeners disappeared.
            // That is an infrastructure failure, not evidence that every
            // remote server is dead. Keep the previous results untouched.
            val endpointResults = collected.values.flatten()
            val allFailedAtLocalProxy = endpointResults.isNotEmpty() &&
                endpointResults.all { result ->
                    result.elapsedMs == null && isLocalProxyFailure(result.failure.orEmpty())
                }
            if (allFailedAtLocalProxy) {
                throw IllegalStateException(
                    "Проверочный Xray потерял локальные SOCKS-порты. Серверы не признаны мёртвыми."
                )
            }

            // Publish per-server results only after the shared probe batch has
            // completed and passed the infrastructure checks above.
            for (result: ServerTestResult in results) {
                val serverIndex: Int = servers.indexOf(result.server)
                if (serverIndex >= 0 && collected.containsKey(serverIndex)) {
                    onServerResult(result)
                }
            }
            scanCompleted = true
        } catch (error: Exception) {
            if (!scanCompleted) {
                throw IllegalStateException(
                    "Проверка Xray прервалась. Результаты не засчитаны, серверы не признаны мёртвыми: ${error.message ?: error.javaClass.simpleName}",
                    error
                )
            }
            val reason = error.message ?: error.javaClass.simpleName
            servers.forEach { server ->
                if (results.none { it.server.id == server.id }) {
                    val failed = ServerTestResult(
                        server, false, Long.MAX_VALUE, "Ошибка проверки: $reason",
                        targets.associate { it.name to false }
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

    private fun waitForProbeListeners(validIndices: Set<Int>) {
        require(validIndices.isNotEmpty()) { "Нет проверочных SOCKS-портов" }
        val ordered = validIndices.sorted()
        // A few evenly distributed ports are enough to verify that Xray has
        // finished creating the batch listeners without opening thousands of
        // short-lived sockets for large subscriptions.
        val sampleCount = minOf(ordered.size, 16)
        // Avoid dividing by (sampleCount - 1) when a single server is tested.
        val sample = if (sampleCount <= 1 || sampleCount == ordered.size) ordered else
            (0 until sampleCount).map { position ->
                ordered[(position.toLong() * (ordered.size - 1) / (sampleCount - 1)).toInt()]
            }.distinct()
        val deadline = System.nanoTime() + 10_000_000_000L
        var lastMissingPort = -1
        while (System.nanoTime() < deadline) {
            lastMissingPort = sample.firstOrNull { index -> !isSocksReady(20000 + index) }
                ?.let { 20000 + it } ?: -1
            if (lastMissingPort == -1) return
            Thread.sleep(150)
        }
        throw IllegalStateException(
            "Проверочный Xray запустился, но SOCKS-порты не готовы (пример порта: $lastMissingPort). Серверы не признаны мёртвыми."
        )
    }

    private fun sortResults(results: List<ServerTestResult>): List<ServerTestResult> =
        results.sortedWith(compareByDescending<ServerTestResult> { it.passed }.thenBy { it.averageMs })

    /**
     * A TCP listener is not enough: after a fast stop/start cycle an old or
     * half-initialized local listener can accept TCP but fail the SOCKS5
     * negotiation. Verify the actual proxy protocol before sending HTTP checks.
     */
    private fun isSocksReady(port: Int): Boolean {
        val socket = Socket()
        return try {
            socket.connect(InetSocketAddress("127.0.0.1", port), 400)
            socket.soTimeout = 700
            val output = socket.getOutputStream()
            val input = socket.getInputStream()
            output.write(byteArrayOf(0x05, 0x01, 0x00))
            output.flush()
            val version = input.read()
            val method = input.read()
            version == 0x05 && method == 0x00
        } catch (_: Exception) {
            false
        } finally {
            runCatching { socket.close() }
        }
    }

    private fun isLocalProxyFailure(message: String): Boolean {
        val value = message.lowercase()
        return listOf(
            "127.0.0.1", "localhost", "socks", "proxy",
            "connection refused", "connection reset",
            "failed to connect", "no route to host"
        ).any(value::contains)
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
            connection.instanceFollowRedirects = false
            connection.setRequestProperty("User-Agent", "OnPulse-Android/1.0")
            val status = connection.responseCode
            val elapsed = (System.nanoTime() - started) / 1_000_000
            if (status in 200..499) EndpointResult(serverIndex, name, elapsed, null)
            else EndpointResult(serverIndex, name, null, "$name: HTTP $status")
        } catch (error: Exception) {
            EndpointResult(serverIndex, name, null, "$name: ${error.message ?: error.javaClass.simpleName}")
        } finally {
            runCatching { connection?.disconnect() }
        }
    }
}
