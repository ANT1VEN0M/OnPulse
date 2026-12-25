package com.bunker.onpulse

import android.app.Activity
import android.graphics.BitmapFactory
import android.app.ActivityManager
import android.app.ApplicationExitInfo
import android.content.ClipData
import android.content.ClipboardManager
import android.net.VpnService
import android.net.TrafficStats
import android.net.Uri
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.Process
import android.os.Build
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import com.bunker.onpulse.SubscriptionRefreshScheduler
import com.bunker.onpulse.vpn.OnPulseVpnService
import com.bunker.onpulse.vpn.VpnStatus
import com.bunker.onpulse.vpn.ServerTester
import com.bunker.onpulse.vpn.XrayEngine
import com.bunker.onpulse.vpn.ServerTestResult
import com.bunker.onpulse.vpn.ServiceCheckTarget
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.layout.ContentScale
import java.net.HttpURLConnection
import java.net.URL

private fun formatTrafficBytes(bytes: Long): String {
    if (bytes < 1024) return "$bytes B"
    val units = listOf("KB", "MB", "GB", "TB")
    var value = bytes.toDouble()
    var index = -1
    do { value /= 1024.0; index++ } while (value >= 1024.0 && index < units.lastIndex)
    return String.format(java.util.Locale.US, "%.1f %s", value, units[index])
}

private data class SplitTunnelApp(val packageName: String, val label: String)
private data class CommunitySubscription(val category: String, val name: String, val url: String, val author: String)

private val communitySubscriptionCatalog = listOf(
    CommunitySubscription("Мои VPN-подписки", "Кошка жена VPN", "https://cat-wife.halyavusvpnus.workers.dev/", "Публикатор: @halyava_vpnz; автор сервиса не указан"),
    CommunitySubscription("Мои VPN-подписки", "Халява VPN · Aeryx", "https://halyavavpnz.aeryxvpn.workers.dev", "AeryxVPN · @AeryxVPN"),
    CommunitySubscription("Долго работающие", "PizdukVPN", "https://pizdukmod.github.io/PizdukVPN.Web/", "PizdukVPN · @pizmod"),
    CommunitySubscription("Долго работающие", "HiddifyCode · allhiddifyvpn", "https://github.com/Remiuc0ff/vpn-hiddifycode/raw/refs/heads/main/allhiddifyvpn", "Remiuc0ff"),
    CommunitySubscription("Долго работающие", "HavenVPN", "https://raw.githubusercontent.com/s0ulcoil/HavenVPN/refs/heads/main/Haven", "s0ulcoil"),
    CommunitySubscription("Долго работающие", "AeryxVPN", "https://pozor.bond/sub/aeryxvpn", "AeryxVPN"),
    CommunitySubscription("Долго работающие", "HiddifyCode · sigridforum", "https://github.com/Remiuc0ff/vpn-hiddifycode/raw/refs/heads/main/sigridforum", "Remiuc0ff"),
    CommunitySubscription("Долго работающие", "Libre Configs · minis", "https://raw.githubusercontent.com/Fakeonomics/libre-configs/gh-pages/special/minis", "Fakeonomics"),
    CommunitySubscription("Долго работающие", "RKP · bl", "https://hub.mos.ru/rkp/sub-roskompozor/raw/main/bl", "RKP / sub-roskompozor"),
    CommunitySubscription("Долго работающие", "HappCluchi VPN", "https://freevpn.happcluchi.workers.dev", "HappCluchi (по домену; авторство не подтверждено)"),
    CommunitySubscription("Долго работающие", "RKP · wl", "https://hub.mos.ru/rkp/sub-roskompozor/raw/main/wl", "RKP / sub-roskompozor"),
    CommunitySubscription("Долго работающие", "Vsem", "https://clck.ru/3VbV3Z#Vsem", "Vsem (короткая ссылка; первоисточник не подтверждён)"),
    CommunitySubscription("Долго работающие", "VlessForU · working configs", "https://sub.vlessfo.ru/vlessforu/working_configs.txt", "VlessForU"),
    CommunitySubscription("Долго работающие", "Gidroksi · black-list", "https://gidroksi.fun/black-list", "Gidroksi"),
    CommunitySubscription("Долго работающие", "Gidroksi · free", "https://gidroksi.fun/free", "Gidroksi"),
    CommunitySubscription("Долго работающие", "SafeVPN", "https://sub.safecdn.eu.cc/sub", "SafeVPN"),
    CommunitySubscription("Долго работающие", "VPN · короткая ссылка clck.ly", "https://clck.ly/3WnEfT", "Автор не указан; короткая ссылка"),
    CommunitySubscription("Долго работающие", "OWPN Key", "https://owpn-key.duckdns.org/sub/6d55ba5cefd846d19b3b5f94d59a2f3b1eb2e02110da427b", "Автор не указан")
)

data class PulseTheme(
    val name: String,
    val background: Color,
    val surface: Color,
    val accent: Color,
    val accentSoft: Color,
    val text: Color,
    val muted: Color
)

private fun colorFromHex(value: String, fallback: Color): Color =
    runCatching { Color(android.graphics.Color.parseColor(value.trim())) }.getOrDefault(fallback)

private fun colorToHex(color: Color): String = "#%06X".format(java.util.Locale.US, color.toArgb() and 0xFFFFFF)

// Keeps labels readable even when the user chooses a very light accent such as white or yellow.
private fun accentContentColor(color: Color): Color {
    val brightness = (color.red * 299f + color.green * 587f + color.blue * 114f) / 1000f
    return if (brightness >= 0.62f) Color(0xFF101216) else Color(0xFFF8F9FA)
}

private val themes = listOf(
    PulseTheme("SIGNAL RED", Color(0xFF08090B), Color(0xFF17191D), Color(0xFFE0444E), Color(0xFF5B171D), Color(0xFFF4F4F5), Color(0xFF9A9DA4)),
    PulseTheme("ICE", Color(0xFF071016), Color(0xFF14232C), Color(0xFF62C8E8), Color(0xFF16485A), Color(0xFFF0F7FA), Color(0xFF91A8B2)),
    PulseTheme("STEALTH", Color(0xFF090B0A), Color(0xFF191D1A), Color(0xFF8BAA91), Color(0xFF34483A), Color(0xFFF0F3F0), Color(0xFF9BA69D)),
    PulseTheme("AMBER", Color(0xFF100D08), Color(0xFF211A11), Color(0xFFE4A64B), Color(0xFF604018), Color(0xFFFFF7EA), Color(0xFFB2A18A))
)


private data class TombstoneField(val number: Int, val wireType: Int, val bytes: ByteArray? = null, val value: Long = 0L)

/** ApplicationExitInfo returns a binary protobuf tombstone, not UTF-8 text. */
private fun decodeNativeTombstone(data: ByteArray): String {
    fun readVarint(bytes: ByteArray, start: Int): Pair<Long, Int> {
        var result = 0L
        var shift = 0
        var pos = start
        while (pos < bytes.size && shift < 64) {
            val b = bytes[pos++].toInt() and 0xff
            result = result or ((b and 0x7f).toLong() shl shift)
            if (b and 0x80 == 0) return result to pos
            shift += 7
        }
        throw IllegalArgumentException("Invalid protobuf varint")
    }

    fun parse(bytes: ByteArray): List<TombstoneField> {
        val result = mutableListOf<TombstoneField>()
        var pos = 0
        while (pos < bytes.size) {
            val (tag, nextTag) = readVarint(bytes, pos)
            pos = nextTag
            val number = (tag ushr 3).toInt()
            val wire = (tag and 7).toInt()
            if (number == 0) break
            when (wire) {
                0 -> {
                    val (value, next) = readVarint(bytes, pos)
                    result += TombstoneField(number, wire, value = value)
                    pos = next
                }
                1 -> {
                    if (pos + 8 > bytes.size) break
                    result += TombstoneField(number, wire, bytes.copyOfRange(pos, pos + 8))
                    pos += 8
                }
                2 -> {
                    val (length, next) = readVarint(bytes, pos)
                    pos = next
                    if (length < 0 || length > bytes.size - pos) break
                    val end = pos + length.toInt()
                    result += TombstoneField(number, wire, bytes.copyOfRange(pos, end))
                    pos = end
                }
                5 -> {
                    if (pos + 4 > bytes.size) break
                    result += TombstoneField(number, wire, bytes.copyOfRange(pos, pos + 4))
                    pos += 4
                }
                else -> break
            }
        }
        return result
    }

    fun asText(field: TombstoneField?): String =
        field?.bytes?.toString(Charsets.UTF_8)?.replace("\u0000", "")?.trim().orEmpty()
    fun child(field: TombstoneField): List<TombstoneField> = field.bytes?.let(::parse).orEmpty()

    val root = parse(data)
    val out = StringBuilder()
    root.firstOrNull { it.number == 2 }?.let { out.append("Build: ").append(asText(it)).append('\n') }
    root.firstOrNull { it.number == 4 }?.let { out.append("Crash time: ").append(asText(it)).append('\n') }
    root.firstOrNull { it.number == 5 }?.let { out.append("PID: ").append(it.value).append('\n') }
    root.firstOrNull { it.number == 6 }?.let { out.append("TID: ").append(it.value).append('\n') }
    root.firstOrNull { it.number == 10 }?.let { signal ->
        val s = child(signal)
        out.append("Signal: ").append(s.firstOrNull { it.number == 2 }?.let(::asText).orEmpty())
            .append(" / ").append(s.firstOrNull { it.number == 4 }?.let(::asText).orEmpty()).append('\n')
    }
    root.firstOrNull { it.number == 14 }?.let { out.append("Abort message: ").append(asText(it)).append('\n') }
    // Android 17 adds CrashDetail field 21; this often carries the native
    // runtime's explanation when abort_message is empty.
    root.filter { it.number == 21 }.forEach { detail ->
        val fields = child(detail)
        val name = fields.firstOrNull { it.number == 1 }?.let(::asText).orEmpty()
        val value = fields.firstOrNull { it.number == 2 }?.let(::asText).orEmpty()
        if (name.isNotBlank() || value.isNotBlank()) {
            out.append("Extra crash detail: ").append(name.ifBlank { "unnamed" })
                .append(": ").append(value).append('\n')
        }
    }
    root.filter { it.number == 15 }.forEach { cause ->
        child(cause).firstOrNull { it.number == 1 }?.let { out.append("Cause: ").append(asText(it)).append('\n') }
    }
    val crashingTid = root.firstOrNull { it.number == 6 }?.value
    root.filter { it.number == 16 }.forEach { entry ->
        val map = child(entry)
        val threadId = map.firstOrNull { it.number == 1 }?.value
        val thread = map.firstOrNull { it.number == 2 } ?: return@forEach
        val tf = child(thread)
        val isCrashThread = threadId == crashingTid
        val name = tf.firstOrNull { it.number == 2 }?.let(::asText).orEmpty()
        out.append("Thread ").append(threadId ?: "?")
            .append(if (isCrashThread) " [CRASH THREAD]" else "")
            .append(": ").append(name.ifBlank { "unnamed" }).append('\n')
        if (isCrashThread) {
            tf.filter { it.number == 3 }.forEach { register ->
                val rf = child(register)
                val registerName = rf.firstOrNull { it.number == 1 }?.let(::asText).orEmpty()
                val registerValue = rf.firstOrNull { it.number == 2 }?.value
                if (registerName.isNotBlank() && registerValue != null) {
                    out.append("  register ").append(registerName).append("=0x")
                        .append(registerValue.toULong().toString(16)).append('\n')
                }
            }
            tf.filter { it.number == 7 || it.number == 9 }.forEach { note ->
                val label = if (note.number == 7) "Backtrace note" else "Unreadable ELF"
                out.append("  ").append(label).append(": ").append(asText(note)).append('\n')
            }
        }
        tf.filter { it.number == 4 }.forEach { frame ->
            val ff = child(frame)
            val fn = ff.firstOrNull { it.number == 4 }?.let(::asText).orEmpty()
            val file = ff.firstOrNull { it.number == 6 }?.let(::asText).orEmpty()
            val pc = ff.firstOrNull { it.number == 2 }?.value
            val offset = ff.firstOrNull { it.number == 5 }?.value
            if (fn.isNotBlank() || file.isNotBlank() || pc != null) {
                out.append("  at ").append(fn.ifBlank { "<unknown>" })
                if (file.isNotBlank()) out.append(" (").append(file).append(')')
                if (pc != null) out.append(" pc=0x").append(pc.toULong().toString(16))
                if (offset != null) out.append("+0x").append(offset.toULong().toString(16))
                out.append('\n')
            }
        }
    }
    // Print executable mappings so PCs from stripped native frames can be
    // associated with the actual packaged shared object.
    root.filter { it.number == 17 }.forEach { mapping ->
        val mf = child(mapping)
        val executable = mf.firstOrNull { it.number == 6 }?.value == 1L
        val name = mf.firstOrNull { it.number == 7 }?.let(::asText).orEmpty()
        if (executable && name.isNotBlank()) {
            val begin = mf.firstOrNull { it.number == 1 }?.value
            val end = mf.firstOrNull { it.number == 2 }?.value
            val buildId = mf.firstOrNull { it.number == 8 }?.let(::asText).orEmpty()
            out.append("Executable mapping: ").append(name)
            if (begin != null && end != null) out.append(" 0x")
                .append(begin.toULong().toString(16)).append("-0x").append(end.toULong().toString(16))
            if (buildId.isNotBlank()) out.append(" build_id=").append(buildId)
            out.append('\n')
        }
    }
    root.filter { it.number == 18 }.forEach { buffer ->
        val bf = child(buffer)
        val name = bf.firstOrNull { it.number == 1 }?.let(::asText).orEmpty()
        bf.filter { it.number == 2 }.forEach { log ->
            val lf = child(log)
            val tag = lf.firstOrNull { it.number == 5 }?.let(::asText).orEmpty()
            val message = lf.firstOrNull { it.number == 6 }?.let(::asText).orEmpty()
            if (message.isNotBlank()) out.append("Log[").append(name).append('/').append(tag)
                .append("]: ").append(message).append('\n')
        }
    }
    return out.toString().ifBlank { "Tombstone получен (${data.size} байт), структура не распознана." }
}

class MainActivity : ComponentActivity() {
    private var permissionGranted by mutableStateOf(false)
    private var message by mutableStateOf("VPN-движок ещё не подключён")
    private var importedServers by mutableStateOf<List<ServerConfig>>(emptyList())
    private var selectedServerId by mutableStateOf<String?>(null)
    private var autoMode by mutableStateOf(true)
    private var trafficRxText by mutableStateOf("0 B")
    private var trafficTxText by mutableStateOf("0 B")
    private var trafficRxBase = -1L
    private var trafficTxBase = -1L
    private val trafficHandler = Handler(Looper.getMainLooper())
    private var trafficTickerActive = false
    private val trafficTicker = object : Runnable {
        override fun run() {
            val rx = TrafficStats.getUidRxBytes(Process.myUid())
            val tx = TrafficStats.getUidTxBytes(Process.myUid())
            if (VpnStatus.connected.value && rx >= 0 && tx >= 0) {
                if (trafficRxBase < 0 || trafficTxBase < 0) { trafficRxBase = rx; trafficTxBase = tx }
                trafficRxText = formatTrafficBytes((rx - trafficRxBase).coerceAtLeast(0))
                trafficTxText = formatTrafficBytes((tx - trafficTxBase).coerceAtLeast(0))
            } else if (!VpnStatus.connected.value) {
                trafficRxBase = -1L; trafficTxBase = -1L
                trafficRxText = "0 B"; trafficTxText = "0 B"
            }
            if (trafficTickerActive) trafficHandler.postDelayed(this, 3000)
        }
    }
    private var pendingConfig: String? = null
    private var pendingDiagnosticsExport: String? = null
    @Volatile private var isTestingServers = false
    @Volatile private var isRecoveringProbeEngine = false
    private var importMessage by mutableStateOf<String?>(null)
    private var testResults by mutableStateOf<Map<String, ServerTestResult>>(emptyMap())
    private var serviceTargets by mutableStateOf(ServiceCheckTarget.defaults)
    private var speedFilterEnabled by mutableStateOf(false)
    private var minimumDownloadMbps by mutableStateOf(3.0)
    private var splitTunnelMode by mutableStateOf("all")
    private var splitTunnelPackages by mutableStateOf<Set<String>>(emptySet())
    private var installedLauncherApps by mutableStateOf<List<SplitTunnelApp>>(emptyList())
    private var probeUrl by mutableStateOf("https://www.gstatic.com/generate_204")
    private var customAccentHex by mutableStateOf("#E0444E")
    private var wallpaperUri by mutableStateOf<Uri?>(null)
    private var subscriptionUrls by mutableStateOf<List<String>>(emptyList())
    private var subscriptionUpdatedAt by mutableStateOf<Map<String, Long>>(emptyMap())
    private var subscriptionNameOverrides by mutableStateOf<Map<String, String>>(emptyMap())
    private var disabledSubscriptionUrls by mutableStateOf<Set<String>>(emptySet())
    private var isLoadingSubscription by mutableStateOf(false)
    private var speedTestRunning by mutableStateOf(false)
    private var speedTestStatus by mutableStateOf("Тест скорости доступен после подключения")
    private var speedTestResult by mutableStateOf<SpeedTestResult?>(null)
    private var crashReportAvailable by mutableStateOf(false)
    private val configPicker = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                readTextFromUri(uri)
                    ?: error("Не удалось прочитать файл")
            }.onSuccess { content ->
                val parsed = ServerConfigParser.parse(content)
                if (parsed.isEmpty()) {
                    importMessage = "Не нашёл поддерживаемых ссылок. Нужны VLESS, VMess, Trojan, Shadowsocks или Base64-подписка."
                } else {
                    val oldCount = importedServers.size
                    val merged = (importedServers + parsed).distinctBy { it.raw }
                    importedServers = merged
                    if (selectedServerId == null) selectedServerId = parsed.firstOrNull()?.id
                    ServerConfigStore.save(getSharedPreferences("onpulse_ui", MODE_PRIVATE), merged)
                    importMessage = "Добавлено серверов: ${merged.size - oldCount}. Всего: ${merged.size}"
                }
            }.onFailure { importMessage = "Ошибка импорта: ${it.message ?: "неизвестная ошибка"}" }
        }
    }
    private val diagnosticsFileCreator = registerForActivityResult(ActivityResultContracts.CreateDocument("text/plain")) { uri: Uri? ->
        val report = pendingDiagnosticsExport
        pendingDiagnosticsExport = null
        if (uri != null && report != null) {
            runCatching {
                contentResolver.openOutputStream(uri)?.bufferedWriter(Charsets.UTF_8)?.use { it.write(report) }
                    ?: error("Не удалось открыть выбранный файл")
            }.onSuccess {
                DiagnosticsLog.info("DIAGNOSTICS", "TXT report saved (${report.length} chars)")
                VpnStatus.update("Диагностический TXT-файл сохранён.", false)
            }.onFailure { error ->
                DiagnosticsLog.error("DIAGNOSTICS", "TXT export failed", error)
                VpnStatus.update("Не удалось сохранить TXT: ${error.message ?: "ошибка записи"}", false)
            }
        } else if (uri == null) {
            VpnStatus.update("Сохранение логов отменено.", false)
        }
    }
    private val wallpaperPicker = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            wallpaperUri = uri
            getSharedPreferences("onpulse_ui", MODE_PRIVATE).edit()
                .putString("wallpaper_uri", uri.toString()).apply()
        }
    }
    private val vpnPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            permissionGranted = result.resultCode == Activity.RESULT_OK
            if (permissionGranted) {
                val requested = pendingConfig
                pendingConfig = null
                if (requested == "AUTO") runAutoSelection()
                else if (!requested.isNullOrBlank()) startVpn(requested)
            } else {
                pendingConfig = null
                VpnStatus.update("Разрешение VPN не выдано", false)
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.statusBarColor = android.graphics.Color.TRANSPARENT
        window.navigationBarColor = android.graphics.Color.TRANSPARENT
        WindowInsetsControllerCompat(window, window.decorView).apply {
            isAppearanceLightStatusBars = false
            isAppearanceLightNavigationBars = false
        }
        DiagnosticsLog.initialize(this)
        DiagnosticsLog.info("APP", "MainActivity onCreate")
        permissionGranted = VpnService.prepare(this) == null
        autoMode = getSharedPreferences("onpulse_ui", MODE_PRIVATE).getBoolean("auto_mode", true)
        readPreviousProcessExit()?.let {
            DiagnosticsLog.warn("CRASH", "Previous process exit detected: $it")
            VpnStatus.update(it, false)
        }
        // Start a filtered reader for this process before the user retries VPN.
        // The previous run's file is consumed by readPreviousProcessExit first.
        CrashLogCollector.start(this)
        crashReportAvailable = true
        val prefs = getSharedPreferences("onpulse_ui", MODE_PRIVATE)
        migrateBunkerMixPrefs(prefs)
        importedServers = ServerConfigStore.load(prefs)
        testResults = ServerTestResultStore.load(this, importedServers)
        selectedServerId = prefs
            .getString("selected_server_id", importedServers.firstOrNull()?.id)
            ?.takeIf { id -> importedServers.any { it.id == id } }
        customAccentHex = prefs.getString("custom_accent_hex", "#E0444E") ?: "#E0444E"
        wallpaperUri = prefs.getString("wallpaper_uri", null)?.let { runCatching { Uri.parse(it) }.getOrNull() }
        serviceTargets = loadServiceTargets(prefs)
        speedFilterEnabled = prefs.getBoolean("auto_speed_filter_enabled", false)
        minimumDownloadMbps = prefs.getFloat("auto_min_download_mbps", 3f).toDouble().coerceIn(1.0, 20.0)
        splitTunnelMode = prefs.getString("split_tunnel_mode", "all") ?: "all"
        splitTunnelPackages = prefs.getStringSet("split_tunnel_packages", emptySet())?.toSet().orEmpty()
        probeUrl = prefs.getString("server_probe_url", "https://www.gstatic.com/generate_204") ?: "https://www.gstatic.com/generate_204"
        installedLauncherApps = packageManager.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0).mapNotNull { resolve ->
            val info = resolve.activityInfo?.applicationInfo ?: return@mapNotNull null
            if (info.packageName == packageName) null else SplitTunnelApp(info.packageName, info.loadLabel(packageManager).toString())
        }.distinctBy { it.packageName }.sortedBy { it.label.lowercase() }
        val savedSubscriptionUrls = prefs.getStringSet("subscription_urls", emptySet())?.toList().orEmpty()
        val subscriptionsInitialized = prefs.getBoolean("subscriptions_initialized", false)
        // Seed Bunker MIX only on first launch; removed subscriptions stay removed.
        subscriptionUrls = if (subscriptionsInitialized) savedSubscriptionUrls else (savedSubscriptionUrls + BUNKER_MIX_URL).distinct()
        subscriptionUpdatedAt = runCatching {
            val json = org.json.JSONObject(prefs.getString("subscription_updated_at", "{}") ?: "{}")
            json.keys().asSequence().associateWith { key -> json.optLong(key, 0L) }.filterValues { it > 0L }
        }.getOrDefault(emptyMap())
        subscriptionNameOverrides = runCatching {
            val json = org.json.JSONObject(prefs.getString("subscription_name_overrides", "{}") ?: "{}")
            json.keys().asSequence().associateWith { key -> json.optString(key) }.filterValues { it.isNotBlank() }
        }.getOrDefault(emptyMap())
        disabledSubscriptionUrls = prefs.getStringSet("disabled_subscription_urls", emptySet())?.toSet().orEmpty()
        prefs.edit().putStringSet("subscription_urls", subscriptionUrls.toSet())
            .putBoolean("subscriptions_initialized", true).apply()
        SubscriptionRefreshScheduler.configure(this, prefs.getInt("subscription_refresh_hours", 0))
        setContent {
            val runtimeMessage by VpnStatus.message.collectAsState()
            val connected by VpnStatus.connected.collectAsState()
            var languagePreference by remember { mutableStateOf(prefs.getString("app_language", "system") ?: "system") }
            var languageCode by remember {
                mutableStateOf(
                    if (languagePreference == "system") resolveOnPulseLanguage(java.util.Locale.getDefault().language)
                    else resolveOnPulseLanguage(languagePreference)
                )
            }
            val batteryPrefs = getSharedPreferences("onpulse_ui", MODE_PRIVATE)
            val batteryManager = getSystemService(android.os.PowerManager::class.java)
            var showBatteryPrompt by remember {
                mutableStateOf(
                    Build.VERSION.SDK_INT >= Build.VERSION_CODES.M &&
                        !batteryManager.isIgnoringBatteryOptimizations(packageName) &&
                        !batteryPrefs.getBoolean("battery_prompt_seen", false)
                )
            }
            var selectedTheme by remember { mutableIntStateOf(
                getSharedPreferences("onpulse_ui", MODE_PRIVATE).getInt("theme", 0).coerceIn(0, themes.lastIndex)
            ) }
            var selectedTab by remember { mutableIntStateOf(0) }
            OnPulseApp(
                baseTheme = themes[selectedTheme].copy(accent = colorFromHex(customAccentHex, themes[selectedTheme].accent)),
                selectedTheme = selectedTheme,
                customAccentHex = customAccentHex,
                onCustomAccentHexChange = { value ->
                    customAccentHex = value
                    prefs.edit().putString("custom_accent_hex", value).apply()
                },
                wallpaperUri = wallpaperUri,
                onPickWallpaper = { wallpaperPicker.launch(arrayOf("image/*")) },
                onResetWallpaper = {
                    wallpaperUri = null
                    prefs.edit().remove("wallpaper_uri").apply()
                },
                selectedTab = selectedTab,
                onThemeSelected = {
                    selectedTheme = it
                    customAccentHex = colorToHex(themes[it].accent)
                    prefs.edit().putInt("theme", it).putString("custom_accent_hex", customAccentHex).apply()
                },
                onTabSelected = { selectedTab = it },
                permissionGranted = permissionGranted,
                connected = connected,
                message = runtimeMessage,
                servers = importedServers,
                selectedServerId = selectedServerId,
                testResults = testResults,
                serviceTargets = serviceTargets,
                onServiceTargetsChange = { updated ->
                    serviceTargets = updated
                    testResults = emptyMap()
                    saveServiceTargets(prefs, updated)
                },
                speedFilterEnabled = speedFilterEnabled,
                minimumDownloadMbps = minimumDownloadMbps,
                onSpeedFilterEnabledChange = { enabled ->
                    speedFilterEnabled = enabled
                    testResults = emptyMap()
                    prefs.edit().putBoolean("auto_speed_filter_enabled", enabled).apply()
                },
                onMinimumDownloadMbpsChange = { value ->
                    minimumDownloadMbps = value.coerceIn(1.0, 20.0)
                    testResults = emptyMap()
                    prefs.edit().putFloat("auto_min_download_mbps", minimumDownloadMbps.toFloat()).apply()
                },
                splitTunnelMode = splitTunnelMode,
                splitTunnelPackages = splitTunnelPackages,
                installedLauncherApps = installedLauncherApps,
                onSplitTunnelChange = { mode, packages ->
                    splitTunnelMode = mode
                    splitTunnelPackages = packages
                    prefs.edit().putString("split_tunnel_mode", mode).putStringSet("split_tunnel_packages", packages.toSet()).apply()
                },
                probeUrl = probeUrl,
                onProbeUrlChange = { value ->
                    probeUrl = value
                    prefs.edit().putString("server_probe_url", value).apply()
                    testResults = emptyMap()
                },
                subscriptionCount = subscriptionUrls.size,
                subscriptionUrls = subscriptionUrls,
                subscriptionUpdatedAt = subscriptionUpdatedAt,
                subscriptionNameOverrides = subscriptionNameOverrides,
                onRenameSubscription = ::renameSubscription,
                disabledSubscriptionUrls = disabledSubscriptionUrls,
                isLoadingSubscription = isLoadingSubscription,
                speedTestRunning = speedTestRunning,
                speedTestStatus = speedTestStatus,
                speedTestResult = speedTestResult,
                crashReportAvailable = crashReportAvailable,
                onCopyCrashReport = ::copyCrashReport,
                onSaveDiagnostics = ::saveDiagnosticsReport,
                onServerSelected = {
                    selectedServerId = it
                    getSharedPreferences("onpulse_ui", MODE_PRIVATE).edit().putString("selected_server_id", it).apply()
                },
                onConnectSelected = ::requestSelectedVpn,
                importMessage = importMessage,
                onImport = ::pickConfigFile,
                onImportClipboard = ::importFromClipboard,
                onAddSubscription = ::addSubscription,
                onRefreshSubscriptions = { refreshSubscriptions() },
                onRefreshSubscription = ::refreshSingleSubscription,
                onToggleSubscription = ::toggleSubscription,
                onRemoveSubscription = ::removeSubscription,
                onDeleteUnavailable = ::deleteUnavailable,
                onRemoveServer = ::removeServer,
                onRenameServer = ::renameServer,
                onRunSpeedTest = ::runSpeedTest,
                autoMode = autoMode,
                trafficDownload = trafficRxText,
                trafficUpload = trafficTxText,
                onAutoModeChange = { enabled ->
                    autoMode = enabled
                    getSharedPreferences("onpulse_ui", MODE_PRIVATE).edit().putBoolean("auto_mode", enabled).apply()
                },
                onVpnAction = { if (connected) stopVpn() else if (autoMode) requestVpnPermission() else requestSelectedVpn() },
                onRunServerCheck = { runServerCheck(autoConnect = false) },
                languageCode = languageCode,
                languagePreference = languagePreference,
                onLanguageChange = { selected ->
                    languagePreference = selected
                    prefs.edit().putString("app_language", selected).apply()
                    languageCode = if (selected == "system") resolveOnPulseLanguage(java.util.Locale.getDefault().language)
                        else resolveOnPulseLanguage(selected)
                },
                showBatteryPrompt = showBatteryPrompt,
                onDismissBatteryPrompt = {
                    batteryPrefs.edit().putBoolean("battery_prompt_seen", true).apply()
                    showBatteryPrompt = false
                },
                onRequestBatteryExemption = {
                    val request = Intent(android.provider.Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS)
                        .setData(Uri.parse("package:$packageName"))
                    runCatching { startActivity(request) }.onFailure {
                        startActivity(Intent(android.provider.Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
                    }
                    batteryPrefs.edit().putBoolean("battery_prompt_seen", true).apply()
                    showBatteryPrompt = false
                }
            )
        }
        // Avoid downloading every feed on every app launch. Refresh only when at least
        // one enabled feed has not been successfully updated in the last six hours.
        window.decorView.post {
            val now = System.currentTimeMillis()
            val activeUrls = subscriptionUrls.filterNot { it in disabledSubscriptionUrls }
            val refreshDue = activeUrls.any { url ->
                now - (subscriptionUpdatedAt[url] ?: 0L) >= 6L * 60L * 60L * 1000L
            }
            if (refreshDue) refreshSubscriptions()
        }
    }

    override fun onStart() {
        super.onStart()
        trafficTickerActive = true
        trafficHandler.removeCallbacks(trafficTicker)
        trafficHandler.post(trafficTicker)
    }

    override fun onStop() {
        trafficTickerActive = false
        trafficHandler.removeCallbacks(trafficTicker)
        super.onStop()
    }

    override fun onDestroy() {
        trafficTickerActive = false
        trafficHandler.removeCallbacks(trafficTicker)
        super.onDestroy()
    }

    /**
     * Android keeps the previous process exit reason. Native Xray crashes kill
     * the whole app process, so this is the reliable in-app way to collect the
     * tombstone/trace on the next launch without asking the user for logcat.
     */
    private fun buildDiagnosticsReport(): String {
        val prefs = getSharedPreferences("onpulse_diagnostics", MODE_PRIVATE)
        val crash = prefs.getString("last_crash_report", "").orEmpty()
        return DiagnosticsLog.export(this, crash, CrashLogCollector.readPrevious(this))
    }

    private fun copyCrashReport() {
        val report = buildDiagnosticsReport()
        val clipboard = getSystemService(ClipboardManager::class.java)
        clipboard.setPrimaryClip(ClipData.newPlainText("OnPulse diagnostics", report))
        DiagnosticsLog.info("DIAGNOSTICS", "Full diagnostic report copied to clipboard (${report.length} chars)")
        VpnStatus.update("Логи скопированы. Теперь просто вставь их сюда в чат.", false)
    }

    private fun saveDiagnosticsReport() {
        pendingDiagnosticsExport = buildDiagnosticsReport()
        diagnosticsFileCreator.launch("OnPulse-diagnostics-${System.currentTimeMillis()}.txt")
    }

    private fun readPreviousProcessExit(): String? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return null
        val prefs = getSharedPreferences("onpulse_diagnostics", MODE_PRIVATE)
        val previousLaunch = prefs.getLong("last_launch_time", 0L)
        val now = System.currentTimeMillis()
        val manager = getSystemService(ActivityManager::class.java)
        val exit = runCatching {
            manager.getHistoricalProcessExitReasons(packageName, 0, 12)
                .firstOrNull {
                    it.timestamp >= previousLaunch && it.timestamp <= now &&
                        (it.reason == ApplicationExitInfo.REASON_CRASH_NATIVE ||
                            it.reason == ApplicationExitInfo.REASON_CRASH ||
                            it.reason == ApplicationExitInfo.REASON_ANR)
                }
        }.getOrNull()
        prefs.edit().putLong("last_launch_time", now).apply()
        if (exit == null) return null

        val reason = when (exit.reason) {
            ApplicationExitInfo.REASON_CRASH_NATIVE -> "NATIVE CRASH"
            ApplicationExitInfo.REASON_CRASH -> "JAVA/KOTLIN CRASH"
            ApplicationExitInfo.REASON_ANR -> "ANR"
            ApplicationExitInfo.REASON_LOW_MEMORY -> "LOW MEMORY"
            ApplicationExitInfo.REASON_SIGNALED -> "PROCESS SIGNAL"
            else -> "EXIT CODE ${exit.reason}"
        }
        val lastStage = prefs.getString("last_stage", "этап не записан").orEmpty()
        val trace = runCatching {
            exit.traceInputStream?.use { input -> decodeNativeTombstone(input.readBytes()) }.orEmpty()
        }.getOrDefault("Не удалось разобрать native tombstone")
        val logcat = CrashLogCollector.readPrevious(this)
        val report = buildString {
            append("OnPulse previous process exit\n")
            append("Reason: ").append(reason).append('\n')
            append("Status: ").append(exit.status).append('\n')
            append("Timestamp: ").append(exit.timestamp).append('\n')
            append("Description: ").append(exit.description ?: "—").append('\n')
            append("Last VPN stage: ").append(lastStage).append('\n')
            if (trace.isNotBlank()) {
                append("Native tombstone (decoded):\n")
                append(trace)
            }
            if (logcat.isNotBlank()) {
                append("\nFiltered app logcat (last run):\n")
                append(logcat)
            } else {
                append("\nFiltered app logcat: empty or unavailable. Check capture status on next report.\n")
            }
        }
        prefs.edit().putString("last_crash_report", report).apply()
        val traceHint = trace.lineSequence().firstOrNull {
            it.contains("Abort message:", true) || it.contains("Cause:", true) || it.contains("Signal:", true)
        }.orEmpty()
        return "Android зафиксировал прошлый сбой: $reason. Последний этап VPN: $lastStage. ${exit.description ?: ""} $traceHint Нажми «Скопировать диагностику» и отправь отчёт."
    }

    private fun readTextFromUri(uri: Uri, maxBytes: Int = 10 * 1024 * 1024): String? {
        val input = contentResolver.openInputStream(uri) ?: return null
        return input.use { stream ->
            val output = java.io.ByteArrayOutputStream()
            val buffer = ByteArray(16 * 1024)
            var total = 0
            while (true) {
                val count = stream.read(buffer)
                if (count < 0) break
                total += count
                check(total <= maxBytes) { "Файл превышает лимит ${maxBytes / (1024 * 1024)} МБ" }
                output.write(buffer, 0, count)
            }
            String(output.toByteArray(), Charsets.UTF_8)
        }
    }

    private fun pickConfigFile() { configPicker.launch(arrayOf("text/*", "application/octet-stream", "application/json")) }

    private fun saveServers(servers: List<ServerConfig>) {
        importedServers = servers
        ServerConfigStore.save(getSharedPreferences("onpulse_ui", MODE_PRIVATE), servers)
        if (selectedServerId == null || servers.none { it.id == selectedServerId }) selectedServerId = servers.firstOrNull()?.id
    }

    private fun readSubscriptionBody(connection: HttpURLConnection): String {
        val status = connection.responseCode
        check(status in 200..299) { "HTTP $status при загрузке подписки" }

        // Enforce the limit while streaming. readText().take(...) still loads
        // the entire response first and can exhaust memory on oversized feeds.
        val maxBytes = 5 * 1024 * 1024
        val output = java.io.ByteArrayOutputStream()
        val buffer = ByteArray(8 * 1024)
        var total = 0
        connection.inputStream.use { input ->
            while (true) {
                val count = input.read(buffer)
                if (count < 0) break
                total += count
                check(total <= maxBytes) { "Подписка превышает лимит 5 МБ" }
                output.write(buffer, 0, count)
            }
        }
        return String(output.toByteArray(), Charsets.UTF_8)
    }

    private fun fetchSubscriptionBody(url: String): String {
        var lastError: Exception? = null
        repeat(2) { attempt ->
            val connection = (URL(url).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 8000
                readTimeout = 12000
                instanceFollowRedirects = true
                setRequestProperty("User-Agent", "OnPulse-Android/1.0")
                setRequestProperty("Cache-Control", "no-cache")
            }
            try {
                return readSubscriptionBody(connection)
            } catch (error: Exception) {
                lastError = error
                if (attempt == 0) Thread.sleep(700)
            } finally {
                connection.disconnect()
            }
        }
        throw IllegalStateException("Не удалось загрузить подписку после 2 попыток: ${lastError?.message ?: "ошибка сети"}", lastError)
    }

    private fun saveSubscriptionUpdatedAt() {
        val json = org.json.JSONObject()
        subscriptionUpdatedAt.forEach { (url, timestamp) -> json.put(url, timestamp) }
        getSharedPreferences("onpulse_ui", MODE_PRIVATE).edit().putString("subscription_updated_at", json.toString()).apply()
    }

    private fun refreshSingleSubscription(url: String) = refreshSubscriptions(url)

    private fun importFromClipboard() {
        val clipboard = getSystemService(CLIPBOARD_SERVICE) as? ClipboardManager
        val clip = clipboard?.primaryClip
        val text = runCatching {
            if (clip == null || clip.itemCount == 0) "" else clip.getItemAt(0).coerceToText(this)?.toString().orEmpty()
        }.getOrDefault("").trim()

        if (text.isBlank()) {
            importMessage = "Буфер обмена пуст."
            return
        }

        // A copied HTTP(S) URL is treated as a subscription; protocol links/text are parsed locally.
        val hasConfigLinks = listOf("vless://", "vmess://", "trojan://", "ss://", "hysteria2://", "hy2://")
            .any { text.contains(it, ignoreCase = true) }
        if ((text.startsWith("https://", true) || text.startsWith("http://", true)) && !hasConfigLinks) {
            addSubscription(text, "")
            return
        }

        val parsed = ServerConfigParser.parse(text)
        if (parsed.isEmpty()) {
            importMessage = "В буфере не найдены поддерживаемые конфигурации. Скопируй VLESS, VMess, Trojan, Shadowsocks, Hysteria2 или Base64."
            return
        }
        val before = importedServers.size
        val merged = (importedServers + parsed).distinctBy { it.raw }
        val added = merged.size - before
        if (added <= 0) {
            importMessage = "Эти конфигурации уже добавлены."
            return
        }
        saveServers(merged)
        if (selectedServerId == null) selectedServerId = parsed.firstOrNull()?.id
        importMessage = "Из буфера добавлено серверов: $added. Всего: ${merged.size}."
    }

    private fun addSubscription(rawUrl: String, rawName: String) {
        val url = rawUrl.trim()
        if (!url.startsWith("https://", true) && !url.startsWith("http://", true)) {
            importMessage = "Укажи ссылку подписки с https:// или http://"
            return
        }
        if (isLoadingSubscription) return
        isLoadingSubscription = true
        Thread {
            try {
                val content = fetchSubscriptionBody(url)
                val sourceName = subscriptionNameOverrides[url]
                    ?: rawName.trim().ifBlank { runCatching { URL(url).host }.getOrDefault("Подписка") }
                val savedNames = runCatching {
                    val json = org.json.JSONObject(getSharedPreferences("onpulse_ui", MODE_PRIVATE).getString("server_name_overrides", "{}") ?: "{}")
                    json.keys().asSequence().associateWith { json.optString(it) }
                }.getOrDefault(emptyMap())
                val parsed = ServerConfigParser.parse(content).map {
                    it.copy(subscriptionId = url, subscriptionName = sourceName, name = savedNames[it.id] ?: it.name)
                }
                runOnUiThread {
                    if (parsed.isEmpty()) {
                        importMessage = "Подписка загружена, но поддерживаемых конфигураций не найдено."
                    } else {
                        val before = importedServers.size
                        saveServers((importedServers + parsed).distinctBy { it.raw })
                        subscriptionUrls = (subscriptionUrls + url).distinct()
                        subscriptionUpdatedAt = subscriptionUpdatedAt + (url to System.currentTimeMillis())
                        saveSubscriptionUpdatedAt()
                        disabledSubscriptionUrls = disabledSubscriptionUrls - url
                        getSharedPreferences("onpulse_ui", MODE_PRIVATE).edit()
                            .putStringSet("subscription_urls", subscriptionUrls.toSet())
                            .putStringSet("disabled_subscription_urls", disabledSubscriptionUrls).apply()
                        importMessage = "Подписка добавлена: +${importedServers.size - before} серверов. Всего: ${importedServers.size}."
                    }
                    isLoadingSubscription = false
                }
            } catch (error: Throwable) {
                runOnUiThread {
                    importMessage = "Ошибка загрузки подписки: ${error.message ?: error.javaClass.simpleName}"
                    isLoadingSubscription = false
                }
            }
        }.start()
    }

    private fun renameSubscription(url: String, rawName: String) {
        val name = rawName.trim().take(48)
        if (name.isBlank()) return
        subscriptionNameOverrides = subscriptionNameOverrides + (url to name)
        val renamed = importedServers.map { server ->
            if (server.subscriptionId == url) server.copy(subscriptionName = name) else server
        }
        saveServers(renamed)
        getSharedPreferences("onpulse_ui", MODE_PRIVATE).edit()
            .putString("subscription_name_overrides", org.json.JSONObject(subscriptionNameOverrides).toString())
            .apply()
        importMessage = "Название подписки изменено."
    }

    private fun toggleSubscription(url: String) {
        disabledSubscriptionUrls = if (url in disabledSubscriptionUrls) disabledSubscriptionUrls - url else disabledSubscriptionUrls + url
        getSharedPreferences("onpulse_ui", MODE_PRIVATE).edit()
            .putStringSet("disabled_subscription_urls", disabledSubscriptionUrls).apply()
        testResults = testResults.filterKeys { id -> importedServers.firstOrNull { it.id == id }?.subscriptionId != url }
        importMessage = if (url in disabledSubscriptionUrls) "Подписка отключена: её серверы исключены из проверки и авто-выбора." else "Подписка включена."
    }

    private fun clearServerPreferences(serverIds: Set<String>) {
        if (serverIds.isEmpty()) return
        val prefs = getSharedPreferences("onpulse_ui", MODE_PRIVATE)
        val favorites = prefs.getStringSet("favorite_server_ids", emptySet()).orEmpty().toMutableSet()
        favorites.removeAll(serverIds)
        val names = runCatching {
            val json = org.json.JSONObject(prefs.getString("server_name_overrides", "{}") ?: "{}")
            serverIds.forEach { json.remove(it) }
            json.toString()
        }.getOrDefault("{}")
        prefs.edit()
            .putStringSet("favorite_server_ids", favorites)
            .putString("server_name_overrides", names)
            .apply()
    }

    private fun removeSubscription(url: String) {
        if (VpnStatus.connected.value) {
            importMessage = "Отключи VPN перед удалением подписки."
            return
        }
        subscriptionUrls = subscriptionUrls.filterNot { it == url }
        disabledSubscriptionUrls = disabledSubscriptionUrls - url
        subscriptionUpdatedAt = subscriptionUpdatedAt - url
        subscriptionNameOverrides = subscriptionNameOverrides - url
        getSharedPreferences("onpulse_ui", MODE_PRIVATE).edit()
            .putString("subscription_name_overrides", org.json.JSONObject(subscriptionNameOverrides).toString()).apply()
        saveSubscriptionUpdatedAt()
        getSharedPreferences("onpulse_ui", MODE_PRIVATE).edit()
            .putStringSet("subscription_urls", subscriptionUrls.toSet())
            .putStringSet("disabled_subscription_urls", disabledSubscriptionUrls).apply()
        val removedIds = importedServers.filter { it.subscriptionId == url }.map { it.id }.toSet()
        clearServerPreferences(removedIds)
        val selectedServerWasRemoved = selectedServerId?.let { it in removedIds } == true
        val remainingServers = importedServers.filterNot { it.subscriptionId == url }
        saveServers(remainingServers)
        testResults = testResults.filterKeys { it !in removedIds }
        if (selectedServerWasRemoved) {
            selectedServerId = remainingServers.firstOrNull()?.id
            getSharedPreferences("onpulse_ui", MODE_PRIVATE).edit().apply {
                if (selectedServerId == null) remove("selected_server_id")
                else putString("selected_server_id", selectedServerId)
            }.apply()
        }
        importMessage = "Подписка удалена вместе с её серверами."
    }

    private fun refreshSubscriptions(onlyUrl: String? = null) {
        val urls = if (onlyUrl != null) listOf(onlyUrl) else subscriptionUrls.filterNot { it in disabledSubscriptionUrls }
        if (urls.isEmpty() || isLoadingSubscription) return
        isLoadingSubscription = true
        Thread {
            val refreshedByUrl = linkedMapOf<String, List<ServerConfig>>()
            val errors = mutableListOf<String>()
            urls.forEach { url ->
                try {
                    val body = fetchSubscriptionBody(url)
                    val sourceName = subscriptionNameOverrides[url]
                        ?: importedServers.firstOrNull { it.subscriptionId == url }?.subscriptionName
                        ?: if (url == BUNKER_MIX_URL) "🔀 Бункер MIX" else runCatching { URL(url).host }.getOrDefault("Подписка")
                    val savedNames = runCatching {
                        val json = org.json.JSONObject(getSharedPreferences("onpulse_ui", MODE_PRIVATE).getString("server_name_overrides", "{}") ?: "{}")
                        json.keys().asSequence().associateWith { json.optString(it) }
                    }.getOrDefault(emptyMap())
                    val refreshed = ServerConfigParser.parse(body)
                    if (refreshed.isNotEmpty()) {
                        refreshedByUrl[url] = refreshed.map {
                            it.copy(subscriptionId = url, subscriptionName = sourceName, name = savedNames[it.id] ?: it.name)
                        }
                    } else {
                        errors += "${runCatching { URL(url).host }.getOrDefault(url)}: пустая подписка, старые серверы сохранены"
                    }
                } catch (error: Throwable) {
                    errors += "${runCatching { URL(url).host }.getOrDefault(url)}: ${error.message ?: "ошибка"}"
                }
            }
            runOnUiThread {
                val refreshedIds = refreshedByUrl.keys
                val kept = importedServers.filterNot { it.subscriptionId in refreshedIds }
                val refreshed = refreshedByUrl.values.flatten()
                // Prefer freshly parsed subscription metadata when the same raw node exists twice.
                saveServers((refreshed + kept).distinctBy { it.raw })
                subscriptionUpdatedAt = subscriptionUpdatedAt + refreshedByUrl.keys.associateWith { System.currentTimeMillis() }
                saveSubscriptionUpdatedAt()
                importMessage = "Подписок обновлено: ${refreshedByUrl.size}. Серверов: ${importedServers.size}." +
                    if (errors.isNotEmpty()) " Ошибки: ${errors.joinToString()}" else ""
                isLoadingSubscription = false
            }
        }.start()
    }

    private fun runSpeedTest() {
        if (!VpnStatus.connected.value || speedTestRunning) return
        speedTestRunning = true
        speedTestResult = null
        speedTestStatus = "Подготовка теста…"
        Thread {
            runCatching {
                SpeedTester.run { status -> runOnUiThread { speedTestStatus = status } }
            }.onSuccess { result ->
                runOnUiThread {
                    speedTestResult = result
                    speedTestStatus = "Тест завершён"
                    speedTestRunning = false
                }
            }.onFailure { error ->
                runOnUiThread {
                    speedTestStatus = "Ошибка теста: ${error.message ?: error.javaClass.simpleName}"
                    speedTestRunning = false
                }
            }
        }.start()
    }

    private fun renameServer(serverId: String, newName: String) {
        val normalized = newName.trim().take(80)
        if (normalized.isBlank()) return
        val prefs = getSharedPreferences("onpulse_ui", MODE_PRIVATE)
        val overrides = runCatching {
            val json = org.json.JSONObject(prefs.getString("server_name_overrides", "{}") ?: "{}")
            json.keys().asSequence().associateWith { json.optString(it) }.toMutableMap()
        }.getOrDefault(mutableMapOf())
        overrides[serverId] = normalized
        val json = org.json.JSONObject().apply { overrides.forEach { (id, name) -> put(id, name) } }
        prefs.edit().putString("server_name_overrides", json.toString()).apply()
        saveServers(importedServers.map { server ->
            if (server.id == serverId) server.copy(name = normalized) else server
        })
        importMessage = "Название сервера изменено."
    }

    private fun removeServer(serverId: String) {
        if (VpnStatus.connected.value) {
            importMessage = "Отключи VPN перед удалением сервера."
            return
        }
        clearServerPreferences(setOf(serverId))
        saveServers(importedServers.filterNot { it.id == serverId })
        testResults = testResults - serverId
        if (selectedServerId == serverId) {
            selectedServerId = null
            getSharedPreferences("onpulse_ui", MODE_PRIVATE).edit().remove("selected_server_id").apply()
        }
        importMessage = "Сервер удалён."
    }

    private fun deleteUnavailable() {
        val ids = testResults.values.filter { !it.passed }.map { it.server.id }.toSet()
        if (ids.isEmpty()) return
        clearServerPreferences(ids)
        saveServers(importedServers.filterNot { it.id in ids })
        testResults = testResults.filterKeys { it !in ids }
        importMessage = "Удалено недоступных серверов: ${ids.size}"
    }

    private fun requestVpnPermission() {
        if (importedServers.isEmpty()) {
            VpnStatus.update("Сначала импортируй серверы на вкладке Серверы", false)
            return
        }
        if (isTestingServers) return
        pendingConfig = "AUTO"
        val permissionIntent = VpnService.prepare(this)
        if (permissionIntent != null) vpnPermissionLauncher.launch(permissionIntent)
        else {
            permissionGranted = true
            runAutoSelection()
        }
    }

    private fun requestSelectedVpn() {
        if (isRecoveringProbeEngine) {
            VpnStatus.update("Подожди завершения безопасного восстановления Xray", false)
            return
        }
        val server = importedServers.firstOrNull { it.id == selectedServerId }
        if (server == null) {
            VpnStatus.update("Сначала выбери сервер", false)
            return
        }
        if (testResults[server.id]?.passed != true) {
            VpnStatus.update("Этот сервер ещё не прошёл проверку. Сначала нажми «Проверить серверы».", false)
            return
        }
        if (isTestingServers) {
            VpnStatus.update("Дождись завершения проверки серверов", false)
            return
        }
        val permissionIntent = VpnService.prepare(this)
        if (permissionIntent != null) {
            pendingConfig = server.raw
            vpnPermissionLauncher.launch(permissionIntent)
        } else {
            permissionGranted = true
            startVpn(server.raw)
        }
    }

    private fun runAutoSelection() = runServerCheck(autoConnect = true)

    private fun runServerCheck(autoConnect: Boolean) {
        DiagnosticsLog.info("SERVER_CHECK", "Requested; autoConnect=$autoConnect connected=${VpnStatus.connected.value} engineBusy=${VpnStatus.engineBusy.value} serverCount=${importedServers.size}")
        if (isTestingServers) return
        if (isRecoveringProbeEngine) {
            VpnStatus.update("Восстановление Xray ещё выполняется. Повторный запуск пока заблокирован.", false)
            return
        }
        if (VpnStatus.engineBusy.value) {
            if (ServerTester.hasPendingProbeWorkers()) {
                DiagnosticsLog.warn("SERVER_CHECK", "Recovery deferred: previous probe workers are still active")
                VpnStatus.update("Предыдущая проверка ещё завершает сетевые запросы. Дождись её завершения и повтори запуск.", false)
                return
            }
            if (VpnStatus.connected.value || XrayEngine.hasAttachedService()) {
                DiagnosticsLog.warn("SERVER_CHECK", "Recovery rejected: VPN service still owns Xray")
                VpnStatus.update("VPN-сервис ещё использует Xray. Сначала полностью отключи VPN.", VpnStatus.connected.value)
                return
            }
            DiagnosticsLog.info("SERVER_CHECK", "Attempting safe stale probe-engine recovery")
            isRecoveringProbeEngine = true
            VpnStatus.update("Проверяю, освободился ли Xray после прошлой проверки…", false)
            Thread {
                val recovered = runCatching { ServerTester.recoverStaleProbeEngine() }
                    .onFailure { DiagnosticsLog.error("SERVER_CHECK", "Safe engine recovery failed", it) }
                    .getOrDefault(false)
                runOnUiThread {
                    isRecoveringProbeEngine = false
                    if (recovered) {
                        // Never clear a lock that may now belong to a VPN service.
                        val vpnOwnsEngine = VpnStatus.connected.value || XrayEngine.hasAttachedService()
                        if (vpnOwnsEngine) {
                            VpnStatus.setEngineBusy(true)
                            VpnStatus.update("VPN-сервис уже использует Xray. Проверка не запускалась.", VpnStatus.connected.value)
                        } else {
                            // recoverStaleProbeEngine released only the stale scan lock
                            // while still holding the lifecycle lock. Do not clear it again
                            // here: a VPN start may already have acquired ownership.
                            VpnStatus.update("Xray освобождён. Нажми проверку ещё раз.", false)
                        }
                    } else {
                        VpnStatus.update("Xray пока нельзя безопасно восстановить. Проверь диагностику и повтори позже.", false)
                    }
                }
            }.start()
            return
        }
        // ServerTester starts and stops its own libXray batch instance.
        // Never run it over the live VPN engine: that would terminate the user's tunnel.
        if (VpnStatus.connected.value) {
            DiagnosticsLog.warn("SERVER_CHECK", "Rejected: VPN is connected")
            VpnStatus.update("Сначала отключи VPN — проверка серверов временно использует отдельный Xray-процесс.", true)
            return
        }
        val candidates = importedServers.filter { it.subscriptionId == null || it.subscriptionId !in disabledSubscriptionUrls }
        val configuredProbe = ServiceCheckTarget("Пинг", probeUrl, enabled = true, custom = true)
        val selectedTargets = (serviceTargets.filter { it.enabled } + configuredProbe).distinctBy { it.url.trim().lowercase() }
        if (selectedTargets.isEmpty()) {
            VpnStatus.update("Выбери хотя бы один сервис в разделе «Ещё → Сервисы проверки»", false)
            return
        }
        if (candidates.isEmpty()) {
            VpnStatus.update("Нет импортированных серверов", false)
            return
        }
        isTestingServers = true
        val speedThreshold = if (speedFilterEnabled) minimumDownloadMbps else null
        DiagnosticsLog.info(
            "SERVER_CHECK",
            "Starting scan: candidates=${candidates.size}, targets=${selectedTargets.size}, autoConnect=$autoConnect, speedThresholdMbps=${speedThreshold ?: "off"}"
        )
        // The probe batch owns the process-wide libXray instance just like a live VPN session.
        // Lock it before leaving the UI thread so START cannot race the scan.
        VpnStatus.setEngineBusy(true)
        Thread {
            try {
                VpnStatus.update("Проверка серверов: 0/${candidates.size}", false)
                // Keep the last known-good results until the new batch has
                // completed successfully. Infrastructure failures must not erase them.
                val passed = ServerTester.testAll(
                    candidates,
                    targets = selectedTargets,
                    onProgress = { status -> VpnStatus.update(status, false) },
                    onServerResult = { result ->
                        runOnUiThread { testResults = testResults + (result.server.id to result) }
                    },
                    minimumDownloadMbps = speedThreshold
                )
                // ServerTester returns only after its probe Xray has been stopped.
                // Verify native state before releasing the shared engine lock.
                check(runCatching { !XrayEngine.isRunning() }.getOrDefault(false)) {
                    "Проверочный Xray не подтвердил остановку. Новая проверка и подключение заблокированы."
                }
                VpnStatus.setEngineBusy(false)
                DiagnosticsLog.info("SERVER_CHECK", "Completed successfully: results=${passed.size}, alive=${passed.count { it.passed }}")
                runOnUiThread {
                    testResults = passed.associateBy { it.server.id }
                    ServerTestResultStore.save(this, testResults)
                }
                val eligible = passed.filter { it.passed && it.averageMs != Long.MAX_VALUE }
                    .sortedBy { it.averageMs }
                val ranking = eligible.take(5).joinToString(" | ") { result ->
                    "${result.server.name}: ${result.averageMs}ms" + (result.downloadMbps?.let { " / ${"%.2f".format(java.util.Locale.ROOT, it)}Mbps" } ?: "")
                }
                DiagnosticsLog.info(
                    "AUTO_SELECT",
                    "eligible=${eligible.size}/${candidates.size}; fastest5=${ranking.ifBlank { "none" }}"
                )
                val preferred = selectedServerId?.let { id -> passed.firstOrNull { it.server.id == id && it.passed } }
                // Auto mode always picks the lowest measured HTTP response time among servers
                // that passed every enabled service; manual mode keeps the user's selection.
                val best = if (autoConnect) eligible.firstOrNull()
                    else preferred ?: eligible.firstOrNull()
                if (best == null) {
                    val reason = passed.firstOrNull()?.detail ?: "Проверка не вернула результатов"
                    VpnStatus.update("Нет прошедших серверов (${passed.size}/${candidates.size}). Причина: $reason", false)
                } else if (autoConnect) {
                    selectedServerId = best.server.id
                    getSharedPreferences("onpulse_ui", MODE_PRIVATE).edit().putString("selected_server_id", best.server.id).apply()
                    DiagnosticsLog.info(
                        "AUTO_SELECT",
                        "chosen=${best.server.name}; responseMs=${best.averageMs}; services=${best.serviceResults.filterValues { it }.keys.joinToString(",")}"
                    )
                    VpnStatus.update("Сервер: ${best.server.name} · отклик ${best.averageMs} мс. Подключение…", false)
                    startVpn(best.server.raw)
                } else {
                    // A manual scan must not silently replace the server the user selected.
                    if (selectedServerId == null || candidates.none { it.id == selectedServerId }) {
                        selectedServerId = best.server.id
                        getSharedPreferences("onpulse_ui", MODE_PRIVATE).edit().putString("selected_server_id", best.server.id).apply()
                    }
                    VpnStatus.update("Проверка завершена. Живых серверов: ${passed.count { it.passed }}. Выбранный сервер сохранён — нажми Пуск, если он прошёл проверку.", false)
                }
            } catch (error: Throwable) {
                DiagnosticsLog.error("SERVER_CHECK", "Scan failed; checking native engine state", error)
                // Keep the lock if libXray is still running or its state cannot be read.
                val nativeStillRunning = runCatching { XrayEngine.isRunning() }.getOrDefault(true)
                val probeWorkersPending = ServerTester.hasPendingProbeWorkers()
                VpnStatus.setEngineBusy(nativeStillRunning || probeWorkersPending)
                DiagnosticsLog.warn("SERVER_CHECK", "Failure cleanup state: nativeStillRunning=$nativeStillRunning; probeWorkersPending=$probeWorkersPending")
                VpnStatus.update("Ошибка проверки: ${error.message ?: "неизвестная ошибка"}", false)
            } finally {
                runOnUiThread { isTestingServers = false }
            }
        }.start()
    }

    private fun loadServiceTargets(prefs: android.content.SharedPreferences): List<ServiceCheckTarget> {
        val saved = prefs.getStringSet("service_check_targets", null) ?: return ServiceCheckTarget.defaults
        val parsed = saved.mapNotNull { row ->
            val parts = row.split('\t', limit = 4)
            if (parts.size != 4) null else ServiceCheckTarget(
                name = parts[2],
                url = parts[3],
                enabled = parts[0] == "1",
                custom = parts[1] == "1"
            )
        }
        if (parsed.isEmpty()) return ServiceCheckTarget.defaults
        // Add newly introduced built-in checks after app updates without resetting
        // the user's existing on/off choices or custom entries.
        val known = parsed.map { it.name.lowercase() }.toSet()
        return parsed + ServiceCheckTarget.defaults.filter { it.name.lowercase() !in known }
    }

    private fun saveServiceTargets(prefs: android.content.SharedPreferences, targets: List<ServiceCheckTarget>) {
        val saved = targets.map { target ->
            "${if (target.enabled) 1 else 0}\t${if (target.custom) 1 else 0}\t${target.name}\t${target.url}"
        }.toSet()
        prefs.edit().putStringSet("service_check_targets", saved).apply()
    }

    private fun startVpn(raw: String) {
        if (isRecoveringProbeEngine) {
            VpnStatus.update("Дождись завершения восстановления Xray перед подключением", false)
            return
        }
        DiagnosticsLog.info("VPN", "Start requested from MainActivity")
        val intent = Intent(this, OnPulseVpnService::class.java)
            .setAction(OnPulseVpnService.ACTION_START)
            .putExtra(OnPulseVpnService.EXTRA_CONFIG, raw)
        ContextCompat.startForegroundService(this, intent)
    }

    private fun stopVpn() {
        DiagnosticsLog.info("VPN", "Stop requested from MainActivity")
        val intent = Intent(this, OnPulseVpnService::class.java).setAction(OnPulseVpnService.ACTION_STOP)
        startService(intent)
    }
}

@Composable
private fun OnPulseApp(
    baseTheme: PulseTheme,
    selectedTheme: Int,
    customAccentHex: String,
    onCustomAccentHexChange: (String) -> Unit,
    wallpaperUri: Uri?,
    onPickWallpaper: () -> Unit,
    onResetWallpaper: () -> Unit,
    selectedTab: Int,
    onThemeSelected: (Int) -> Unit,
    onTabSelected: (Int) -> Unit,
    permissionGranted: Boolean,
    connected: Boolean,
    message: String,
    autoMode: Boolean,
    trafficDownload: String,
    trafficUpload: String,
    onAutoModeChange: (Boolean) -> Unit,
    servers: List<ServerConfig>,
    selectedServerId: String?,
    onServerSelected: (String) -> Unit,
    testResults: Map<String, ServerTestResult>,
    serviceTargets: List<ServiceCheckTarget>,
    onServiceTargetsChange: (List<ServiceCheckTarget>) -> Unit,
    speedFilterEnabled: Boolean,
    minimumDownloadMbps: Double,
    onSpeedFilterEnabledChange: (Boolean) -> Unit,
    onMinimumDownloadMbpsChange: (Double) -> Unit,
    splitTunnelMode: String,
    splitTunnelPackages: Set<String>,
    installedLauncherApps: List<SplitTunnelApp>,
    onSplitTunnelChange: (String, Set<String>) -> Unit,
    probeUrl: String,
    onProbeUrlChange: (String) -> Unit,
    subscriptionCount: Int,
    subscriptionUrls: List<String>,
    subscriptionUpdatedAt: Map<String, Long>,
    subscriptionNameOverrides: Map<String, String>,
    onRenameSubscription: (String, String) -> Unit,
    disabledSubscriptionUrls: Set<String>,
    isLoadingSubscription: Boolean,
    speedTestRunning: Boolean,
    speedTestStatus: String,
    speedTestResult: SpeedTestResult?,
    crashReportAvailable: Boolean,
    importMessage: String?,
    onImport: () -> Unit,
    onImportClipboard: () -> Unit,
    onAddSubscription: (String, String) -> Unit,
    onRefreshSubscriptions: () -> Unit,
    onRefreshSubscription: (String) -> Unit,
    onToggleSubscription: (String) -> Unit,
    onRemoveSubscription: (String) -> Unit,
    onDeleteUnavailable: () -> Unit,
    onRemoveServer: (String) -> Unit,
    onRenameServer: (String, String) -> Unit,
    onRunSpeedTest: () -> Unit,
    onRunServerCheck: () -> Unit,
    onConnectSelected: () -> Unit,
    onCopyCrashReport: () -> Unit,
    onSaveDiagnostics: () -> Unit,
    onVpnAction: () -> Unit,
    languageCode: String,
    languagePreference: String,
    onLanguageChange: (String) -> Unit,
    showBatteryPrompt: Boolean,
    onDismissBatteryPrompt: () -> Unit,
    onRequestBatteryExemption: () -> Unit
) {
    val animatedAccent by animateColorAsState(
        targetValue = baseTheme.accent,
        animationSpec = tween(durationMillis = 420),
        label = "theme-accent"
    )
    val theme = baseTheme.copy(accent = animatedAccent, accentSoft = animatedAccent.copy(alpha = 0.30f))
    val context = LocalContext.current
    val wallpaper = remember(wallpaperUri) {
        wallpaperUri?.let { uri ->
            runCatching {
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
                var sample = 1
                while (bounds.outWidth / sample > 1600 || bounds.outHeight / sample > 1600) sample *= 2
                val options = BitmapFactory.Options().apply { inSampleSize = sample.coerceAtLeast(1) }
                context.contentResolver.openInputStream(uri)?.use {
                    BitmapFactory.decodeStream(it, null, options)?.asImageBitmap()
                }
            }.getOrNull()
        }
    }
    MaterialTheme(colorScheme = darkColorScheme(
        background = theme.background,
        surface = theme.surface,
        primary = theme.accent,
        onPrimary = accentContentColor(theme.accent),
        onBackground = theme.text,
        onSurface = theme.text
    )) {
        CompositionLocalProvider(LocalAppLanguage provides languageCode) {
        if (showBatteryPrompt) {
            AlertDialog(
                onDismissRequest = onDismissBatteryPrompt,
                title = { Text(localizedText("Разрешить работу в фоне?")) },
                text = {
                    Text(localizedText("Чтобы VPN не отключался в фоне и после блокировки экрана, Android может ограничивать OnPulse. Рекомендуем разрешить работу без ограничений батареи. Это немного увеличит расход аккумулятора."))
                },
                confirmButton = {
                    TextButton(onClick = onRequestBatteryExemption) {
                        Text(localizedText("НАСТРОИТЬ"), color = theme.accent)
                    }
                },
                dismissButton = {
                    TextButton(onClick = onDismissBatteryPrompt) {
                        Text(localizedText("ПОЗЖЕ"), color = theme.muted)
                    }
                }
            )
        }
        Box(Modifier.fillMaxSize()) {
            if (wallpaper != null) {
                Image(
                    bitmap = wallpaper,
                    contentDescription = localizedText("Пользовательский фон"),
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            } else {
                Image(
                    painter = painterResource(id = R.drawable.file_00000000f9b48210a57ad8590deb493d),
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            }
            Box(
                Modifier.fillMaxSize().background(
                    Brush.verticalGradient(
                        listOf(
                            Color(0xD908090B),
                            Color(0xB808090B),
                            Color(0xC808090B),
                            Color(0xF208090B)
                        )
                    )
                )
            )
            Box(Modifier.fillMaxSize().background(theme.background.copy(alpha = 0.12f)))
            Column(
                Modifier.fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(horizontal = 22.dp)
            ) {
                Spacer(Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Image(
                        painter = painterResource(id = R.drawable.onpulse_logo),
                        contentDescription = "OnPulse",
                        modifier = Modifier.size(48.dp).clip(CircleShape),
                        contentScale = ContentScale.Crop
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text("OnPulse", color = theme.text, fontSize = 29.sp, fontWeight = FontWeight.Light)
                        Text("BUNKER NETWORK", color = theme.accent, fontSize = 10.sp, letterSpacing = 3.sp)
                    }
                    TextButton(onClick = { onTabSelected(4) }, contentPadding = PaddingValues(8.dp)) {
                        DepthIcon("settings", theme.accent, Modifier.size(38.dp))
                    }
                }
                Spacer(Modifier.height(14.dp))
                Box(
                    Modifier.fillMaxWidth().height(1.dp).background(
                        Brush.horizontalGradient(
                            listOf(
                                theme.accent.copy(alpha = 0.55f),
                                theme.muted.copy(alpha = 0.16f),
                                Color.Transparent
                            )
                        )
                    )
                )
                Spacer(Modifier.height(16.dp))
                Box(Modifier.weight(1f).fillMaxWidth()) {
                    AnimatedContent(
                        targetState = selectedTab,
                        transitionSpec = {
                            (fadeIn(tween(220)) + slideInHorizontally(
                                initialOffsetX = { it / 14 },
                                animationSpec = tween(220)
                            )) togetherWith (fadeOut(tween(150)) + slideOutHorizontally(
                                targetOffsetX = { -it / 14 },
                                animationSpec = tween(150)
                            ))
                        },
                        label = "onpulse-screen-transition"
                    ) { tab ->
                        if (tab == 1) {
                            ServersPanel(theme, servers, selectedServerId, onServerSelected, testResults, serviceTargets, subscriptionCount, subscriptionUrls, subscriptionUpdatedAt, subscriptionNameOverrides, onRenameSubscription, disabledSubscriptionUrls, isLoadingSubscription, importMessage, onImport, onImportClipboard, onAddSubscription, onRefreshSubscriptions, onRefreshSubscription, onToggleSubscription, onRemoveSubscription, onDeleteUnavailable, onRemoveServer, onRenameServer, onRunServerCheck, onConnectSelected, Modifier.fillMaxSize())
                        } else {
                            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                                when (tab) {
                                    0 -> HomeContent(theme, permissionGranted, connected, message, autoMode, trafficDownload, trafficUpload, onAutoModeChange, servers.firstOrNull { it.id == selectedServerId }, testResults[selectedServerId], serviceTargets, splitTunnelMode, splitTunnelPackages, crashReportAvailable, onCopyCrashReport, onSaveDiagnostics, onVpnAction)
                                    2 -> RoutingPanel(theme, splitTunnelMode, splitTunnelPackages, installedLauncherApps, onSplitTunnelChange, probeUrl, onProbeUrlChange)
                                    3 -> SpeedTestPanel(theme, connected, speedTestRunning, speedTestStatus, speedTestResult, onRunSpeedTest)
                                    else -> {
                                        ThemePanel(
                                            theme = theme,
                                            selected = selectedTheme,
                                            onSelect = onThemeSelected,
                                            customAccentHex = customAccentHex,
                                            onCustomAccentHexChange = onCustomAccentHexChange,
                                            hasWallpaper = wallpaperUri != null,
                                            onPickWallpaper = onPickWallpaper,
                                            onResetWallpaper = onResetWallpaper,
                                            languageCode = languageCode,
                                            languagePreference = languagePreference,
                                            onLanguageChange = onLanguageChange
                                        )
                                        Spacer(Modifier.height(26.dp))
                                        ServiceChecksPanel(
                                            theme, serviceTargets, onServiceTargetsChange,
                                            speedFilterEnabled, minimumDownloadMbps,
                                            onSpeedFilterEnabledChange, onMinimumDownloadMbpsChange
                                        )
                                        UpdatePanel(theme)
                                    }
                                }
                                Spacer(Modifier.height(20.dp))
                            }
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp))
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    theme.surface.copy(alpha = 0.99f),
                                    theme.surface.copy(alpha = 0.90f)
                                )
                            )
                        )
                        .border(1.dp, theme.accent.copy(alpha = 0.18f), RoundedCornerShape(28.dp))
                        .padding(vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    listOf("home" to localizedText("Главная"), "servers" to localizedText("Серверы"), "route" to localizedText("Маршрут"), "stats" to localizedText("Спидтест"), "settings" to localizedText("Настройки")).forEachIndexed { index, pair ->
                        val selected = selectedTab == index
                        val iconColor by animateColorAsState(
                            targetValue = if (selected) theme.accent else theme.muted,
                            animationSpec = tween(220),
                            label = "nav-icon-color-$index"
                        )
                        val selectedStateLabel = if (selected) localizedText("Выбрано") else localizedText("Не выбрано")
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(
                                        if (selected) theme.accent.copy(alpha = 0.12f)
                                        else Color.Transparent
                                    )
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                                    .semantics {
                                        contentDescription = pair.second
                                        stateDescription = selectedStateLabel
                                    }
                            ) {
                                TextButton(
                                    onClick = { onTabSelected(index) },
                                    contentPadding = PaddingValues(2.dp)
                                ) {
                                    DepthIcon(pair.first, iconColor, Modifier.size(32.dp))
                                }
                                Box(
                                    Modifier
                                        .width(if (selected) 18.dp else 6.dp)
                                        .height(2.dp)
                                        .clip(CircleShape)
                                        .background(if (selected) theme.accent else theme.muted.copy(alpha = 0.35f))
                                )
                            }
                            Spacer(Modifier.height(3.dp))
                            Text(
                                pair.second,
                                color = if (selected) theme.accent else theme.muted,
                                fontSize = 10.sp,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                            )
                        }
                    }
                }
            }
        }
        }
    }
}

@Composable
private fun HomeContent(theme: PulseTheme, permissionGranted: Boolean, connected: Boolean, message: String, autoMode: Boolean, trafficDownload: String, trafficUpload: String, onAutoModeChange: (Boolean) -> Unit, selectedServer: ServerConfig?, testResult: ServerTestResult?, serviceTargets: List<ServiceCheckTarget>, splitTunnelMode: String, splitTunnelPackages: Set<String>, crashReportAvailable: Boolean, onCopyCrashReport: () -> Unit, onSaveDiagnostics: () -> Unit, onVpnAction: () -> Unit) {
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Spacer(Modifier.height(8.dp))
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(
                            theme.surface.copy(alpha = 0.98f),
                            theme.surface.copy(alpha = 0.88f)
                        )
                    )
                )
                .border(1.dp, theme.accent.copy(alpha = 0.24f), RoundedCornerShape(18.dp))
                .padding(horizontal = 16.dp, vertical = 13.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(6.dp).clip(CircleShape).background(theme.accent))
                Spacer(Modifier.width(7.dp))
                Text(localizedText("СЕРВЕР ВЫХОДА"), color = theme.muted, fontSize = 9.sp, letterSpacing = 1.6.sp)
            }
            Spacer(Modifier.height(5.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(selectedServer?.name ?: localizedText("Сервер не выбран"), color = theme.text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f), maxLines = 1)
                Text(testResult?.takeIf { it.passed }?.let { "${it.averageMs} мс" } ?: "— ms", color = if (testResult?.passed == true) Color(0xFF3FA879) else theme.muted, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            }
        }
        Spacer(Modifier.height(18.dp))
        val checking = message.startsWith("Проверка") || message.startsWith("Пакет")
        val starting = message.contains("Подключение…") || message.contains("Запуск")
        val busy = checking || starting
        val scanProgress = remember(message) {
            val match = Regex("общий прогресс:\\s*(\\d+)/(\\d+)", RegexOption.IGNORE_CASE).find(message)
                ?: Regex("Проверка серверов:\\s*(\\d+)/(\\d+)", RegexOption.IGNORE_CASE).find(message)
                ?: Regex("готово:\\s*(\\d+)/(\\d+)", RegexOption.IGNORE_CASE).find(message)
            match?.let {
                val done = it.groupValues[1].toIntOrNull() ?: 0
                val total = it.groupValues[2].toIntOrNull() ?: 0
                if (total > 0) done.coerceIn(0, total) to total else null
            }
        }
        val connectionColor by animateColorAsState(
            targetValue = when {
                connected -> Color(0xFF35D07F)
                busy -> Color(0xFFFFB84D)
                else -> theme.accent
            },
            animationSpec = tween(650, easing = FastOutSlowInEasing),
            label = "connection-state-color"
        )
        val pulseTransition = rememberInfiniteTransition(label = "connection-pulse")
        val pulse by pulseTransition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = if (connected) 1900 else 1050, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "connection-pulse-progress"
        )
        val buttonScale by animateFloatAsState(
            targetValue = if (busy) 0.975f + pulse * 0.025f else if (connected) 1f + pulse * 0.012f else 1f,
            animationSpec = tween(450),
            label = "connection-button-scale"
        )
        val heroStateLabel = localizedText(
            when {
                connected -> "Подключено"
                checking -> "Проверка серверов"
                starting -> "Запуск"
                else -> "Не подключено"
            }
        )
        Box(
            Modifier.size(210.dp)
                .graphicsLayer { scaleX = buttonScale; scaleY = buttonScale }
                .shadow(if (connected) 30.dp else 16.dp, CircleShape, ambientColor = connectionColor.copy(alpha = 0.32f), spotColor = connectionColor.copy(alpha = 0.42f))
                .clip(CircleShape)
                .semantics {
                    contentDescription = heroStateLabel
                    stateDescription = heroStateLabel
                }
                .clickable(enabled = !busy) { onVpnAction() }
                .background(Brush.radialGradient(listOf(connectionColor.copy(alpha = 0.30f + pulse * 0.10f), theme.surface, theme.background)))
                .border(2.dp, connectionColor.copy(alpha = 0.72f + pulse * 0.25f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Canvas(Modifier.fillMaxSize()) {
                drawCircle(
                    color = connectionColor.copy(alpha = 0.12f + pulse * 0.18f),
                    radius = size.minDimension * (0.39f + pulse * 0.055f),
                    style = Stroke(width = 2.dp.toPx())
                )
                drawCircle(
                    color = connectionColor.copy(alpha = 0.08f + pulse * 0.12f),
                    radius = size.minDimension * (0.47f - pulse * 0.025f),
                    style = Stroke(width = 1.dp.toPx())
                )
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                PowerGlyph(connectionColor, Modifier.size(76.dp))
                AnimatedContent(
                    targetState = when {
                        connected -> "ПОДКЛЮЧЕНО"
                        checking -> "ПРОВЕРКА"
                        starting -> "ЗАПУСК"
                        else -> "НЕ ПОДКЛЮЧЕНО"
                    },
                    transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(160)) },
                    label = "connection-status-label"
                ) { label ->
                    Text(localizedText(label), color = connectionColor, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 1.1.sp)
                }
                Spacer(Modifier.height(5.dp))
                Text(
                    localizedText(when { connected -> "ЗАЩИТА АКТИВНА"; checking -> "ПОИСК СТАБИЛЬНОГО СЕРВЕРА"; starting -> "УСТАНАВЛИВАЕМ ТУННЕЛЬ"; else -> "НАЖМИ ДЛЯ ПОДКЛЮЧЕНИЯ" }),
                    color = theme.muted,
                    fontSize = 8.sp,
                    letterSpacing = 0.9.sp
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
            Text(localizedText("АВТОВЫБОР ЛУЧШЕГО СЕРВЕРА"), color = theme.muted, fontSize = 10.sp, letterSpacing = 0.8.sp)
            Spacer(Modifier.width(10.dp))
            Switch(checked = autoMode, onCheckedChange = onAutoModeChange)
        }
        Spacer(Modifier.height(12.dp))
        if (checking && scanProgress != null) {
            val (done, total) = scanProgress
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
                    .background(theme.surface.copy(alpha = 0.92f))
                    .border(1.dp, theme.muted.copy(alpha = 0.18f), RoundedCornerShape(14.dp))
                    .padding(horizontal = 14.dp, vertical = 11.dp)
            ) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(localizedText("ПРОВЕРЕНО СЕРВЕРОВ"), color = theme.muted, fontSize = 10.sp, letterSpacing = 0.8.sp)
                    Spacer(Modifier.weight(1f))
                    Text("$done / $total", color = theme.text, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
                Spacer(Modifier.height(8.dp))
                val animatedScanProgress by animateFloatAsState(
                    targetValue = (done.toFloat() / total.toFloat()).coerceIn(0f, 1f),
                    animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing),
                    label = "scan-progress"
                )
                Box(
                    Modifier.fillMaxWidth().height(6.dp).clip(CircleShape)
                        .background(theme.muted.copy(alpha = 0.18f))
                ) {
                    Box(
                        Modifier.fillMaxWidth(animatedScanProgress.coerceAtLeast(0.02f)).height(6.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.horizontalGradient(
                                    listOf(
                                        theme.accent.copy(alpha = 0.65f),
                                        theme.accent
                                    )
                                )
                            )
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
        }
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp))
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            theme.surface.copy(alpha = 0.96f),
                            theme.surface.copy(alpha = 0.84f)
                        )
                    )
                )
                .border(1.dp, theme.muted.copy(alpha = 0.2f), RoundedCornerShape(20.dp))
                .padding(18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            DepthIcon("pulse", theme.accent, Modifier.size(42.dp))
            Spacer(Modifier.width(14.dp))
            Text(
                message,
                color = if (message.startsWith("Ошибка") || message.contains("no validation", ignoreCase = true))
                    Color(0xFFFF737B) else theme.muted,
                fontSize = 12.sp,
                lineHeight = 17.sp,
                modifier = Modifier.weight(1f)
            )
        }
        if (connected) {
            Spacer(Modifier.height(10.dp))
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
                    .background(Color(0xFF123A29).copy(alpha = 0.72f))
                    .border(1.dp, Color(0xFF35D07F).copy(alpha = 0.48f), RoundedCornerShape(16.dp))
                    .padding(horizontal = 14.dp, vertical = 12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(8.dp).clip(CircleShape).background(Color(0xFF35D07F)))
                    Spacer(Modifier.width(8.dp))
                    Text(localizedText("ЗАЩИЩЁННЫЙ ТУННЕЛЬ ПОДНЯТ"), color = Color(0xFF72E5A5), fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.7.sp)
                }
                Spacer(Modifier.height(7.dp))
                Text(selectedServer?.name ?: localizedText("Активный сервер"), color = theme.text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                Spacer(Modifier.height(3.dp))
                val routingDescription = localizedRuntimeRoute(splitTunnelMode, splitTunnelPackages.size)
                Text("Xray · Android VPN · $routingDescription", color = Color(0xFFB5D9C5), fontSize = 10.sp, lineHeight = 14.sp)
            }
        }
        Spacer(Modifier.height(10.dp))
        OutlinedButton(onClick = onSaveDiagnostics, modifier = Modifier.fillMaxWidth()) {
            Text(localizedText("СОХРАНИТЬ ЛОГИ В TXT"), color = theme.accent, fontSize = 11.sp)
        }
        Spacer(Modifier.height(7.dp))
        OutlinedButton(onClick = onCopyCrashReport, modifier = Modifier.fillMaxWidth()) {
            Text(localizedText("СКОПИРОВАТЬ ЛОГИ ДИАГНОСТИКИ"), color = theme.accent, fontSize = 11.sp)
        }
    }
}

@Composable
private fun SpeedTestPanel(
    theme: PulseTheme,
    connected: Boolean,
    running: Boolean,
    status: String,
    result: SpeedTestResult?,
    onRun: () -> Unit
) {
    Column(Modifier.fillMaxWidth().padding(top = 30.dp)) {
        Text("SPEED TEST", color = theme.text, fontSize = 22.sp, letterSpacing = 2.sp)
        Spacer(Modifier.height(8.dp))
        Text(localizedText("Измерение через активный VPN-туннель"), color = theme.muted, fontSize = 12.sp)
        Spacer(Modifier.height(20.dp))
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp))
                .background(theme.surface.copy(alpha = 0.96f))
                .border(1.dp, theme.muted.copy(alpha = 0.22f), RoundedCornerShape(22.dp))
                .padding(20.dp)
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                SpeedMetric("PING", result?.latencyMs?.let { "$it ms" } ?: "—", theme)
                SpeedMetric("DOWNLOAD", result?.let { String.format(java.util.Locale.US, "%.1f", it.downloadMbps) + " Mbps" } ?: "—", theme)
                SpeedMetric("UPLOAD", result?.let { String.format(java.util.Locale.US, "%.1f", it.uploadMbps) + " Mbps" } ?: "—", theme)
            }
            Spacer(Modifier.height(20.dp))
            Text(localizedRuntimeMessage(status), color = theme.muted, fontSize = 12.sp, lineHeight = 18.sp)
            Spacer(Modifier.height(16.dp))
            Button(
                onClick = onRun,
                enabled = connected && !running,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = theme.accent, contentColor = accentContentColor(theme.accent))
            ) {
                Text(localizedText(if (running) "ИДЁТ ТЕСТ…" else "ЗАПУСТИТЬ SPEED TEST"), color = accentContentColor(theme.accent))
            }
            if (!connected) {
                Spacer(Modifier.height(8.dp))
                Text(localizedText("Сначала подключи VPN — иначе измерение будет не через туннель."), color = theme.muted, fontSize = 11.sp)
            }
        }
        Spacer(Modifier.height(12.dp))
        Text(localizedText("Тест использует реальные HTTP-загрузку и отправку данных. Результаты не подставляются искусственно."), color = theme.muted, fontSize = 11.sp, lineHeight = 17.sp)
    }
}

@Composable
private fun SpeedMetric(label: String, value: String, theme: PulseTheme) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.widthIn(min = 70.dp)) {
        Text(label, color = theme.muted, fontSize = 9.sp, letterSpacing = 0.8.sp)
        Spacer(Modifier.height(8.dp))
        Text(value, color = theme.text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun SimplePanel(theme: PulseTheme, title: String, subtitle: String, hint: String) {
    Column(Modifier.fillMaxWidth().padding(top = 38.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(title, color = theme.text, fontSize = 22.sp, letterSpacing = 2.sp)
        Spacer(Modifier.height(24.dp))
        Box(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp))
                .background(theme.surface.copy(alpha = 0.94f))
                .border(1.dp, theme.muted.copy(alpha = 0.22f), RoundedCornerShape(22.dp))
                .padding(horizontal = 22.dp, vertical = 28.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                DepthIcon(if (title == "СЕРВЕРЫ") "globe" else "stats", theme.accent, Modifier.size(58.dp))
                Spacer(Modifier.height(14.dp))
                Text(subtitle, color = theme.muted, fontSize = 14.sp, lineHeight = 22.sp)
                Spacer(Modifier.height(18.dp))
                Text(hint.uppercase(), color = theme.accent, fontSize = 10.sp, letterSpacing = 1.4.sp)
            }
        }
    }
}

@Composable
private fun ServersPanel(
    theme: PulseTheme,
    servers: List<ServerConfig>,
    selectedServerId: String?,
    onServerSelected: (String) -> Unit,
    testResults: Map<String, ServerTestResult>,
    serviceTargets: List<ServiceCheckTarget>,
    subscriptionCount: Int,
    subscriptionUrls: List<String>,
    subscriptionUpdatedAt: Map<String, Long>,
    subscriptionNameOverrides: Map<String, String>,
    onRenameSubscription: (String, String) -> Unit,
    disabledSubscriptionUrls: Set<String>,
    isLoadingSubscription: Boolean,
    importMessage: String?,
    onImport: () -> Unit,
    onImportClipboard: () -> Unit,
    onAddSubscription: (String, String) -> Unit,
    onRefreshSubscriptions: () -> Unit,
    onRefreshSubscription: (String) -> Unit,
    onToggleSubscription: (String) -> Unit,
    onRemoveSubscription: (String) -> Unit,
    onDeleteUnavailable: () -> Unit,
    onRemoveServer: (String) -> Unit,
    onRenameServer: (String, String) -> Unit,
    onRunServerCheck: () -> Unit,
    onConnectSelected: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val shareServerTitle = localizedText("Поделиться сервером")
    val uiPreferences = remember { context.getSharedPreferences("onpulse_ui", android.content.Context.MODE_PRIVATE) }
    var favoriteServerIds by remember {
        mutableStateOf(uiPreferences.getStringSet("favorite_server_ids", emptySet())?.toSet().orEmpty())
    }
    fun toggleFavorite(serverId: String) {
        favoriteServerIds = if (serverId in favoriteServerIds) favoriteServerIds - serverId else favoriteServerIds + serverId
        uiPreferences.edit().putStringSet("favorite_server_ids", favoriteServerIds.toSet()).apply()
    }
    var subscriptionUrl by remember { mutableStateOf("") }
    var subscriptionName by remember { mutableStateOf("") }
    var pendingSubscriptionRemoval by remember { mutableStateOf<String?>(null) }
    var pendingSubscriptionRename by remember { mutableStateOf<String?>(null) }
    var subscriptionRenameDraft by remember { mutableStateOf("") }
    var pendingServerRemoval by remember { mutableStateOf<ServerConfig?>(null) }
    var pendingServerRename by remember { mutableStateOf<ServerConfig?>(null) }
    var serverRenameDraft by remember { mutableStateOf("") }
    var subscriptionsExpanded by remember { mutableStateOf(false) }
    var communityCatalogExpanded by remember { mutableStateOf(false) }
    var autoRefreshHours by remember { mutableIntStateOf(context.getSharedPreferences("onpulse_ui", android.content.Context.MODE_PRIVATE).getInt("subscription_refresh_hours", 0)) }
    var serverSearch by rememberSaveable { mutableStateOf("") }
    var serverFilter by rememberSaveable { mutableStateOf("Все") }
    val visibleServers = servers.filter { server ->
        // Disabled subscription groups are hidden from the active server list.
        if (server.subscriptionId in disabledSubscriptionUrls) return@filter false
        val query = serverSearch.trim()
        val matchesSearch = query.isBlank() || listOf(server.name, server.address, server.protocol, server.subscriptionName.orEmpty()).any { it.contains(query, ignoreCase = true) }
        val result = testResults[server.id]
        val matchesFilter = when (serverFilter) {
            "Живые" -> result?.passed == true
            "Проблемные" -> result != null && !result.passed
            "Не проверены" -> result == null
            "Избранные" -> server.id in favoriteServerIds
            else -> true
        }
        matchesSearch && matchesFilter
    }
    val groupedServers = visibleServers.groupBy { it.subscriptionId ?: "__local__" }
        .toSortedMap(compareBy<String> { when (it) { BUNKER_MIX_URL -> 0; "__local__" -> 2; else -> 1 } }.thenBy { it })
    var expandedGroups by remember(groupedServers.keys.toList()) { mutableStateOf(groupedServers.keys.toSet()) }
    pendingServerRename?.let { server ->
        AlertDialog(
            onDismissRequest = { pendingServerRename = null },
            title = { Text(localizedText("Переименовать сервер")) },
            text = {
                OutlinedTextField(
                    value = serverRenameDraft,
                    onValueChange = { serverRenameDraft = it.take(80) },
                    singleLine = true,
                    label = { Text(localizedText("Название")) }
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    onRenameServer(server.id, serverRenameDraft)
                    pendingServerRename = null
                }, enabled = serverRenameDraft.isNotBlank()) {
                    Text(localizedText("СОХРАНИТЬ"), color = theme.accent)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingServerRename = null }) { Text(localizedText("ОТМЕНА")) }
            },
            containerColor = theme.surface,
            titleContentColor = theme.text,
            textContentColor = theme.muted
        )
    }
    pendingServerRemoval?.let { server ->
        AlertDialog(
            onDismissRequest = { pendingServerRemoval = null },
            title = { Text(localizedText("Удалить сервер?")) },
            text = { Text("${server.name} · ${server.address}:${server.port}") },
            confirmButton = {
                TextButton(onClick = { onRemoveServer(server.id); pendingServerRemoval = null }) {
                    Text(localizedText("УДАЛИТЬ"), color = theme.accent)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingServerRemoval = null }) {
                    Text(localizedText("ОТМЕНА"), color = theme.muted)
                }
            },
            containerColor = theme.surface,
            titleContentColor = theme.text,
            textContentColor = theme.muted
        )
    }
    pendingSubscriptionRename?.let { url ->
        AlertDialog(
            onDismissRequest = { pendingSubscriptionRename = null },
            title = { Text(localizedText("Переименовать подписку")) },
            text = {
                OutlinedTextField(
                    value = subscriptionRenameDraft,
                    onValueChange = { subscriptionRenameDraft = it.take(48) },
                    singleLine = true,
                    label = { Text(localizedText("Название")) }
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    onRenameSubscription(url, subscriptionRenameDraft)
                    pendingSubscriptionRename = null
                }, enabled = subscriptionRenameDraft.isNotBlank()) {
                    Text(localizedText("СОХРАНИТЬ"), color = theme.accent)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingSubscriptionRename = null }) {
                    Text(localizedText("ОТМЕНА"), color = theme.muted)
                }
            },
            containerColor = theme.surface,
            titleContentColor = theme.text,
            textContentColor = theme.muted
        )
    }
    pendingSubscriptionRemoval?.let { url ->
        val displayName = servers.firstOrNull { it.subscriptionId == url }?.subscriptionName
            ?: if (url == BUNKER_MIX_URL) "Бункер MIX" else runCatching { URL(url).host }.getOrDefault("Подписка")
        AlertDialog(
            onDismissRequest = { pendingSubscriptionRemoval = null },
            title = { Text(localizedText("Удалить подписку?")) },
            text = { Text("$displayName и все её серверы будут удалены с устройства. Это не отменяет подписку у провайдера.") },
            confirmButton = {
                TextButton(onClick = { onRemoveSubscription(url); pendingSubscriptionRemoval = null }) {
                    Text(localizedText("УДАЛИТЬ"), color = theme.accent)
                }
            },
            dismissButton = { TextButton(onClick = { pendingSubscriptionRemoval = null }) { Text(localizedText("ОТМЕНА")) } }
        )
    }
    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(top = 30.dp, bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item(key = "servers_title") {
            Text(localizedText("СЕРВЕРЫ"), color = theme.text, fontSize = 22.sp, letterSpacing = 2.sp)
        }
        item(key = "servers_count") {
            Text(localizedRuntimeServerCount(servers.size, testResults.values.count { it.passed }), color = theme.muted, fontSize = 11.sp, letterSpacing = 1.2.sp)
        }
        item(key = "server_search") {
            OutlinedTextField(
                value = serverSearch,
                onValueChange = { serverSearch = it },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                label = { Text(localizedText("Поиск сервера")) },
                placeholder = { Text(localizedText("Название, страна, адрес, протокол")) }
            )
        }
        item(key = "server_filters") {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
            ) {
                listOf("Все", "Живые", "Проблемные", "Не проверены", "Избранные").forEach { filter ->
                    FilterChip(
                        selected = serverFilter == filter,
                        onClick = { serverFilter = filter },
                        label = { Text(localizedText(filter), fontSize = 10.sp) }
                    )
                }
            }
        }
        item(key = "server_check") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onRunServerCheck, enabled = servers.isNotEmpty() && !isLoadingSubscription, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = theme.accent, contentColor = accentContentColor(theme.accent))) {
                    Text(localizedText("ПРОВЕРИТЬ СЕРВЕРЫ"), color = accentContentColor(theme.accent))
                }
                val selectedIsLive = servers.firstOrNull { it.id == selectedServerId }?.let { testResults[it.id]?.passed } == true
                Button(
                    onClick = onConnectSelected,
                    enabled = selectedIsLive,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF273039), contentColor = Color.White)
                ) {
                    Text(localizedText("ПУСК · ВЫБРАННЫЙ СЕРВЕР"))
                }
                if (!selectedIsLive) {
                    Text(localizedText("Выбери сервер, который прошёл проверку, чтобы запустить его вручную."), color = theme.muted, fontSize = 11.sp)
                }
            }
        }
        item(key = "subscription_controls") {
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp))
                    .background(theme.surface.copy(alpha = 0.96f))
                    .border(1.dp, theme.muted.copy(alpha = 0.2f), RoundedCornerShape(18.dp))
                    .padding(14.dp)
            ) {
                Row(
                    Modifier.fillMaxWidth().clickable { subscriptionsExpanded = !subscriptionsExpanded },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("${localizedText("ПОДПИСКИ")} · $subscriptionCount", color = theme.text, fontSize = 12.sp, letterSpacing = 1.sp)
                        Text(
                            localizedText(if (subscriptionsExpanded) "Свернуть управление" else "Управление источниками"),
                            color = theme.muted, fontSize = 9.sp
                        )
                    }
                    Text(if (subscriptionsExpanded) "−" else "+", color = theme.accent, fontSize = 22.sp)
                }
                if (subscriptionsExpanded) {
                Spacer(Modifier.height(6.dp))
                Row(Modifier.fillMaxWidth().padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(localizedText("АВТООБНОВЛЕНИЕ"), color = theme.text, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                        Text(localizedText("Только при доступной сети · без постоянного фонового опроса"), color = theme.muted, fontSize = 8.sp)
                    }
                    TextButton(onClick = {
                        autoRefreshHours = when (autoRefreshHours) { 0 -> 6; 6 -> 12; 12 -> 24; else -> 0 }
                        context.getSharedPreferences("onpulse_ui", android.content.Context.MODE_PRIVATE).edit().putInt("subscription_refresh_hours", autoRefreshHours).apply()
                        SubscriptionRefreshScheduler.configure(context, autoRefreshHours, replaceExisting = true)
                    }) { Text(if (autoRefreshHours == 0) localizedText("ВЫКЛ") else "${localizedText("КАЖДЫЕ")} ${autoRefreshHours}${localizedText("Ч")}", color = theme.accent, fontSize = 9.sp) }
                }
                if (subscriptionUrls.isEmpty()) {
                    Text(localizedText("Подписок пока нет."), color = theme.muted, fontSize = 11.sp)
                }
                subscriptionUrls.forEach { url ->
                    val displayName = subscriptionNameOverrides[url]
                        ?: servers.firstOrNull { it.subscriptionId == url }?.subscriptionName
                        ?: if (url == BUNKER_MIX_URL) "🔀 Бункер MIX" else runCatching { URL(url).host }.getOrDefault("Подписка")
                    val disabled = url in disabledSubscriptionUrls
                    var actionsExpanded by remember(url) { mutableStateOf(false) }
                    Column(
                        Modifier.fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(theme.background.copy(alpha = 0.75f))
                            .padding(horizontal = 10.dp, vertical = 8.dp)
                    ) {
                        Row(
                            Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            DepthIcon("globe", if (disabled) theme.muted else theme.accent, Modifier.size(22.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                displayName,
                                modifier = Modifier.weight(1f),
                                color = theme.text,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                softWrap = false
                            )
                            Text(
                                if (disabled) "ВЫКЛ" else "ВКЛ",
                                color = if (disabled) theme.muted else Color(0xFF3FA879),
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(Modifier.width(6.dp))
                            Box {
                                TextButton(
                                    onClick = { actionsExpanded = true },
                                    contentPadding = PaddingValues(horizontal = 7.dp, vertical = 0.dp),
                                    modifier = Modifier.height(32.dp)
                                ) { Text("⋮", color = theme.text, fontSize = 20.sp) }
                                DropdownMenu(
                                    expanded = actionsExpanded,
                                    onDismissRequest = { actionsExpanded = false }
                                ) {
                                    DropdownMenuItem(
                                        text = { Text("Переименовать") },
                                        onClick = {
                                            actionsExpanded = false
                                            subscriptionRenameDraft = displayName
                                            pendingSubscriptionRename = url
                                        },
                                        enabled = !isLoadingSubscription
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Поделиться ссылкой") },
                                        onClick = {
                                            actionsExpanded = false
                                            val share = Intent(Intent.ACTION_SEND).apply {
                                                type = "text/plain"
                                                putExtra(Intent.EXTRA_TEXT, url)
                                            }
                                            context.startActivity(Intent.createChooser(share, "Поделиться подпиской"))
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text(if (disabled) "Включить подписку" else "Отключить подписку") },
                                        onClick = {
                                            actionsExpanded = false
                                            onToggleSubscription(url)
                                        },
                                        enabled = !isLoadingSubscription
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Удалить подписку", color = MaterialTheme.colorScheme.error) },
                                        onClick = {
                                            actionsExpanded = false
                                            pendingSubscriptionRemoval = url
                                        },
                                        enabled = !isLoadingSubscription
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(3.dp))
                        Row(
                            Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "${servers.count { it.subscriptionId == url }} серверов",
                                color = theme.muted,
                                fontSize = 9.sp,
                                maxLines = 1
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                subscriptionUpdatedAt[url]?.let { "Обновлено ${android.text.format.DateFormat.format("dd.MM HH:mm", it)}" } ?: "Ещё не обновлялась",
                                modifier = Modifier.weight(1f),
                                color = theme.muted,
                                fontSize = 9.sp,
                                maxLines = 1
                            )
                            TextButton(
                                onClick = { onRefreshSubscription(url) },
                                enabled = !isLoadingSubscription,
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                                modifier = Modifier.height(30.dp)
                            ) {
                                Text("↻ Обновить", color = theme.accent, fontSize = 10.sp)
                            }
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                }
                Spacer(Modifier.height(8.dp))
                Column(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
                        .background(theme.background.copy(alpha = 0.72f))
                        .border(1.dp, theme.muted.copy(alpha = 0.18f), RoundedCornerShape(14.dp))
                        .padding(10.dp)
                ) {
                    Row(
                        Modifier.fillMaxWidth().clickable { communityCatalogExpanded = !communityCatalogExpanded },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text("КАТАЛОГ СООБЩЕСТВА · 18", color = theme.text, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                            Text("Подборка @halyava_vpnz · авторы указаны у источников", color = theme.muted, fontSize = 8.sp)
                        }
                        Text(if (communityCatalogExpanded) "−" else "+", color = theme.accent, fontSize = 20.sp)
                    }
                    if (communityCatalogExpanded) {
                        Spacer(Modifier.height(8.dp))
                        Text("Добавляй только нужные источники. Публичные узлы принадлежат третьим лицам; их безопасность и доступность OnPulse не гарантирует.", color = theme.muted, fontSize = 9.sp, lineHeight = 13.sp)
                        communitySubscriptionCatalog.groupBy { it.category }.forEach { (category, entries) ->
                            Spacer(Modifier.height(10.dp))
                            Text(category.uppercase(), color = theme.accent, fontSize = 9.sp, letterSpacing = 0.8.sp, fontWeight = FontWeight.SemiBold)
                            entries.forEach { entry ->
                                Row(
                                    Modifier.fillMaxWidth().padding(top = 6.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(theme.surface.copy(alpha = 0.9f))
                                        .padding(horizontal = 8.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(Modifier.weight(1f)) {
                                        Text(entry.name, color = theme.text, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                                        Text("Автор: ${entry.author}", color = theme.muted, fontSize = 8.sp, maxLines = 2)
                                    }
                                    TextButton(
                                        onClick = { onAddSubscription(entry.url, entry.name) },
                                        enabled = entry.url !in subscriptionUrls && !isLoadingSubscription,
                                        contentPadding = PaddingValues(horizontal = 6.dp)
                                    ) {
                                        Text(if (entry.url in subscriptionUrls) "ЕСТЬ" else "ДОБАВИТЬ", color = theme.accent, fontSize = 8.sp)
                                    }
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = subscriptionName,
                    onValueChange = { subscriptionName = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    enabled = !isLoadingSubscription,
                    label = { Text(localizedText("Название группы")) },
                    placeholder = { Text(localizedText("Например, Основная")) }
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = subscriptionUrl,
                    onValueChange = { subscriptionUrl = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    enabled = !isLoadingSubscription,
                    label = { Text(localizedText("Ссылка на подписку")) },
                    placeholder = { Text("https://example.com/sub") }
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { onAddSubscription(subscriptionUrl, subscriptionName); subscriptionUrl = ""; subscriptionName = "" },
                        enabled = subscriptionUrl.isNotBlank() && !isLoadingSubscription,
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = theme.accent, contentColor = accentContentColor(theme.accent))
                    ) { Text(localizedText(if (isLoadingSubscription) "ЗАГРУЗКА…" else "ДОБАВИТЬ"), color = accentContentColor(theme.accent)) }
                    if (subscriptionCount > 0) {
                        OutlinedButton(onClick = onRefreshSubscriptions, enabled = !isLoadingSubscription) {
                            Text(localizedText("ОБНОВИТЬ"))
                        }
                    }
                }
                }
            }
        }
        val unavailableCount = testResults.values.count { !it.passed }
        if (unavailableCount > 0) {
            item(key = "delete_unavailable") {
                OutlinedButton(
                    onClick = onDeleteUnavailable,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = theme.accent)
                ) { Text("УДАЛИТЬ НЕДОСТУПНЫЕ · $unavailableCount") }
            }
        }
        if (servers.isEmpty()) {
            item(key = "servers_empty") {
                Column(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp))
                        .background(theme.surface.copy(alpha = 0.94f))
                        .border(1.dp, theme.muted.copy(alpha = 0.22f), RoundedCornerShape(22.dp))
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    DepthIcon("globe", theme.accent, Modifier.size(58.dp))
                    Spacer(Modifier.height(14.dp))
                    Text(localizedText("Пока нет серверов"), color = theme.text, fontSize = 17.sp)
                    Spacer(Modifier.height(8.dp))
                    Text(localizedText("Импортируй файл со ссылками или Base64-подпиской. Серверы сохранятся на устройстве."), color = theme.muted, fontSize = 13.sp, lineHeight = 20.sp)
                    Spacer(Modifier.height(20.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = onImport, modifier = Modifier.weight(1f), colors = ButtonDefaults.buttonColors(containerColor = theme.accent, contentColor = accentContentColor(theme.accent))) {
                            Text(localizedText("ИМПОРТ ФАЙЛА"), color = accentContentColor(theme.accent))
                        }
                        OutlinedButton(onClick = onImportClipboard, modifier = Modifier.weight(1f)) {
                            Text(localizedText("ИЗ БУФЕРА"), color = theme.accent)
                        }
                    }
                }
            }
        } else if (visibleServers.isEmpty()) {
            item(key = "servers_no_matches") {
                Text(localizedText("По этому фильтру серверов нет. Измени поиск или выбери «Все». "), color = theme.muted, fontSize = 12.sp)
            }
        } else {
            groupedServers.forEach { (groupId, groupServers) ->
                item(key = "subscription_group_$groupId") {
                    Row(
                        Modifier.fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable {
                                expandedGroups = if (groupId in expandedGroups) expandedGroups - groupId else expandedGroups + groupId
                            }
                            .background(theme.surface.copy(alpha = 0.98f))
                            .border(1.dp, theme.muted.copy(alpha = 0.24f), RoundedCornerShape(16.dp))
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        DepthIcon(if (groupId == "__local__") "server" else "globe", theme.accent, Modifier.size(38.dp))
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(subscriptionNameOverrides[groupId] ?: groupServers.firstOrNull()?.subscriptionName ?: "Локальные конфигурации", color = theme.text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            Text("${groupServers.size} серверов · ${groupServers.count { testResults[it.id]?.passed == true }} активных", color = theme.muted, fontSize = 10.sp)
                        }
                        Text(if (groupId in expandedGroups) "⌃" else "⌄", color = theme.accent, fontSize = 20.sp)
                    }
                }
                if (groupId in expandedGroups) {
                    items(groupServers.sortedWith(
                        compareByDescending<ServerConfig> { it.id in favoriteServerIds }
                            .thenByDescending { testResults[it.id]?.passed == true }
                            .thenBy { testResults[it.id]?.averageMs ?: Long.MAX_VALUE }
                    ), key = { "server_${it.id}" }) { server ->
                        Row(
                            Modifier.fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .clickable { onServerSelected(server.id) }
                                .background(theme.surface.copy(alpha = 0.96f))
                                .border(if (server.id == selectedServerId) 1.5.dp else 1.dp, if (server.id == selectedServerId) theme.accent else theme.muted.copy(alpha = 0.2f), RoundedCornerShape(18.dp))
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            DepthIcon("server", theme.accent, Modifier.size(30.dp))
                            Spacer(Modifier.width(8.dp))
                            Column(Modifier.weight(1f)) {
                                Text(server.name + if (server.id == selectedServerId) "  ✓" else "", color = theme.text, fontSize = 12.sp, maxLines = 1)
                                Text("${server.protocol}  •  ${server.address}:${server.port}", color = theme.muted, fontSize = 9.sp, maxLines = 1)
                                val result = testResults[server.id]
                                if (result != null) {
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        if (result.averageMs == Long.MAX_VALUE) "НЕДОСТУПЕН" else "${result.averageMs} мс · ${result.detail}",
                                        color = if (result.passed) Color(0xFF3FA879) else theme.accent,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        serviceTargets.filter { it.enabled }
                                            .joinToString("  ") { target ->
                                                val state = result.serviceResults[target.name]
                                                "${target.name.take(8)} ${when (state) { true -> "✓"; false -> "×"; null -> "·" }}"
                                            },
                                        color = theme.muted,
                                        fontSize = 10.sp
                                    )
                                } else {
                                    Text(localizedText("ЕЩЁ НЕ ПРОВЕРЕН"), color = theme.muted, fontSize = 9.sp)
                                }
                            }
                            TextButton(
                                onClick = { serverRenameDraft = server.name; pendingServerRename = server },
                                contentPadding = PaddingValues(horizontal = 4.dp),
                                modifier = Modifier.widthIn(min = 30.dp)
                            ) {
                                Text("✎", color = theme.muted, fontSize = 16.sp)
                            }
                            TextButton(
                                onClick = { toggleFavorite(server.id) },
                                contentPadding = PaddingValues(horizontal = 4.dp),
                                modifier = Modifier.widthIn(min = 30.dp)
                            ) {
                                Text(if (server.id in favoriteServerIds) "★" else "☆", color = if (server.id in favoriteServerIds) theme.accent else theme.muted, fontSize = 17.sp)
                            }
                            TextButton(
                                onClick = {
                                    val share = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_TEXT, server.raw)
                                    }
                                    context.startActivity(Intent.createChooser(share, shareServerTitle))
                                },
                                contentPadding = PaddingValues(horizontal = 4.dp),
                                modifier = Modifier.widthIn(min = 30.dp)
                            ) {
                                Text("↗", color = theme.muted, fontSize = 16.sp)
                            }
                            TextButton(
                                onClick = { pendingServerRemoval = server },
                                contentPadding = PaddingValues(horizontal = 5.dp),
                                modifier = Modifier.widthIn(min = 30.dp)
                            ) {
                                Text("×", color = theme.muted, fontSize = 18.sp)
                            }
                        }
                    }
                }
            }
            item(key = "servers_import_more") {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = onImport, modifier = Modifier.weight(1f), colors = ButtonDefaults.buttonColors(containerColor = theme.accent, contentColor = accentContentColor(theme.accent))) {
                        Text(localizedText("ИЗ ФАЙЛА"), color = accentContentColor(theme.accent))
                    }
                    OutlinedButton(onClick = onImportClipboard, modifier = Modifier.weight(1f)) {
                        Text(localizedText("ИЗ БУФЕРА"), color = theme.accent)
                    }
                }
            }
        }
        if (importMessage != null) {
            item(key = "servers_import_message") {
                Text(localizedRuntimeMessage(importMessage), color = theme.muted, fontSize = 12.sp, lineHeight = 18.sp)
            }
        }
    }
}

@Composable
private fun ServiceChecksPanel(
    theme: PulseTheme,
    targets: List<ServiceCheckTarget>,
    onTargetsChange: (List<ServiceCheckTarget>) -> Unit,
    speedFilterEnabled: Boolean,
    minimumDownloadMbps: Double,
    onSpeedFilterEnabledChange: (Boolean) -> Unit,
    onMinimumDownloadMbpsChange: (Double) -> Unit
) {
    var customName by remember { mutableStateOf("") }
    var customUrl by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    Column(Modifier.fillMaxWidth()) {
        Text(localizedText("СЕРВИСЫ ПРОВЕРКИ"), color = theme.text, fontSize = 22.sp, letterSpacing = 1.5.sp)
        Spacer(Modifier.height(7.dp))
        Text(localizedText("Выбери сайты для проверки через VPN. Сервер допускается к Auto, только если проходят все включённые проверки."), color = theme.muted, fontSize = 12.sp, lineHeight = 18.sp)
        Spacer(Modifier.height(14.dp))
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
                .background(theme.surface.copy(alpha = 0.96f))
                .border(1.dp, theme.muted.copy(alpha = 0.18f), RoundedCornerShape(14.dp))
                .padding(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("ОТБОР ПО ПРОПУСКНОЙ СПОСОБНОСТИ СЕРВЕРОВ", color = theme.text, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    Text("В Auto попадут только серверы, достигшие выбранной скорости скачивания.", color = theme.muted, fontSize = 9.sp, lineHeight = 13.sp)
                }
                Switch(checked = speedFilterEnabled, onCheckedChange = onSpeedFilterEnabledChange)
            }
            if (speedFilterEnabled) {
                Spacer(Modifier.height(7.dp))
                Text("МИНИМУМ СКОРОСТИ СКАЧИВАНИЯ", color = theme.muted, fontSize = 9.sp)
                Spacer(Modifier.height(5.dp))
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    listOf(listOf(1.0, 3.0, 5.0), listOf(10.0, 20.0)).forEach { rowValues ->
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            rowValues.forEach { value ->
                                FilterChip(
                                    selected = minimumDownloadMbps == value,
                                    onClick = { onMinimumDownloadMbpsChange(value) },
                                    label = { Text("${value.toInt()} Мбит", fontSize = 9.sp) }
                                )
                            }
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(14.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("ВКЛЮЧЕНО: ${targets.count { it.enabled }} ИЗ ${targets.size}", color = theme.accent, fontSize = 10.sp, letterSpacing = 1.sp)
            TextButton(onClick = { onTargetsChange(targets.map { it.copy(enabled = true) }) }) {
                Text(localizedText("ВЫБРАТЬ ВСЁ"), color = theme.accent, fontSize = 10.sp)
            }
        }
        fun applyPreset(names: Set<String>) {
            onTargetsChange(targets.map { target ->
                if (target.custom) target else target.copy(enabled = target.name in names)
            })
        }
        Column(verticalArrangement = Arrangement.spacedBy(0.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(onClick = { applyPreset(setOf("Telegram", "YouTube", "ChatGPT", "Gemini")) }, modifier = Modifier.weight(1f)) { Text(localizedText("БАЗОВЫЕ"), fontSize = 9.sp, color = theme.accent) }
                TextButton(onClick = { applyPreset(setOf("Яндекс Маркет", "Ozon", "Wildberries", "Avito", "Мегамаркет", "DNS", "AliExpress")) }, modifier = Modifier.weight(1f)) { Text(localizedText("МАГАЗИНЫ"), fontSize = 9.sp, color = theme.accent) }
                TextButton(onClick = { applyPreset(setOf("ВКонтакте", "VK Видео", "TikTok", "Instagram", "Facebook", "X", "Reddit")) }, modifier = Modifier.weight(1f)) { Text(localizedText("СОЦСЕТИ"), fontSize = 9.sp, color = theme.accent) }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(onClick = { applyPreset(setOf("YouTube", "VK Видео", "Netflix", "Spotify", "Twitch", "RuTube")) }, modifier = Modifier.weight(1f)) { Text(localizedText("ВИДЕО / МУЗЫКА"), fontSize = 9.sp, color = theme.accent) }
                TextButton(onClick = { onTargetsChange(targets.map { it.copy(enabled = false) }) }, modifier = Modifier.weight(1f)) { Text(localizedText("ОТКЛЮЧИТЬ ВСЁ"), fontSize = 9.sp, color = theme.muted) }
            }
        }
        targets.forEach { target ->
            Row(
                Modifier.fillMaxWidth().padding(vertical = 4.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(theme.surface.copy(alpha = 0.96f))
                    .border(1.dp, theme.muted.copy(alpha = 0.18f), RoundedCornerShape(14.dp))
                    .padding(horizontal = 12.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(target.name, color = theme.text, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                    Text(target.url, color = theme.muted, fontSize = 9.sp, maxLines = 1)
                }
                if (target.custom) {
                    TextButton(onClick = { onTargetsChange(targets.filterNot { it == target }) }) {
                        Text(localizedText("УДАЛИТЬ"), color = theme.accent, fontSize = 9.sp)
                    }
                }
                Switch(
                    checked = target.enabled,
                    onCheckedChange = { enabled ->
                        onTargetsChange(targets.map { if (it == target) it.copy(enabled = enabled) else it })
                    }
                )
            }
        }
        Spacer(Modifier.height(14.dp))
        Text(localizedText("ДОБАВИТЬ СВОЙ САЙТ"), color = theme.text, fontSize = 12.sp, letterSpacing = 1.sp)
        Spacer(Modifier.height(7.dp))
        OutlinedTextField(
            value = customName,
            onValueChange = { customName = it; error = null },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            label = { Text(localizedText("Название")) },
            placeholder = { Text(localizedText("Например, мой сервис")) }
        )
        Spacer(Modifier.height(7.dp))
        OutlinedTextField(
            value = customUrl,
            onValueChange = { customUrl = it; error = null },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            label = { Text(localizedText("HTTPS-адрес")) },
            placeholder = { Text("https://example.com/") }
        )
        if (error != null) {
            Spacer(Modifier.height(5.dp))
            Text(localizedRuntimeMessage(error.orEmpty()), color = theme.accent, fontSize = 11.sp)
        }
        Spacer(Modifier.height(8.dp))
        Button(
            onClick = {
                val name = customName.trim()
                val url = customUrl.trim()
                val parsed = runCatching { URL(url) }.getOrNull()
                when {
                    name.isBlank() || name.length > 32 -> error = "Укажи название до 32 символов."
                    parsed == null || parsed.protocol != "https" || parsed.host.isBlank() -> error = "Нужна корректная HTTPS-ссылка."
                    targets.any { it.name.equals(name, true) || it.url.equals(url, true) } -> error = "Такой сервис уже добавлен."
                    targets.count { it.custom } >= 30 -> error = "Можно добавить не более 30 собственных сервисов."
                    else -> {
                        onTargetsChange(targets + ServiceCheckTarget(name, url, enabled = true, custom = true))
                        customName = ""
                        customUrl = ""
                        error = null
                    }
                }
            },
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = theme.accent, contentColor = accentContentColor(theme.accent))
        ) { Text(localizedText("ДОБАВИТЬ СЕРВИС"), color = accentContentColor(theme.accent)) }
        Spacer(Modifier.height(6.dp))
        Text(localizedText("Проверка отправляет HTTP GET-запрос через тестируемый сервер. Ответы 2xx–4xx считаются доступностью сайта: например, защита сайта может вернуть 403, но соединение с ним работает."), color = theme.muted, fontSize = 10.sp, lineHeight = 15.sp)
    }
}

@Composable
private fun RoutingPanel(theme: PulseTheme, mode: String, selectedPackages: Set<String>, apps: List<SplitTunnelApp>, onModeChange: (String, Set<String>) -> Unit, probeUrl: String, onProbeUrlChange: (String) -> Unit) {
    Column(Modifier.fillMaxWidth().padding(top = 24.dp)) {
        Text(localizedText("МАРШРУТИЗАЦИЯ"), color = theme.text, fontSize = 22.sp, letterSpacing = 1.5.sp)
        Text(localizedText("Какие приложения направлять через VPN."), color = theme.muted, fontSize = 12.sp)
        Spacer(Modifier.height(18.dp))
        SplitTunnelPanel(theme, mode, selectedPackages, apps, onModeChange)
        Spacer(Modifier.height(24.dp))
        ProbeTargetPanel(theme, probeUrl, onProbeUrlChange)
    }
}

@Composable
private fun SplitTunnelPanel(
    theme: PulseTheme,
    mode: String,
    selectedPackages: Set<String>,
    apps: List<SplitTunnelApp>,
    onChange: (String, Set<String>) -> Unit
) {
    var search by remember { mutableStateOf("") }
    var modeWarning by remember { mutableStateOf<String?>(null) }
    var appsExpanded by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxWidth()) {
        Text("SPLIT TUNNEL", color = theme.text, fontSize = 22.sp, letterSpacing = 1.5.sp)
        Spacer(Modifier.height(6.dp))
        Text(localizedText("Выбери, какие приложения используют VPN. Изменения применятся при следующем подключении."), color = theme.muted, fontSize = 12.sp, lineHeight = 18.sp)
        Spacer(Modifier.height(12.dp))
        listOf(
            "all" to "Все приложения через VPN",
            "selected" to "Только выбранные через VPN",
            "excluded" to "Все через VPN, кроме выбранных"
        ).forEach { (value, label) ->
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                    .background(theme.surface).padding(horizontal = 10.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RadioButton(selected = mode == value, onClick = {
                    if (value == "selected" && selectedPackages.isEmpty()) {
                        modeWarning = "Сначала выбери хотя бы одно приложение ниже."
                    } else {
                        modeWarning = null
                        onChange(value, selectedPackages)
                    }
                })
                Text(label, color = theme.text, fontSize = 12.sp)
            }
            Spacer(Modifier.height(5.dp))
        }
        if (modeWarning != null) {
            Text(modeWarning.orEmpty(), color = Color(0xFFE0A64E), fontSize = 11.sp)
        }
        Spacer(Modifier.height(8.dp))
        TextButton(
            onClick = { appsExpanded = !appsExpanded },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                if (appsExpanded) "СКРЫТЬ СПИСОК ПРИЛОЖЕНИЙ" else "ВЫБРАТЬ ПРИЛОЖЕНИЯ · ${selectedPackages.size}",
                color = theme.accent,
                fontSize = 11.sp
            )
        }
        if (appsExpanded) {
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                label = { Text(localizedText("Найти приложение")) },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = theme.text, unfocusedTextColor = theme.text,
                    focusedBorderColor = theme.accent, unfocusedBorderColor = theme.muted,
                    focusedLabelColor = theme.accent, unfocusedLabelColor = theme.muted
                )
            )
            Spacer(Modifier.height(8.dp))
            Column(
                Modifier.fillMaxWidth().heightIn(max = 360.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                apps.filter { it.label.contains(search, ignoreCase = true) || it.packageName.contains(search, ignoreCase = true) }
                    .forEach { app ->
                        Row(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp))
                                .background(theme.surface.copy(alpha = 0.9f))
                                .clickable {
                                    val updated = selectedPackages.toMutableSet()
                                    if (!updated.add(app.packageName)) updated.remove(app.packageName)
                                    onChange(mode, updated)
                                }.padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = app.packageName in selectedPackages,
                                onCheckedChange = { checked ->
                                    val updated = selectedPackages.toMutableSet()
                                    if (checked) updated.add(app.packageName) else updated.remove(app.packageName)
                                    onChange(mode, updated)
                                }
                            )
                            Column(Modifier.weight(1f)) {
                                Text(app.label, color = theme.text, fontSize = 12.sp)
                                Text(app.packageName, color = theme.muted, fontSize = 9.sp, maxLines = 1)
                            }
                        }
                    }
            }
        }
    }
}

@Composable
private fun ProbeTargetPanel(
    theme: PulseTheme,
    url: String,
    onUrlChange: (String) -> Unit
) {
    var draft by remember(url) { mutableStateOf(url) }
    var error by remember { mutableStateOf<String?>(null) }
    Column(Modifier.fillMaxWidth()) {
        Text(localizedText("АДРЕС ПРОВЕРКИ ПИНГА"), color = theme.text, fontSize = 18.sp, letterSpacing = 1.1.sp)
        Spacer(Modifier.height(6.dp))
        Text(localizedText("Этот HTTPS-адрес проверяется через каждый сервер и участвует в расчёте задержки."), color = theme.muted, fontSize = 12.sp, lineHeight = 18.sp)
        Spacer(Modifier.height(10.dp))
        OutlinedTextField(
            value = draft,
            onValueChange = { draft = it; error = null },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            label = { Text("HTTPS URL") },
            placeholder = { Text("https://www.gstatic.com/generate_204") },
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = theme.text, unfocusedTextColor = theme.text,
                focusedBorderColor = theme.accent, unfocusedBorderColor = theme.muted,
                focusedLabelColor = theme.accent, unfocusedLabelColor = theme.muted
            )
        )
        if (error != null) Text(error.orEmpty(), color = Color(0xFFE05A62), fontSize = 11.sp)
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = {
                val parsed = runCatching { java.net.URL(draft.trim()) }.getOrNull()
                if (parsed == null || parsed.protocol != "https" || parsed.host.isBlank()) {
                    error = "Укажи корректный HTTPS-адрес"
                } else {
                    val normalized = parsed.toString()
                    draft = normalized
                    onUrlChange(normalized)
                    error = null
                }
            }, colors = ButtonDefaults.buttonColors(containerColor = theme.accent, contentColor = accentContentColor(theme.accent))) {
                Text(localizedText("СОХРАНИТЬ"))
            }
            TextButton(onClick = {
                draft = "https://www.gstatic.com/generate_204"
                onUrlChange(draft)
                error = null
            }) { Text(localizedText("СБРОСИТЬ"), color = theme.muted) }
        }
    }
}


@Composable
private fun ThemePanel(
    theme: PulseTheme,
    selected: Int,
    onSelect: (Int) -> Unit,
    customAccentHex: String,
    onCustomAccentHexChange: (String) -> Unit,
    hasWallpaper: Boolean,
    onPickWallpaper: () -> Unit,
    onResetWallpaper: () -> Unit,
    languageCode: String,
    languagePreference: String,
    onLanguageChange: (String) -> Unit
) {
    var languageExpanded by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxWidth().padding(top = 24.dp)) {
        Text(localizedText("ЯЗЫК ПРИЛОЖЕНИЯ"), color = theme.text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 1.2.sp)
        Spacer(Modifier.height(8.dp))
        Box {
            OutlinedButton(onClick = { languageExpanded = true }, modifier = Modifier.fillMaxWidth()) {
                Text(
                    if (languagePreference == "system") localizedText("Системный язык")
                    else onPulseLanguageName(languageCode),
                    color = theme.text
                )
            }
            DropdownMenu(expanded = languageExpanded, onDismissRequest = { languageExpanded = false }) {
                listOf(
                    "system" to localizedText("Системный язык"),
                    "ru" to "Русский",
                    "en" to "English",
                    "de" to "Deutsch",
                    "tr" to "Türkçe"
                ).forEach { (code, label) ->
                    DropdownMenuItem(
                        text = { Text(label) },
                        onClick = { onLanguageChange(code); languageExpanded = false }
                    )
                }
            }
        }
        Spacer(Modifier.height(20.dp))
        Text(localizedText("ОФОРМЛЕНИЕ"), color = theme.text, fontSize = 22.sp, letterSpacing = 2.sp)
        Spacer(Modifier.height(8.dp))
        Text(localizedText("Выбери цвет интерфейса"), color = theme.muted, fontSize = 13.sp)
        Spacer(Modifier.height(20.dp))
        themes.forEachIndexed { index, item ->
            Row(
                Modifier.fillMaxWidth().padding(vertical = 6.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .clickable { onSelect(index) }
                    .background(item.surface)
                    .border(if (selected == index) 2.dp else 1.dp, if (selected == index) item.accent else item.muted.copy(alpha = 0.2f), RoundedCornerShape(18.dp))
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(Modifier.size(34.dp).shadow(7.dp, CircleShape).clip(CircleShape).background(Brush.linearGradient(listOf(Color.White.copy(alpha = 0.28f), item.accent, item.surface))).border(1.dp, Color.White.copy(alpha = 0.18f), CircleShape))
                Spacer(Modifier.width(14.dp))
                Text(item.name, color = item.text, modifier = Modifier.weight(1f), fontSize = 13.sp)
                Text(if (selected == index) "ВЫБРАНО" else "ПРИМЕНИТЬ", color = item.accent, fontSize = 10.sp)
                Spacer(Modifier.width(8.dp))
                TextButton(onClick = { onSelect(index) }) { Text("›", color = item.accent, fontSize = 24.sp) }
            }
        }
        Spacer(Modifier.height(18.dp))
        Text(localizedText("СВОЙ ЦВЕТ АКЦЕНТА"), color = theme.text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 1.2.sp)
        Spacer(Modifier.height(6.dp))
        Text(localizedText("Введи любой HEX-цвет — кнопки, индикаторы и подсветка плавно изменят оттенок."), color = theme.muted, fontSize = 11.sp, lineHeight = 16.sp)
        Spacer(Modifier.height(10.dp))
        OutlinedTextField(
            value = customAccentHex,
            onValueChange = { value ->
                val normalized = value.uppercase().filter { it.isDigit() || it in 'A'..'F' || it == '#' }.take(9)
                onCustomAccentHexChange(normalized)
            },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            label = { Text("HEX, например #E0444E") },
            leadingIcon = {
                Box(
                    Modifier.size(22.dp).clip(CircleShape)
                        .background(colorFromHex(customAccentHex, theme.accent))
                )
            }
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
            listOf("#E0444E", "#FF7A3D", "#F2C94C", "#65C98A", "#36C9C0", "#55A9FF", "#78A6A1", "#F06BCB", "#F4F4F5").forEach { hex ->
                Box(
                    Modifier.weight(1f).aspectRatio(1f).clip(CircleShape)
                        .background(colorFromHex(hex, theme.accent))
                        .border(if (customAccentHex.equals(hex, true)) 2.dp else 1.dp,
                            if (customAccentHex.equals(hex, true)) theme.text else Color.White.copy(alpha = 0.22f),
                            CircleShape)
                        .clickable { onCustomAccentHexChange(hex) }
                )
            }
        }
        Spacer(Modifier.height(22.dp))
        Text(localizedText("ФОНОВОЕ ИЗОБРАЖЕНИЕ"), color = theme.text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 1.2.sp)
        Spacer(Modifier.height(6.dp))
        Text(
            if (hasWallpaper) "Своё изображение установлено. Оно сохранится после перезапуска приложения."
            else "Выбери фото или изображение из галереи. OnPulse затемнит его, чтобы текст и кнопки оставались читаемыми.",
            color = theme.muted, fontSize = 11.sp, lineHeight = 16.sp
        )
        Spacer(Modifier.height(10.dp))
        Button(onClick = onPickWallpaper, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = theme.accent, contentColor = accentContentColor(theme.accent))) {
            Text(if (hasWallpaper) "ИЗМЕНИТЬ ФОН" else "ВЫБРАТЬ ФОН ИЗ ГАЛЕРЕИ", color = accentContentColor(theme.accent))
        }
        if (hasWallpaper) {
            TextButton(onClick = onResetWallpaper, modifier = Modifier.fillMaxWidth()) {
                Text(localizedText("СБРОСИТЬ ФОН"), color = theme.accent)
            }
        }
        Spacer(Modifier.height(10.dp))
        Text(localizedText("Готовые темы можно оставить как основу и менять цвет акцента отдельно."), color = theme.muted, fontSize = 11.sp)
    }
}

 

@Composable
private fun DepthIcon(glyph: String, accent: Color, modifier: Modifier = Modifier) {
    Box(
        modifier
            .shadow(10.dp, RoundedCornerShape(15.dp))
            .clip(RoundedCornerShape(15.dp))
            .background(Brush.linearGradient(listOf(Color(0xFF3B4149), Color(0xFF20242A), Color(0xFF101216))))
            .border(1.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(15.dp)),
        contentAlignment = Alignment.Center
    ) {
        Canvas(Modifier.fillMaxSize().padding(8.dp)) {
            val c = Color(0xFFF4F5F6)
            val sw = 2.2.dp.toPx()
            val w = size.width
            val h = size.height
            val x = w * 0.5f
            val y = h * 0.5f
            fun line(x1: Float, y1: Float, x2: Float, y2: Float) {
                drawLine(c, Offset(x1, y1), Offset(x2, y2), sw, cap = StrokeCap.Round)
            }
            when (glyph) {
                "home" -> {
                    val p = androidx.compose.ui.graphics.Path().apply {
                        moveTo(w * .12f, h * .46f); lineTo(x, h * .12f); lineTo(w * .88f, h * .46f)
                        moveTo(w * .24f, h * .42f); lineTo(w * .24f, h * .88f); lineTo(w * .76f, h * .88f); lineTo(w * .76f, h * .42f)
                        moveTo(w * .44f, h * .88f); lineTo(w * .44f, h * .62f); lineTo(w * .58f, h * .62f); lineTo(w * .58f, h * .88f)
                    }
                    drawPath(p, c, style = Stroke(sw, cap = StrokeCap.Round, join = androidx.compose.ui.graphics.StrokeJoin.Round))
                }
                "servers", "server" -> {
                    repeat(3) { i ->
                        val top = h * (.12f + i * .29f)
                        drawRoundRect(c, Offset(w * .13f, top), androidx.compose.ui.geometry.Size(w * .74f, h * .22f), androidx.compose.ui.geometry.CornerRadius(4.dp.toPx()), style = Stroke(sw))
                        drawCircle(accent, w * .045f, Offset(w * .25f, top + h * .11f))
                        line(w * .40f, top + h * .11f, w * .75f, top + h * .11f)
                    }
                }
                "route" -> {
                    line(w * .12f, h * .50f, w * .88f, h * .50f)
                    drawCircle(accent, w * .17f, Offset(w * .20f, h * .50f))
                    drawCircle(c, w * .17f, Offset(w * .80f, h * .50f))
                    line(w * .20f, h * .30f, w * .80f, h * .70f)
                }
                "stats" -> {
                    line(w * .12f, h * .88f, w * .90f, h * .88f)
                    line(w * .12f, h * .88f, w * .12f, h * .12f)
                    drawRoundRect(accent, Offset(w * .25f, h * .55f), androidx.compose.ui.geometry.Size(w * .13f, h * .33f), androidx.compose.ui.geometry.CornerRadius(3.dp.toPx()))
                    drawRoundRect(c, Offset(w * .47f, h * .34f), androidx.compose.ui.geometry.Size(w * .13f, h * .54f), androidx.compose.ui.geometry.CornerRadius(3.dp.toPx()))
                    drawRoundRect(accent, Offset(w * .69f, h * .17f), androidx.compose.ui.geometry.Size(w * .13f, h * .71f), androidx.compose.ui.geometry.CornerRadius(3.dp.toPx()))
                }
                "settings" -> {
                    drawCircle(c, w * .29f, Offset(x, y), style = Stroke(sw))
                    drawCircle(accent, w * .10f, Offset(x, y), style = Stroke(sw))
                    for (i in 0 until 8) {
                        val angle = Math.toRadians(i * 45.0)
                        val r1 = w * .34f; val r2 = w * .46f
                        line(x + kotlin.math.cos(angle).toFloat() * r1, y + kotlin.math.sin(angle).toFloat() * r1,
                            x + kotlin.math.cos(angle).toFloat() * r2, y + kotlin.math.sin(angle).toFloat() * r2)
                    }
                }
                "pulse" -> {
                    val p = androidx.compose.ui.graphics.Path().apply {
                        moveTo(w * .06f, h * .54f); lineTo(w * .28f, h * .54f); lineTo(w * .40f, h * .24f)
                        lineTo(w * .55f, h * .79f); lineTo(w * .68f, h * .43f); lineTo(w * .78f, h * .54f); lineTo(w * .94f, h * .54f)
                    }
                    drawPath(p, accent, style = Stroke(sw * 1.35f, cap = StrokeCap.Round, join = androidx.compose.ui.graphics.StrokeJoin.Round))
                }
                "globe" -> {
                    drawCircle(c, w * .39f, Offset(x, y), style = Stroke(sw))
                    drawOval(c, Offset(w * .31f, h * .11f), androidx.compose.ui.geometry.Size(w * .38f, h * .78f), style = Stroke(sw))
                    line(w * .13f, y, w * .87f, y)
                    drawArc(c, 0f, 180f, false, Offset(w * .16f, h * .25f), androidx.compose.ui.geometry.Size(w * .68f, h * .25f), style = Stroke(sw))
                    drawArc(c, 180f, 180f, false, Offset(w * .16f, h * .50f), androidx.compose.ui.geometry.Size(w * .68f, h * .25f), style = Stroke(sw))
                }
                else -> {
                    drawCircle(accent, w * .11f, Offset(x, y), style = Stroke(sw))
                    drawCircle(c, w * .08f, Offset(w * .18f, h * .22f), style = Stroke(sw))
                    drawCircle(c, w * .08f, Offset(w * .82f, h * .22f), style = Stroke(sw))
                    drawCircle(c, w * .08f, Offset(w * .18f, h * .78f), style = Stroke(sw))
                    drawCircle(c, w * .08f, Offset(w * .82f, h * .78f), style = Stroke(sw))
                    line(w * .25f, h * .27f, w * .43f, h * .43f); line(w * .75f, h * .27f, w * .57f, h * .43f)
                    line(w * .25f, h * .73f, w * .43f, h * .57f); line(w * .75f, h * .73f, w * .57f, h * .57f)
                }
            }
        }
        Canvas(Modifier.fillMaxSize()) {
            drawRoundRect(
                brush = Brush.linearGradient(listOf(Color.White.copy(alpha = 0.13f), Color.Transparent)),
                size = size,
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(15.dp.toPx())
            )
            drawCircle(
                brush = Brush.radialGradient(listOf(accent.copy(alpha = 0.22f), Color.Transparent)),
                radius = size.minDimension * 0.58f,
                center = Offset(size.width * 0.5f, size.height * 0.82f)
            )
        }
    }
}

@Composable
private fun PowerGlyph(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val stroke = 4.dp.toPx()
        val diameter = size.minDimension * 0.72f
        val left = (size.width - diameter) / 2f
        val top = (size.height - diameter) / 2f
        drawArc(
            color = color,
            startAngle = 135f,
            sweepAngle = 270f,
            useCenter = false,
            topLeft = Offset(left, top),
            size = androidx.compose.ui.geometry.Size(diameter, diameter),
            style = Stroke(width = stroke, cap = StrokeCap.Round)
        )
        drawLine(
            color = color,
            start = Offset(size.width / 2f, top - size.height * 0.03f),
            end = Offset(size.width / 2f, size.height * 0.47f),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )
    }
}
