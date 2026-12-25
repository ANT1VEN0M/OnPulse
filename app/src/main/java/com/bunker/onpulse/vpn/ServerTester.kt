package com.bunker.onpulse.vpn

import com.bunker.onpulse.ServerConfig
import com.bunker.onpulse.DiagnosticsLog
import java.net.HttpURLConnection
import java.net.InetSocketAddress
import java.net.Proxy
import java.net.Socket
import java.net.URL
import java.util.concurrent.Callable
import java.util.concurrent.ExecutorCompletionService
import java.util.concurrent.Executors
import java.util.concurrent.Future
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger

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
    val serviceResults: Map<String, Boolean> = emptyMap(),
    val downloadMbps: Double? = null,
    val downloadFailure: String? = null
)

private data class EndpointResult(
    val serverIndex: Int,
    val service: String,
    val elapsedMs: Long?,
    val failure: String?,
    val attemptMs: Long? = elapsedMs,
    val host: String? = null,
    val failureType: String? = null
)

object ServerTester {
    private const val MAX_PARALLEL_REQUESTS = 48

    // Keep each native Xray instance deliberately small. Thousands of
    // simultaneous inbounds make libXray unstable on some Android devices.
    private const val SERVERS_PER_BATCH = 24

    // Counts probe tasks that are actually executing, including tasks left behind
    // by an earlier batch whose executor did not terminate after interruption.
    private val activeProbeWorkers = AtomicInteger(0)
    private val activeProbeExecutors = AtomicInteger(0)

    internal fun hasPendingProbeWorkers(): Boolean =
        activeProbeWorkers.get() > 0 || activeProbeExecutors.get() > 0

    /** Safely clear a stale probe-owned engine lock after all old workers drain. */
    internal fun recoverStaleProbeEngine(): Boolean = XrayEngine.withLifecycleLock {
        check(!hasPendingProbeWorkers()) { "Потоки предыдущей проверки ещё не завершились." }
        check(!XrayEngine.hasAttachedService()) { "VPN-сервис всё ещё владеет Xray." }
        if (runCatching { XrayEngine.isRunning() }.getOrDefault(true)) {
            XrayEngine.stop()
        }
        check(!XrayEngine.isRunning()) { "Xray не подтвердил остановку после восстановления." }
        // Release only the stale probe-owned lock while still holding the same
        // lifecycle lock. A waiting VPN start will acquire the lock afterwards
        // and reassert engineBusy before touching the native engine.
        VpnStatus.setEngineBusy(false)
        true
    }

    private fun releaseProbeExecutor(executor: java.util.concurrent.ExecutorService, terminated: Boolean) {
        if (terminated) {
            activeProbeExecutors.decrementAndGet()
            return
        }
        Thread({
            var interrupted = false
            try {
                // An interrupt is not proof that the executor has terminated.
                // Keep waiting so the global Xray lock cannot be released early.
                while (!executor.isTerminated) {
                    try {
                        executor.awaitTermination(1, TimeUnit.MINUTES)
                    } catch (_: InterruptedException) {
                        interrupted = true
                    }
                }
            } finally {
                activeProbeExecutors.decrementAndGet()
                if (interrupted) Thread.currentThread().interrupt()
            }
        }, "OnPulse-ProbeExecutorDrain").apply { isDaemon = true }.start()
    }

    private fun <T> withProbeWorker(block: () -> T): T {
        activeProbeWorkers.incrementAndGet()
        try {
            return block()
        } finally {
            activeProbeWorkers.decrementAndGet()
        }
    }

    fun testAll(
        servers: List<ServerConfig>,
        targets: List<ServiceCheckTarget>,
        onProgress: (String) -> Unit,
        onServerResult: (ServerTestResult) -> Unit = {},
        minimumDownloadMbps: Double? = null
    ): List<ServerTestResult> = XrayEngine.withLifecycleLock {
        DiagnosticsLog.info("SERVER_TESTER", "Lifecycle lock acquired; servers=${servers.size}, targets=${targets.size}")
        try {
            testAllLocked(servers, targets, onProgress, onServerResult, minimumDownloadMbps?.takeIf { it > 0.0 })
        } catch (error: Throwable) {
            DiagnosticsLog.error("SERVER_TESTER", "Full scan aborted", error)
            throw error
        } finally {
            DiagnosticsLog.info("SERVER_TESTER", "Full scan transaction finished")
        }
    }

    private fun testAllLocked(
        servers: List<ServerConfig>,
        targets: List<ServiceCheckTarget>,
        onProgress: (String) -> Unit,
        onServerResult: (ServerTestResult) -> Unit = {},
        minimumDownloadMbps: Double? = null
    ): List<ServerTestResult> {
        if (servers.isEmpty() || targets.isEmpty()) return emptyList()

        val results = mutableListOf<ServerTestResult>()
        val chunks = servers.chunked(SERVERS_PER_BATCH)
        var finishedServers = 0
        onProgress("Серверов: ${servers.size} · Сайтов на сервер: ${targets.size}")

        chunks.forEachIndexed { chunkIndex, chunk ->
            DiagnosticsLog.info("SERVER_TESTER", "Starting batch ${chunkIndex + 1}/${chunks.size}; size=${chunk.size}")
            onProgress(
                "Пакет ${chunkIndex + 1}/${chunks.size} · серверов в пакете: ${chunk.size} · " +
                    "готово: $finishedServers/${servers.size}"
            )
            val chunkResults = runProbeChunk(chunk, targets, minimumDownloadMbps) { done, total ->
                onProgress(
                    "Пакет ${chunkIndex + 1}/${chunks.size} · " +
                        "серверов готово: $done/${chunk.size} · " +
                        "общий прогресс: ${finishedServers + done}/${servers.size}"
                )
            }
            results.addAll(chunkResults)
            DiagnosticsLog.info("SERVER_TESTER", "Batch ${chunkIndex + 1} returned ${chunkResults.size} results")
            finishedServers += chunk.size
        }

        // Do not publish partial results if any Xray batch failed. The caller
        // keeps the last known-good scan instead of replacing it with false negatives.
        results.forEach(onServerResult)
        return sortResults(results)
    }

    private fun runProbeChunk(
        servers: List<ServerConfig>,
        targets: List<ServiceCheckTarget>,
        minimumDownloadMbps: Double?,
        onProgress: (Int, Int) -> Unit
    ): List<ServerTestResult> {
        val batchStartedNanos = System.nanoTime()
        val results = mutableListOf<ServerTestResult>()
        val executor = Executors.newFixedThreadPool(MAX_PARALLEL_REQUESTS)
        val speedExecutor = Executors.newFixedThreadPool(3)
        activeProbeExecutors.addAndGet(2)
        val speedFutures = mutableMapOf<Int, Future<DownloadProbeResult>>()
        var engineStarted = false
        try {
            // A previous native run may report stopped before Android has released
            // every loopback listener. Never reuse this batch's port range until
            // the OS confirms that all ports are actually closed.
            DiagnosticsLog.info("SERVER_TESTER", "Preflight: checking stale local SOCKS listeners")
            ensureProbeListenersReleased(servers.indices)
            DiagnosticsLog.info("SERVER_TESTER", "Preflight passed; building probe config")

            val batch = XrayEngine.buildProbeBatchConfig(servers.map { it.raw })
            val validServerCount = batch.validIndices.size
            val totalRequests = validServerCount * targets.size
            batch.errors.forEach { (index, reason) ->
                results.add(
                    ServerTestResult(
                        servers[index], false, Long.MAX_VALUE,
                        "Конфигурация отклонена: $reason",
                        targets.associate { it.name to false }
                    )
                )
            }
            if (batch.validIndices.isEmpty()) return results

            // Mark cleanup as required before invoking native start: runXray may
            // partially start and then fail its state confirmation.
            engineStarted = true
            DiagnosticsLog.info("SERVER_TESTER", "Starting probe Xray; validServers=$validServerCount/${servers.size}, rejected=${batch.errors.size}, requests=$totalRequests, httpWorkers=$MAX_PARALLEL_REQUESTS")
            XrayEngine.startProbeBatch(batch.config)
            DiagnosticsLog.info("SERVER_TESTER", "Probe Xray start returned; waiting for SOCKS listeners")
            waitForProbeListeners(batch.validIndices)
            DiagnosticsLog.info("SERVER_TESTER", "All expected SOCKS listeners are ready")

            val completion = ExecutorCompletionService<EndpointResult>(executor)
            var submitted = 0
            servers.forEachIndexed { index, _ ->
                if (index !in batch.validIndices) return@forEachIndexed
                val port = 20000 + index
                targets.forEach { target ->
                    completion.submit(Callable { withProbeWorker { checkEndpoint(index, target.name, target.url, port) } })
                    submitted++
                }
            }

            val collected = mutableMapOf<Int, MutableList<EndpointResult>>()
            var completedServers = 0
            repeat(submitted) { completed ->
                val endpoint = runCatching { completion.take().get() }.getOrElse {
                    EndpointResult(-1, "Проверка", null, it.message ?: "Ошибка потока")
                }
                if (endpoint.serverIndex >= 0) {
                    val checks = collected.getOrPut(endpoint.serverIndex) { mutableListOf() }
                    checks.add(endpoint)
                    if (checks.size == targets.size) {
                        // Check the exact listener used by this server after its
                        // HTTP work. This catches disappearing inbounds during a scan.
                        if (!runCatching { XrayEngine.isRunning() }.getOrDefault(false)) {
                            throw IllegalStateException(
                                "Проверочный Xray завершился во время проверки сервера #${endpoint.serverIndex + 1}."
                            )
                        }
                        val port = 20000 + endpoint.serverIndex
                        if (!isSocksReady(port)) {
                            throw IllegalStateException(
                                "Проверочный Xray потерял SOCKS-порт $port во время проверки сервера #${endpoint.serverIndex + 1}."
                            )
                        }

                        val server = servers[endpoint.serverIndex]
                        val times = checks.mapNotNull { it.elapsedMs }
                        val failures = checks.filter { it.failure != null }
                        val serviceResults = targets.associate { target ->
                            target.name to checks.any { it.service == target.name && it.failure == null }
                        }
                        // Auto-selection must never choose a partial route. Every
                        // service explicitly enabled by the user is a requirement.
                        // Partial results remain visible in the server list, but are
                        // not eligible for automatic connection.
                        val successfulChecks = times.size
                        val servicesPassed = successfulChecks == targets.size
                        // Throughput is measured only after all selected service checks pass.
                        // Probes are deliberately sequential and capped at 512 KiB per server.
                        if (servicesPassed && minimumDownloadMbps != null) {
                            // Run up to three tiny downloads concurrently while HTTP results are collected.
                            speedFutures[endpoint.serverIndex] = speedExecutor.submit(Callable { withProbeWorker { measureDownloadMbps(port) } })
                        }
                        val downloadMbps: Double? = null
                        val downloadFailure: String? = null
                        val speedPassed = minimumDownloadMbps == null
                        val passed = servicesPassed && speedPassed
                        val detail = when {
                            !servicesPassed && successfulChecks > 0 ->
                                "Частично доступен: ${successfulChecks}/${targets.size} проверок"
                            !servicesPassed -> failures.joinToString("; ") { it.failure.orEmpty() }
                                .ifBlank { "Нет успешных ответов" }
                            minimumDownloadMbps != null ->
                                "Сервисы доступны · ожидается замер скорости"
                            else -> "Все сервисы доступны"
                        }
                        results.add(
                            ServerTestResult(
                                server = server,
                                passed = passed,
                                averageMs = if (times.isNotEmpty()) times.average().toLong() else Long.MAX_VALUE,
                                detail = detail,
                                serviceResults = serviceResults,
                                downloadMbps = downloadMbps,
                                downloadFailure = downloadFailure
                            )
                        )
                        completedServers++
                    }
                }
                if ((completed + 1) % 4 == 0 || completed == submitted - 1) {
                    onProgress(completedServers, validServerCount)
                }
            }

            val endpointResults = collected.values.flatten()
            val failedEndpoints = endpointResults.filter { it.failure != null }
            if (failedEndpoints.isNotEmpty()) {
                val localProxyFailures = failedEndpoints.count { isLocalProxyFailure(it.failure.orEmpty()) }
                val sample = failedEndpoints.first().failure.orEmpty().take(180)
                val byService = failedEndpoints.groupingBy { it.service }.eachCount()
                    .entries.sortedByDescending { it.value }
                    .joinToString(",") { "${it.key}:${it.value}" }
                val byFailure = failedEndpoints.mapNotNull { it.failure }
                    .groupingBy { message ->
                        when {
                            message.contains("timeout", true) || message.contains("timed out", true) -> "timeout"
                            message.contains("connection closed", true) -> "connection_closed"
                            message.contains("refused", true) -> "connection_refused"
                            message.contains("HTTP ", true) -> "http_status"
                            else -> "other"
                        }
                    }.eachCount().entries.sortedByDescending { it.value }
                    .joinToString(",") { "${it.key}:${it.value}" }
                val byException = failedEndpoints.groupingBy { it.failureType ?: "unknown" }
                    .eachCount().entries.sortedByDescending { it.value }.take(6)
                    .joinToString(",") { "${it.key}:${it.value}" }
                val byHost = failedEndpoints.groupingBy { it.host ?: "unknown" }
                    .eachCount().entries.sortedByDescending { it.value }.take(6)
                    .joinToString(",") { "${it.key}:${it.value}" }
                // Aggregate failures by the actual candidate node as well as by host.
                // This distinguishes exit-specific filtering from destination-wide failures
                // without logging raw share links, credentials, UUIDs, or server addresses.
                val byServer = failedEndpoints.groupBy { it.serverIndex }
                    .entries.sortedByDescending { it.value.size }.take(12)
                    .joinToString("|") { (index, failures) ->
                        val server = servers.getOrNull(index)
                        val causes = failures.groupingBy {
                            "${it.service}:${it.failureType ?: "unknown"}@${it.host ?: "unknown"}"
                        }.eachCount().entries.sortedByDescending { it.value }.take(5)
                            .joinToString(",") { "${it.key}x${it.value}" }
                        "${server?.protocol ?: "?"}:${server?.name ?: "server#${index + 1}"}[${failures.size}]{$causes}"
                    }.take(1800)
                val slowestFailures = failedEndpoints.sortedByDescending { it.attemptMs ?: 0L }.take(3)
                    .joinToString("|") { "${it.service}@${it.host}:${it.attemptMs ?: -1}ms" }
                DiagnosticsLog.warn(
                    "SERVER_TESTER",
                    "HTTP batch summary: failed=${failedEndpoints.size}/${endpointResults.size}; " +
                        "localProxy=${localProxyFailures}; byService=$byService; byFailure=$byFailure; " +
                        "byException=$byException; byHost=$byHost; byServer=$byServer; " +
                        "slowest=$slowestFailures; sample=$sample"
                )
            }
            val allFailedAtLocalProxy = endpointResults.isNotEmpty() &&
                endpointResults.all { it.elapsedMs == null && isLocalProxyFailure(it.failure.orEmpty()) }
            if (allFailedAtLocalProxy) {
                throw IllegalStateException(
                    "Все запросы упёрлись в локальный SOCKS-прокси. Результаты пакета отброшены."
                )
            }
            // Use one shared 4.5s deadline for the whole batch. Calling get(4500)
            // separately for every server serializes the timeout and can add tens
            // of seconds when several routes stall. The probes themselves still
            // run concurrently (3 workers); unfinished probes are cancelled.
            val speedDeadlineNanos = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(4500)
            val finalizedResults = results.map { result ->
                val serverIndex = servers.indexOf(result.server)
                val future = speedFutures[serverIndex]
                if (minimumDownloadMbps == null || future == null || !result.serviceResults.values.all { it }) {
                    result
                } else {
                    val probe = try {
                        val remainingNanos = speedDeadlineNanos - System.nanoTime()
                        if (remainingNanos <= 0L) throw java.util.concurrent.TimeoutException("batch speed deadline")
                        future.get(remainingNanos, TimeUnit.NANOSECONDS)
                    } catch (error: Exception) {
                        future.cancel(true)
                        DownloadProbeResult(null, "timeout: ${error.javaClass.simpleName}")
                    }
                    val mbps = probe.mbps
                    val failure = probe.failure
                    val passedSpeed = mbps != null && mbps >= minimumDownloadMbps
                    val detail = when {
                        mbps == null -> "Замер скорости не удался: ${failure ?: "неизвестная ошибка"}"
                        !passedSpeed -> "Скорость ниже порога: %.2f из %.2f Мбит/с".format(java.util.Locale.ROOT, mbps, minimumDownloadMbps)
                        else -> "Все сервисы доступны · %.2f Мбит/с".format(java.util.Locale.ROOT, mbps)
                    }
                    DiagnosticsLog.info("SERVER_SPEED", "${result.server.name}: ${mbps?.let { "%.2f".format(java.util.Locale.ROOT, it) } ?: "failed ($failure)"} Mbps; threshold=$minimumDownloadMbps")
                    result.copy(passed = passedSpeed, detail = detail, downloadMbps = mbps, downloadFailure = failure)
                }
            }
            speedFutures.values.forEach { if (!it.isDone) it.cancel(true) }

            return finalizedResults
        } catch (error: Exception) {
            DiagnosticsLog.error("SERVER_TESTER", "Probe batch failed", error)
            throw IllegalStateException(
                "Пакет проверки прерван; серверы этого пакета не признаны мёртвыми: " +
                    (error.message ?: error.javaClass.simpleName),
                error
            )
        } finally {
            executor.shutdownNow()
            speedExecutor.shutdownNow()
            // Do not stop/restart the native engine while probe workers may still
            // hold SOCKS connections. Await both pools, not just shutdownNow().
            val workersTerminated = runCatching { executor.awaitTermination(6, TimeUnit.SECONDS) }.getOrDefault(false)
            val speedWorkersTerminated = runCatching { speedExecutor.awaitTermination(6, TimeUnit.SECONDS) }.getOrDefault(false)
            releaseProbeExecutor(executor, workersTerminated)
            releaseProbeExecutor(speedExecutor, speedWorkersTerminated)
            DiagnosticsLog.info("SERVER_TESTER", "HTTP worker shutdown complete=$workersTerminated; speed worker shutdown complete=$speedWorkersTerminated; activeProbeExecutors=${activeProbeExecutors.get()}; engineStarted=$engineStarted")
            // Never stop/restart Xray while either pool may still own a SOCKS connection.
            // If a worker ignores interruption, abort this scan and let the next preflight
            // perform native cleanup instead of racing an active worker.
            check(workersTerminated && speedWorkersTerminated) {
                "Потоки проверки не завершились за 6 секунд (HTTP=$workersTerminated, speed=$speedWorkersTerminated); остановка Xray отменена."
            }
            if (engineStarted) {
                // A failed native stop must abort the whole scan. Native state=false
                // alone is insufficient: verify that this batch released every
                // localhost listener before another batch can reuse its port range.
                DiagnosticsLog.info("SERVER_TESTER", "Stopping probe Xray")
                XrayEngine.stop()
                check(!XrayEngine.isRunning()) {
                    "Xray не остановился после пакета проверки; следующий пакет заблокирован."
                }
                waitForProbeListenersClosed(servers.indices)
                DiagnosticsLog.info("SERVER_TESTER", "Probe Xray stopped and local listeners released")
                val batchElapsedMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - batchStartedNanos)
                DiagnosticsLog.info("SERVER_TESTER", "Batch duration=${batchElapsedMs}ms; httpWorkers=$MAX_PARALLEL_REQUESTS; servers=${servers.size}; targets=${targets.size}")
            }
        }
    }

    private fun waitForProbeListeners(validIndices: Set<Int>) {
        require(validIndices.isNotEmpty()) { "Нет проверочных SOCKS-портов" }
        // Check every listener, not a sample. A batch is intentionally small,
        // so full validation is cheap and prevents work starting on missing ports.
        val deadline = System.nanoTime() + 15_000_000_000L
        var missing = emptyList<Int>()
        while (System.nanoTime() < deadline) {
            missing = validIndices.filter { index -> !isSocksReady(20000 + index) }
            if (missing.isEmpty()) return
            Thread.sleep(150)
        }
        throw IllegalStateException(
            "Проверочный Xray запустился, но не поднял SOCKS-порты: " +
                missing.take(8).joinToString { (20000 + it).toString() } +
                if (missing.size > 8) " и ещё ${missing.size - 8}" else ""
        )
    }

    /**
     * A previous scan can leave loopback listeners behind even when getXrayState
     * already reports false. The old preflight only detected those ports and
     * aborted without attempting native cleanup, so every later scan failed
     * until the whole app process was restarted. Recover the shared libXray
     * instance once before giving up; never start a new batch on dirty ports.
     */
    private fun ensureProbeListenersReleased(indices: IntRange) {
        // The UI state can briefly lag service teardown/health reporting. Never
        // stop or share libXray with a live VpnService, even if its status says disconnected.
        check(!XrayEngine.hasAttachedService()) {
            "VPN-сервис ещё владеет Xray. Проверка серверов заблокирована до полного отключения VPN."
        }
        // A previous executor may have outlived its 6-second shutdown wait.
        // Do not stop the process-wide Xray instance while any old task can
        // still be using a loopback SOCKS listener.
        val activeWorkers = activeProbeWorkers.get()
        val activeExecutors = activeProbeExecutors.get()
        check(activeWorkers == 0 && activeExecutors == 0) {
            "Предыдущая проверка ещё не освободила рабочие потоки (активных задач: $activeWorkers, пулов: $activeExecutors). " +
                "Очистка Xray и повторный запуск заблокированы до полного завершения."
        }
        try {
            waitForProbeListenersClosed(indices)
            return
        } catch (firstError: Exception) {
            DiagnosticsLog.warn("SERVER_TESTER", "Stale listener detected; attempting Xray stop/recovery", firstError)
            val recovery = runCatching {
                XrayEngine.stop()
                check(!XrayEngine.isRunning()) {
                    "Xray всё ещё работает после повторной очистки."
                }
                waitForProbeListenersClosed(indices)
            }
            if (recovery.isSuccess) {
                DiagnosticsLog.info("SERVER_TESTER", "Stale listener recovery succeeded")
                return
            }
            val recoveryMessage = recovery.exceptionOrNull()?.message
                ?: "неизвестная ошибка повторной очистки"
            DiagnosticsLog.error("SERVER_TESTER", "Stale listener recovery failed", recovery.exceptionOrNull())
            throw IllegalStateException(
                "После прошлой проверки остались занятые SOCKS-порты. " +
                    "Автоочистка Xray не помогла: $recoveryMessage. " +
                    "Первичная причина: ${firstError.message ?: firstError.javaClass.simpleName}",
                recovery.exceptionOrNull() ?: firstError
            )
        }
    }

    private fun waitForProbeListenersClosed(indices: IntRange) {
        val deadline = System.nanoTime() + 10_000_000_000L
        var occupied = emptyList<Int>()
        while (System.nanoTime() < deadline) {
            occupied = indices.filter { index -> isTcpPortOpen(20000 + index) }
            if (occupied.isEmpty()) return
            Thread.sleep(100)
        }
        throw IllegalStateException(
            "Локальные SOCKS-порты заняты до/после запуска Xray: " +
                occupied.take(8).joinToString { (20000 + it).toString() } +
                if (occupied.size > 8) " и ещё ${occupied.size - 8}" else ""
        )
    }

    private fun isTcpPortOpen(port: Int): Boolean {
        val socket = Socket()
        return try {
            socket.connect(InetSocketAddress("127.0.0.1", port), 150)
            true
        } catch (_: Exception) {
            false
        } finally {
            runCatching { socket.close() }
        }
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

    /**
     * Measures a small download through the tested server's own SOCKS port.
     * This is intentionally not the full user-facing speed test: no upload,
     * no parallel probes, and a hard 256 KiB response limit per eligible node.
     */
    private data class DownloadProbeResult(val mbps: Double?, val failure: String? = null)

    /** Short bounded download probe: no upload, no retries, 256 KiB maximum. */
    private fun measureDownloadMbps(proxyPort: Int): DownloadProbeResult {
        var connection: HttpURLConnection? = null
        return try {
            val started = System.nanoTime()
            connection = URL("https://speed.cloudflare.com/__down?bytes=262144").openConnection(
                Proxy(Proxy.Type.SOCKS, InetSocketAddress("127.0.0.1", proxyPort))
            ) as HttpURLConnection
            connection.requestMethod = "GET"
            connection.connectTimeout = 1800
            connection.readTimeout = 3500
            connection.instanceFollowRedirects = false
            connection.setRequestProperty("User-Agent", "OnPulse-Android/1.0")
            connection.setRequestProperty("Accept-Encoding", "identity")
            val status = connection.responseCode
            if (status !in 200..299) return DownloadProbeResult(null, "HTTP $status")
            var received = 0L
            val buffer = ByteArray(16 * 1024)
            connection.inputStream.use { input ->
                while (true) {
                    val count = input.read(buffer)
                    if (count < 0) break
                    received += count
                    if (received > 262144L) return DownloadProbeResult(null, "ответ больше лимита 256 КБ")
                }
            }
            val elapsedNanos = System.nanoTime() - started
            if (received <= 0L) DownloadProbeResult(null, "пустой ответ")
            else if (elapsedNanos <= 0L) DownloadProbeResult(null, "некорректное время замера")
            else DownloadProbeResult(received * 8.0 / (elapsedNanos / 1_000_000_000.0) / 1_000_000.0)
        } catch (error: Exception) {
            DownloadProbeResult(null, "${error.javaClass.simpleName}: ${error.message ?: "без описания"}".take(160))
        } finally {
            runCatching { connection?.disconnect() }
        }
    }

    private fun isLocalProxyFailure(message: String): Boolean {
        // A generic "connection reset/refused" can come from the remote
        // destination or an exit node. Do not label it as a local SOCKS fault.
        // The probe listener itself is checked with a SOCKS5 handshake after
        // every server's HTTP checks, so only explicit loopback/SOCKS errors
        // belong in this diagnostic bucket.
        val value = message.lowercase()
        return listOf(
            "127.0.0.1", "localhost", "socks", "local proxy",
            "failed to connect to /127.", "connect to 127."
        ).any(value::contains)
    }


    private fun checkEndpoint(
        serverIndex: Int,
        name: String,
        endpoint: String,
        proxyPort: Int
    ): EndpointResult {
        var connection: HttpURLConnection? = null
        val host = runCatching { URL(endpoint).host }.getOrDefault("unknown")
        val started = System.nanoTime()
        fun elapsedMs(): Long = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - started)
        return try {
            connection = URL(endpoint).openConnection(
                Proxy(Proxy.Type.SOCKS, InetSocketAddress("127.0.0.1", proxyPort))
            ) as HttpURLConnection
            connection.requestMethod = "GET"
            connection.connectTimeout = 1800
            connection.readTimeout = 2200
            connection.instanceFollowRedirects = false
            connection.setRequestProperty("User-Agent", "OnPulse-Android/1.0")
            val status = connection.responseCode
            val elapsed = elapsedMs()
            if (status in 200..399) {
                EndpointResult(serverIndex, name, elapsed, null, attemptMs = elapsed, host = host)
            } else {
                EndpointResult(
                    serverIndex, name, null, "$name: HTTP $status",
                    attemptMs = elapsed, host = host, failureType = "HTTP_STATUS"
                )
            }
        } catch (error: Exception) {
            val elapsed = elapsedMs()
            val root = generateSequence(error as Throwable?) { it.cause }.lastOrNull() ?: error
            val type = if (root !== error) "${error.javaClass.simpleName}/${root.javaClass.simpleName}"
                else error.javaClass.simpleName
            val message = buildString {
                append("$name: ")
                append(type)
                append(": ")
                append(error.message ?: "без описания")
                if (root !== error && !root.message.isNullOrBlank()) {
                    append(" [root: ")
                    append(root.message)
                    append(']')
                }
            }.take(220)
            EndpointResult(
                serverIndex, name, null, message,
                attemptMs = elapsed, host = host, failureType = type
            )
        } finally {
            runCatching { connection?.disconnect() }
        }
    }
}
