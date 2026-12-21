package com.bunker.onpulse

import android.content.SharedPreferences
import org.json.JSONObject

internal const val BUNKER_MIX_URL = "https://hub.mos.ru/akelladejavu/bunker-premium/-/raw/main/pass_b64.txt"
internal const val LEGACY_BUNKER_MIX_URL = "https://hub.mos.ru/akelladejavu/bunker/-/raw/main/BLWL_MIX.txt"

internal fun migrateBunkerMixUrl(url: String): String =
    if (url == LEGACY_BUNKER_MIX_URL) BUNKER_MIX_URL else url

internal fun isBunkerMixUrl(url: String): Boolean =
    url == BUNKER_MIX_URL || url == LEGACY_BUNKER_MIX_URL ||
        url.contains("hub.mos.ru/akelladejavu/bunker-premium") ||
        url.contains("hub.mos.ru/akelladejavu/bunker/")

/**
 * Migrates the old MosHub Bunker subscription URL in saved subscriptions, servers and
 * per-subscription metadata so existing installs keep their settings after the update.
 */
internal fun migrateBunkerMixPrefs(prefs: SharedPreferences) {
    val rawUrls = prefs.getStringSet("subscription_urls", emptySet()).orEmpty()
    val rawDisabled = prefs.getStringSet("disabled_subscription_urls", emptySet()).orEmpty()
    val servers = ServerConfigStore.load(prefs)
    val updatedJson = runCatching {
        JSONObject(prefs.getString("subscription_updated_at", "{}") ?: "{}")
    }.getOrNull()
    val overridesJson = runCatching {
        JSONObject(prefs.getString("subscription_name_overrides", "{}") ?: "{}")
    }.getOrNull()

    val updatedHasLegacy = updatedJson?.has(LEGACY_BUNKER_MIX_URL) == true
    val overridesHasLegacy = overridesJson?.has(LEGACY_BUNKER_MIX_URL) == true
    val needsMigration = rawUrls.contains(LEGACY_BUNKER_MIX_URL) ||
        rawDisabled.contains(LEGACY_BUNKER_MIX_URL) ||
        servers.any { it.subscriptionId == LEGACY_BUNKER_MIX_URL } ||
        updatedHasLegacy ||
        overridesHasLegacy
    if (!needsMigration) return

    val editor = prefs.edit()
    if (rawUrls.contains(LEGACY_BUNKER_MIX_URL)) {
        editor.putStringSet("subscription_urls", rawUrls.map(::migrateBunkerMixUrl).distinct().toSet())
    }
    if (rawDisabled.contains(LEGACY_BUNKER_MIX_URL)) {
        editor.putStringSet("disabled_subscription_urls", rawDisabled.map(::migrateBunkerMixUrl).distinct().toSet())
    }
    if (servers.any { it.subscriptionId == LEGACY_BUNKER_MIX_URL }) {
        ServerConfigStore.save(
            prefs,
            servers.map { server ->
                if (server.subscriptionId == LEGACY_BUNKER_MIX_URL) {
                    server.copy(subscriptionId = BUNKER_MIX_URL)
                } else {
                    server
                }
            }
        )
    }
    if (updatedHasLegacy && updatedJson != null) {
        val oldValue = updatedJson.optLong(LEGACY_BUNKER_MIX_URL, 0L)
        updatedJson.remove(LEGACY_BUNKER_MIX_URL)
        val mergedValue = maxOf(oldValue, updatedJson.optLong(BUNKER_MIX_URL, 0L))
        if (mergedValue > 0L) updatedJson.put(BUNKER_MIX_URL, mergedValue)
        editor.putString("subscription_updated_at", updatedJson.toString())
    }
    if (overridesHasLegacy && overridesJson != null) {
        val oldValue = overridesJson.optString(LEGACY_BUNKER_MIX_URL)
        overridesJson.remove(LEGACY_BUNKER_MIX_URL)
        if (overridesJson.optString(BUNKER_MIX_URL).isBlank() && oldValue.isNotBlank()) {
            overridesJson.put(BUNKER_MIX_URL, oldValue)
        }
        editor.putString("subscription_name_overrides", overridesJson.toString())
    }
    editor.apply()
}
