package com.bunker.onpulse.vpn

import android.net.VpnService
import android.util.Log
import org.json.JSONArray
import org.json.JSONObject
import java.lang.reflect.InvocationHandler
import java.lang.reflect.Proxy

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

    private val libClass: Class<*> by lazy { Class.forName("libXray.LibXray") }

    private fun invoke(method: String, payload: JSONObject = JSONObject()): JSONObject {
        val request = JSONObject()
            .put("apiVersion", API_VERSION)
            .put("method", method)
            .put("payload", payload)
        val raw = libClass.getMethod("invoke", String::class.java)
            .invoke(null, request.toString()) as? String
            ?: error("libXray вернул пустой ответ")
        val response = JSONObject(raw)
        if (!response.optBoolean("success")) {
            error(response.optString("error").ifBlank { "Ошибка libXray: $method" })
        }
        return response.optJSONObject("data") ?: JSONObject()
    }

    fun createSocketController(service: VpnService): Any {
        val controllerType = Class.forName("libXray.DialerController")
        val handler = InvocationHandler { proxy, method, args ->
            when (method.name) {
                "protectFd" -> {
                    val fd = (args?.firstOrNull() as? Number)?.toInt() ?: -1
                    fd >= 0 && service.protect(fd)
                }
                "toString" -> "OnPulseSocketProtection"
                "hashCode" -> System.identityHashCode(proxy)
                "equals" -> proxy === args?.firstOrNull()
                else -> false
            }
        }
        val controller = Proxy.newProxyInstance(
            controllerType.classLoader,
            arrayOf(controllerType),
            handler
        )
        libClass.getMethod("registerDialerController", controllerType)
            .invoke(null, controller)
        libClass.getMethod("setDNS", controllerType, String::class.java)
            .invoke(null, controller, DNS_SERVER)
        return controller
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

        val outbounds = JSONArray()
        for (index in 0 until sourceOutbounds.length()) {
            val outbound = sourceOutbounds.optJSONObject(index) ?: continue
            if (index == 0) outbound.put("tag", "proxy")
            outbounds.put(outbound)
        }
        require(outbounds.length() > 0) { "Не удалось подготовить outbound" }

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
        runCatching { invoke("stopXray") }
            .onFailure { Log.w(TAG, "Xray stop warning", it) }
        runCatching { libClass.getMethod("resetDNS").invoke(null) }
        runCatching {
            val controllerType = Class.forName("libXray.DialerController")
            libClass.getMethod("registerDialerController", controllerType).invoke(null, null)
        }
        Log.i(TAG, "Xray stopped")
    }
}
