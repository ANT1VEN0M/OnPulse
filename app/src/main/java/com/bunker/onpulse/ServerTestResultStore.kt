package com.bunker.onpulse

import android.content.Context
import com.bunker.onpulse.vpn.ServerTestResult
import org.json.JSONObject

/** Persists the latest server scan so results survive an app restart. */
object ServerTestResultStore {
    private const val PREFS = "onpulse_ui"
    private const val KEY = "server_test_results_v1"

    fun save(context: Context, results: Map<String, ServerTestResult>) {
        val root = JSONObject()
        results.forEach { (id, result) ->
            val services = JSONObject()
            result.serviceResults.forEach { (name, ok) -> services.put(name, ok) }
            root.put(
                id,
                JSONObject().apply {
                    put("passed", result.passed)
                    put("averageMs", result.averageMs)
                    put("detail", result.detail)
                    put("serviceResults", services)
                    result.downloadMbps?.let { put("downloadMbps", it) }
                    result.downloadFailure?.let { put("downloadFailure", it) }
                }
            )
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY, root.toString())
            .apply()
    }

    fun load(context: Context, servers: List<ServerConfig>): Map<String, ServerTestResult> {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY, null) ?: return emptyMap()
        val root = runCatching { JSONObject(raw) }.getOrNull() ?: return emptyMap()
        val output = mutableMapOf<String, ServerTestResult>()
        servers.forEach { server ->
            val item = root.optJSONObject(server.id) ?: return@forEach
            val services = mutableMapOf<String, Boolean>()
            item.optJSONObject("serviceResults")?.let { objectValue ->
                val keys = objectValue.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    services[key] = objectValue.optBoolean(key)
                }
            }
            output[server.id] = ServerTestResult(
                server = server,
                passed = item.optBoolean("passed"),
                averageMs = item.optLong("averageMs", Long.MAX_VALUE),
                detail = item.optString("detail"),
                serviceResults = services,
                downloadMbps = if (item.has("downloadMbps") && !item.isNull("downloadMbps")) {
                    item.optDouble("downloadMbps")
                } else {
                    null
                },
                downloadFailure = item.optString("downloadFailure").takeIf { it.isNotBlank() }
            )
        }
        return output
    }
}
