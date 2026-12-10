package com.bunker.onpulse

import android.net.Uri
import android.util.Base64
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

data class ServerConfig(
    val id: String,
    val name: String,
    val protocol: String,
    val address: String,
    val port: Int,
    val raw: String,
    val subscriptionId: String? = null,
    val subscriptionName: String? = null
)

object ServerConfigParser {
    private fun stableId(raw: String): String = UUID.nameUUIDFromBytes(raw.toByteArray(Charsets.UTF_8)).toString()

    fun parse(text: String): List<ServerConfig> {
        val result = mutableListOf<ServerConfig>()
        val seen = mutableSetOf<String>()
        fun add(config: ServerConfig) {
            if (config.raw.isNotBlank() && seen.add(config.raw)) result.add(config)
        }
        fun parseLine(source: String, depth: Int = 0) {
            val line = source.trim().removePrefix("\uFEFF")
            if (line.isBlank() || line.startsWith("#") || line.startsWith("//")) return
            if (depth > 2) return
            when {
                line.startsWith("vmess://", true) -> {
                    val payload = line.substringAfter("://")
                    val jsonText = decodeBase64(payload) ?: return
                    runCatching {
                        val json = JSONObject(jsonText)
                        val host = json.optString("add")
                        val port = json.optString("port").toIntOrNull() ?: 0
                        if (host.isNotBlank() && port in 1..65535) {
                            add(ServerConfig(stableId(line),
                                json.optString("ps").ifBlank { "$host:$port" }, "VMess", host, port, line))
                        }
                    }
                }
                line.startsWith("vless://", true) || line.startsWith("trojan://", true) ||
                line.startsWith("ss://", true) || line.startsWith("hysteria2://", true) ||
                line.startsWith("hy2://", true) -> parseUri(line)?.let(::add)
                else -> {
                    val decoded = decodeBase64(line)
                    if (decoded != null && decoded != line && (decoded.contains("://") || decoded.contains("\n"))) {
                        decoded.lineSequence().forEach { parseLine(it, depth + 1) }
                    }
                }
            }
        }
        text.lineSequence().forEach { parseLine(it) }
        return result
    }

    private fun parseUri(raw: String): ServerConfig? = runCatching {
        val uri = Uri.parse(raw)
        val scheme = uri.scheme?.lowercase() ?: return null
        val protocol = when (scheme) {
            "vless" -> "VLESS"
            "trojan" -> "Trojan"
            "ss" -> "Shadowsocks"
            "hysteria2", "hy2" -> "Hysteria2"
            else -> return null
        }
        var host = uri.host.orEmpty()
        var port = uri.port
        if ((scheme == "hysteria2" || scheme == "hy2") && port < 1) port = 443
        if (scheme == "ss" && (host.isBlank() || port < 1)) {
            val decoded = decodeBase64(uri.encodedSchemeSpecificPart.substringBefore('#'))
            val legacy = decoded?.substringAfterLast('@')
            if (legacy != null) {
                host = legacy.substringBefore(':')
                port = legacy.substringAfter(':').toIntOrNull() ?: 0
            }
        }
        if (host.isBlank() || port !in 1..65535) return null
        val name = uri.fragment?.let { Uri.decode(it) }.orEmpty().ifBlank { "$protocol — $host" }
        ServerConfig(stableId(raw), name, protocol, host, port, raw)
    }.getOrNull()

    private fun decodeBase64(value: String): String? {
        val cleaned = value.trim().replace('-', '+').replace('_', '/')
            .replace("\n", "").replace("\r", "")
        if (cleaned.isBlank()) return null
        val padded = cleaned + "=".repeat((4 - cleaned.length % 4) % 4)
        return runCatching { String(Base64.decode(padded, Base64.DEFAULT), Charsets.UTF_8) }.getOrNull()
    }
}

object ServerConfigStore {
    private const val KEY = "imported_servers"

    fun load(preferences: android.content.SharedPreferences): List<ServerConfig> =
        runCatching {
            val array = JSONArray(preferences.getString(KEY, "[]"))
            (0 until array.length()).mapNotNull { index ->
                val item = array.optJSONObject(index) ?: return@mapNotNull null
                ServerConfig(
                    item.optString("id"), item.optString("name"), item.optString("protocol"),
                    item.optString("address"), item.optInt("port"), item.optString("raw"),
                    item.optString("subscription_id").takeIf { it.isNotBlank() },
                    item.optString("subscription_name").takeIf { it.isNotBlank() }
                )
            }
        }.getOrDefault(emptyList())

    fun save(preferences: android.content.SharedPreferences, servers: List<ServerConfig>) {
        val array = JSONArray()
        servers.forEach { server ->
            array.put(JSONObject().apply {
                put("id", server.id); put("name", server.name); put("protocol", server.protocol)
                put("address", server.address); put("port", server.port); put("raw", server.raw)
                put("subscription_id", server.subscriptionId.orEmpty())
                put("subscription_name", server.subscriptionName.orEmpty())
            })
        }
        preferences.edit().putString(KEY, array.toString()).apply()
    }
}
