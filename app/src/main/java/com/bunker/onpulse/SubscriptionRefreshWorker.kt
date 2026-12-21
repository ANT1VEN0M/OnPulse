package com.bunker.onpulse

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.Worker
import androidx.work.WorkerParameters
import org.json.JSONObject
import com.bunker.onpulse.vpn.VpnStatus
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.TimeUnit

object SubscriptionRefreshScheduler {
    private const val WORK_NAME = "onpulse_subscription_refresh"

    fun configure(context: Context, hours: Int, replaceExisting: Boolean = false) {
        val manager = WorkManager.getInstance(context.applicationContext)
        if (hours <= 0) {
            manager.cancelUniqueWork(WORK_NAME)
            return
        }
        val interval = hours.coerceIn(6, 24)
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .setRequiresBatteryNotLow(true)
            .build()
        val request = PeriodicWorkRequestBuilder<SubscriptionRefreshWorker>(
            interval.toLong(), TimeUnit.HOURS
        ).setConstraints(constraints).build()
        val policy = if (replaceExisting) ExistingPeriodicWorkPolicy.UPDATE else ExistingPeriodicWorkPolicy.KEEP
        manager.enqueueUniquePeriodicWork(WORK_NAME, policy, request)
    }
}

/**
 * Refreshes subscription feeds without starting Xray or the server checker.
 * Existing nodes are replaced only after a feed downloads and parses successfully.
 */
class SubscriptionRefreshWorker(
    appContext: Context,
    params: WorkerParameters
) : Worker(appContext, params) {

    override fun doWork(): Result {
        val prefs = applicationContext.getSharedPreferences("onpulse_ui", Context.MODE_PRIVATE)
        migrateBunkerMixPrefs(prefs)

        // The app already refreshes feeds on launch. Avoid competing with a user
        // session or touching saved nodes while the VPN tunnel is active.
        if (isAppForeground() || isSystemVpnActive() ||
            runCatching { VpnStatus.connected.value || VpnStatus.engineBusy.value }.getOrDefault(true)
        ) {
            return Result.success()
        }

        val urls = prefs.getStringSet("subscription_urls", emptySet()).orEmpty()
            .filterNot { it in prefs.getStringSet("disabled_subscription_urls", emptySet()).orEmpty() }
        if (urls.isEmpty()) return Result.success()

        val oldServers = ServerConfigStore.load(prefs)
        val overrides = runCatching {
            val json = JSONObject(prefs.getString("subscription_name_overrides", "{}") ?: "{}")
            json.keys().asSequence().associateWith { json.optString(it) }.filterValues { it.isNotBlank() }
        }.getOrDefault(emptyMap())
        val serverNameOverrides = runCatching {
            val json = JSONObject(prefs.getString("server_name_overrides", "{}") ?: "{}")
            json.keys().asSequence().associateWith { json.optString(it) }.filterValues { it.isNotBlank() }
        }.getOrDefault(emptyMap())

        val refreshedByUrl = linkedMapOf<String, List<ServerConfig>>()
        val timestamps = runCatching {
            val json = JSONObject(prefs.getString("subscription_updated_at", "{}") ?: "{}")
            json.keys().asSequence().associateWith { json.optLong(it, 0L) }.filterValues { it > 0L }
        }.getOrDefault(emptyMap()).toMutableMap()

        urls.forEach { url ->
            if (isStopped) return Result.success()
            try {
                val connection = (URL(url).openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 8000
                    readTimeout = 12000
                    instanceFollowRedirects = true
                    setRequestProperty("User-Agent", "OnPulse-Android/1.0")
                    setRequestProperty("Cache-Control", "no-cache")
                }
                val body = try {
                    check(connection.responseCode in 200..299) { "HTTP ${connection.responseCode}" }
                    val output = java.io.ByteArrayOutputStream()
                    val buffer = ByteArray(8192)
                    var total = 0
                    connection.inputStream.use { input ->
                        while (true) {
                            val count = input.read(buffer)
                            if (count < 0) break
                            total += count
                            check(total <= 5 * 1024 * 1024) { "Feed exceeds 5 MB" }
                            output.write(buffer, 0, count)
                        }
                    }
                    String(output.toByteArray(), Charsets.UTF_8)
                } finally {
                    connection.disconnect()
                }

                val oldName = oldServers.firstOrNull { it.subscriptionId == url }?.subscriptionName
                val name = overrides[url] ?: oldName
                    ?: if (isBunkerMixUrl(url)) "🔀 Бункер MIX"
                    else runCatching { URL(url).host }.getOrDefault("Подписка")
                val parsed = ServerConfigParser.parse(body)
                if (parsed.isNotEmpty()) {
                    refreshedByUrl[url] = parsed.map {
                        it.copy(
                            subscriptionId = url,
                            subscriptionName = name,
                            name = serverNameOverrides[it.id] ?: it.name
                        )
                    }
                    timestamps[url] = System.currentTimeMillis()
                }
            } catch (_: Exception) {
                // Keep the last known-good feed and retry on the next interval.
            }
        }

        // The user may open the app, start VPN, or edit subscriptions while feeds
        // are downloading. Re-check immediately before committing background results.
        if (isStopped || isAppForeground() || isSystemVpnActive() ||
            runCatching { VpnStatus.connected.value || VpnStatus.engineBusy.value }.getOrDefault(true)
        ) {
            return Result.success()
        }

        val currentUrls = prefs.getStringSet("subscription_urls", emptySet()).orEmpty()
        val currentDisabled = prefs.getStringSet("disabled_subscription_urls", emptySet()).orEmpty()
        val safeRefreshedByUrl = refreshedByUrl.filterKeys { it in currentUrls && it !in currentDisabled }

        if (safeRefreshedByUrl.isNotEmpty()) {
            // Merge into the latest saved list, not the snapshot from before network
            // requests. This preserves local edits made while the worker was running.
            val latestServers = ServerConfigStore.load(prefs)
            val latestServerNameOverrides = runCatching {
                val json = JSONObject(prefs.getString("server_name_overrides", "{}") ?: "{}")
                json.keys().asSequence().associateWith { json.optString(it) }.filterValues { it.isNotBlank() }
            }.getOrDefault(emptyMap())
            val latestSubscriptionNameOverrides = runCatching {
                val json = JSONObject(prefs.getString("subscription_name_overrides", "{}") ?: "{}")
                json.keys().asSequence().associateWith { json.optString(it) }.filterValues { it.isNotBlank() }
            }.getOrDefault(emptyMap())
            val refreshed = safeRefreshedByUrl.values.flatten().map { server ->
                server.copy(
                    name = latestServerNameOverrides[server.id] ?: server.name,
                    subscriptionName = server.subscriptionId?.let { latestSubscriptionNameOverrides[it] } ?: server.subscriptionName
                )
            }
            val kept = latestServers.filterNot { it.subscriptionId in safeRefreshedByUrl.keys }
            ServerConfigStore.save(prefs, (refreshed + kept).distinctBy { it.raw })

            val latestTimestamps = runCatching {
                val json = JSONObject(prefs.getString("subscription_updated_at", "{}") ?: "{}")
                json.keys().asSequence().associateWith { json.optLong(it, 0L) }.toMutableMap()
            }.getOrDefault(mutableMapOf())
            safeRefreshedByUrl.keys.forEach { url ->
                latestTimestamps[url] = maxOf(latestTimestamps[url] ?: 0L, timestamps[url] ?: 0L)
            }
            prefs.edit().putString("subscription_updated_at", JSONObject(latestTimestamps as Map<*, *>).toString()).apply()
        }
        return Result.success()
    }

    /**
     * VpnStatus is process-local and may still be false after Android recreates
     * the app process while the system VPN service remains active. Inspect all
     * Android networks so split-tunnel exclusions or a recreated process cannot
     * hide a live tunnel or let a refresh replace its saved server list.
     */
    private fun isSystemVpnActive(): Boolean = runCatching {
        val manager = applicationContext.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val networks = manager.allNetworks
        if (networks.isEmpty()) return@runCatching false
        networks.any { network ->
            val capabilities = manager.getNetworkCapabilities(network) ?: return@any true
            capabilities.hasTransport(NetworkCapabilities.TRANSPORT_VPN)
        }
    }.getOrDefault(true)

    private fun isAppForeground(): Boolean {
        val manager = applicationContext.getSystemService(Context.ACTIVITY_SERVICE) as android.app.ActivityManager
        return manager.runningAppProcesses.orEmpty().any {
            it.processName == applicationContext.packageName &&
                it.importance == android.app.ActivityManager.RunningAppProcessInfo.IMPORTANCE_FOREGROUND
        }
    }
}
