package com.bunker.onpulse.vpn

import android.net.VpnService
import android.util.Log
import com.bunker.onpulse.DiagnosticsLog
import org.json.JSONArray
import org.json.JSONObject
import java.lang.reflect.InvocationHandler
import java.lang.reflect.Proxy
import java.lang.ref.WeakReference
import java.util.concurrent.atomic.AtomicReference

/**
 * Reflection keeps the app source independent from gomobile's generated Java
 * signatures while still calling the official libXray Android bindings.
 */
internal data class ProbeBatchBuild(
    val config: String,
    val validIndices: Set<Int>,
    val errors: Map<Int, String>
)

internal object XrayEngine {
    private const val TAG = "OnPulse-Xray"
    private const val API_VERSION = 3
    private const val DNS_SERVER = "1.1.1.1:53"

    // libXray exposes one process-wide native Xray instance. Every owner must
    // hold this lock for its complete start -> use -> stop transaction.
    internal val lifecycleLock = Any()

    internal inline fun <T> withLifecycleLock(block: () -> T): T =
        synchronized(lifecycleLock, block)

    private val libClass: Class<*> by lazy { Class.forName("libXray.LibXray") }

    // libXray/Xray-core keeps dialer controllers in a process-wide append-only
    // list. Register exactly one proxy and switch its target between VPN sessions.
    // Passing null to RegisterDialerController is NOT an unregister operation.
    private val controllerLock = Any()
    private val activeService = AtomicReference<WeakReference<VpnService>?>(null)
    @Volatile private var socketController: Any? = null

    private fun invoke(method: String, payload: JSONObject = JSONObject()): JSONObject {
        if (method != "getXrayState" && method != "convertShareLinksToXrayJson") {
            DiagnosticsLog.info("XRAY_API", "invoke $method")
        }
        val request = JSONObject()
            .put("apiVersion", API_VERSION)
            .put("method", method)
            .put("payload", payload)
        val raw = try {
            libClass.getMethod("invoke", String::class.java).invoke(null, request.toString()) as? String
                ?: error("libXray вернул пустой ответ")
        } catch (error: Throwable) {
            DiagnosticsLog.error("XRAY_API", "libXray invoke failed: $method", error)
            throw error
        }
        val response = JSONObject(raw)
        if (!response.optBoolean("success")) {
            val reason = response.optString("error").ifBlank { "Ошибка libXray: $method" }
            DiagnosticsLog.error("XRAY_API", "$method returned failure: $reason")
            error(reason)
        }
        return response.optJSONObject("data") ?: JSONObject()
    }

    fun createSocketController(service: VpnService): Any = synchronized(controllerLock) {
        activeService.set(WeakReference(service))

        val controllerType = Class.forName("libXray.DialerController")
        val controller = socketController ?: run {
            val handler = InvocationHandler { proxy, method, args ->
                when (method.name) {
                    "protectFd" -> {
                        val fd = (args?.firstOrNull() as? Number)?.toInt() ?: -1
                        if (fd < 0) {
                            false
                        } else {
                            // The controller is process-global and remains registered after
                            // VpnService teardown. Standalone server probes run with no TUN,
                            // so their sockets must be allowed without calling protect().
                            val currentService = activeService.get()?.get()
                            currentService?.protect(fd) ?: true
                        }
                    }
                    "toString" -> "OnPulseSocketProtection"
                    "hashCode" -> System.identityHashCode(proxy)
                    "equals" -> proxy === args?.firstOrNull()
                    else -> false
                }
            }
            Proxy.newProxyInstance(
                controllerType.classLoader,
                arrayOf(controllerType),
                handler
            ).also {
                // This API appends callbacks globally and has no unregister API.
                // Registering once prevents stale/null callbacks accumulating.
                libClass.getMethod("registerDialerController", controllerType)
                    .invoke(null, it)
                socketController = it
                Log.i(TAG, "Persistent socket controller registered")
            }
        }

        libClass.getMethod("setDNS", controllerType, String::class.java)
            .invoke(null, controller, DNS_SERVER)
        Log.i(TAG, "VPN-aware DNS controller activated")
        controller
    }

    /** True while a VpnService owns the process-wide socket protection controller. */
    fun hasAttachedService(): Boolean = activeService.get()?.get() != null

    private fun detachSocketController(service: VpnService) {
        val current = activeService.get()?.get()
        if (current === service) {
            activeService.set(null)
            Log.i(TAG, "Socket controller detached from VPN service")
        }
    }

    fun buildTunConfig(shareLink: String, tunFd: Int): String {
        require(tunFd >= 0) { "Некорректный TUN descriptor" }
        val converted = invoke(
            "convertShareLinksToXrayJson",
            JSONObject().put("text", shareLink)
        )
        val sourceOutbounds = converted.optJSONArray("outbounds")
            ?: error("libXray не вернул список outbounds")
        require(sourceOutbounds.length() > 0) { "В конфигурации нет рабочих outbound" }

        // Use the same single primary outbound as the successful batch probe.
        // Keeping converter side-outbounds here can leave an unused/malformed
        // outbound in the TUN config and make testXray reject the whole tunnel
        // with "no validation in outbound".
        val primaryOutbound = sourceOutbounds.optJSONObject(0)?.let { JSONObject(it.toString()) }
            ?: error("libXray не вернул основной outbound")
        primaryOutbound.put("tag", "proxy")
        val outbounds = JSONArray().put(primaryOutbound)

        val tunSettings = JSONObject()
            .put("name", "OnPulse")
            .put("mtu", 1500)
        val inbound = JSONObject()
            .put("tag", "tun-in")
            .put("port", 0)
            .put("protocol", "tun")
            .put("settings", tunSettings)

        val routingRule = JSONObject()
            .put("type", "field")
            .put("inboundTag", JSONArray().put("tun-in"))
            .put("outboundTag", "proxy")

        return JSONObject()
            .put("log", JSONObject().put("loglevel", "warning"))
            .put("inbounds", JSONArray().put(inbound))
            .put("outbounds", outbounds)
            .put("routing", JSONObject().put("rules", JSONArray().put(routingRule)))
            .put("env", JSONObject().put("xray.tun.fd", tunFd.toString()))
            .toString()
    }

    /**
     * Build one Xray instance for the whole test batch. Every candidate gets
     * its own local SOCKS port and outbound, so libXray is not restarted
     * between servers (repeated native start/stop was unstable on Android).
     */
    fun buildProbeBatchConfig(shareLinks: List<String>): ProbeBatchBuild {
        require(shareLinks.isNotEmpty()) { "Нет серверов для проверки" }
        require(shareLinks.size <= 40000) { "Слишком много серверов для одной проверки" }
        val inbounds = JSONArray()
        val outbounds = JSONArray()
        val rules = JSONArray()
        val validIndices = linkedSetOf<Int>()
        val errors = linkedMapOf<Int, String>()

        shareLinks.forEachIndexed { index, link ->
            val converted = try {
                invoke(
                    "convertShareLinksToXrayJson",
                    JSONObject().put("text", link)
                )
            } catch (error: Exception) {
                errors[index] = error.message ?: error.javaClass.simpleName
                return@forEachIndexed
            }
            val source = converted.optJSONArray("outbounds")
            val primary = source?.optJSONObject(0)?.let { JSONObject(it.toString()) }
            if (primary == null) {
                errors[index] = "libXray не вернул рабочий outbound"
                return@forEachIndexed
            }
            val outboundTag = "probe-out-$index"
            val inboundTag = "probe-in-$index"
            val port = 20000 + index
            primary.put("tag", outboundTag)
            outbounds.put(primary)
            validIndices.add(index)

            inbounds.put(
                JSONObject()
                    .put("tag", inboundTag)
                    .put("listen", "127.0.0.1")
                    .put("port", port)
                    .put("protocol", "socks")
                    .put("settings", JSONObject().put("auth", "noauth").put("udp", false))
            )
            rules.put(
                JSONObject()
                    .put("type", "field")
                    .put("inboundTag", JSONArray().put(inboundTag))
                    .put("outboundTag", outboundTag)
            )
        }

        val config = JSONObject()
            .put("log", JSONObject().put("loglevel", "error"))
            .put("inbounds", inbounds)
            .put("outbounds", outbounds)
            .put("routing", JSONObject().put("rules", rules))
            .toString()
        return ProbeBatchBuild(config, validIndices, errors)
    }

    fun startProbeBatch(config: String) {
        validate(config)
        start(config)
    }

    fun validate(config: String) {
        invoke("testXray", JSONObject().put("xrayJson", config))
    }

    fun start(config: String) {
        DiagnosticsLog.info("XRAY", "Starting native engine")
        invoke("runXray", JSONObject().put("xrayJson", config))
        repeat(20) {
            if (isRunning()) {
                Log.i(TAG, "Xray started and reports running")
                return
            }
            Thread.sleep(100)
        }
        error("Xray не подтвердил запуск (getXrayState=false)")
    }

    fun isRunning(): Boolean =
        invoke("getXrayState").optBoolean("running", false)

    fun stop() {
        DiagnosticsLog.info("XRAY", "Stop requested")
        runCatching { invoke("stopXray") }
            .onFailure { Log.w(TAG, "Xray stop command warning", it) }

        // stopXray can return before the native process has fully released its
        // listeners. Starting the real VPN immediately after a probe batch
        // otherwise races the old Xray instance and can leave the tunnel down.
        var stopped = false
        for (attempt in 0 until 50) {
            val running = runCatching { isRunning() }.getOrDefault(true)
            if (!running) {
                stopped = true
                break
            }
            Thread.sleep(100)
        }
        check(stopped || runCatching { !isRunning() }.getOrDefault(false)) {
            "Xray не подтвердил остановку за 5 секунд; новый туннель не запускался"
        }

        runCatching { libClass.getMethod("resetDNS").invoke(null) }
            .onFailure { Log.w(TAG, "DNS reset warning", it) }
        // Do not call registerDialerController(null): upstream appends a closure
        // that dereferences the null interface and cannot remove prior callbacks.
        // Keep the one registered proxy alive, but detach the finished service.
        // A later VPN session reuses the same proxy and updates its weak target.
        // The active service is detached by the caller through detachService().
        DiagnosticsLog.info("XRAY", "Xray stopped and native state confirmed")
        Log.i(TAG, "Xray stopped and native state confirmed")
    }

    fun detachService(service: VpnService) {
        detachSocketController(service)
    }
}
