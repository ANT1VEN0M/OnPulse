package com.bunker.onpulse

import android.app.Activity
import android.net.VpnService
import android.net.Uri
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import com.bunker.onpulse.vpn.OnPulseVpnService
import com.bunker.onpulse.vpn.VpnStatus
import com.bunker.onpulse.vpn.ServerTester
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.layout.ContentScale

private data class PulseTheme(
    val name: String,
    val background: Color,
    val surface: Color,
    val accent: Color,
    val accentSoft: Color,
    val text: Color,
    val muted: Color
)

private val themes = listOf(
    PulseTheme("SIGNAL RED", Color(0xFF08090B), Color(0xFF17191D), Color(0xFFE0444E), Color(0xFF5B171D), Color(0xFFF4F4F5), Color(0xFF9A9DA4)),
    PulseTheme("ICE", Color(0xFF071016), Color(0xFF14232C), Color(0xFF62C8E8), Color(0xFF16485A), Color(0xFFF0F7FA), Color(0xFF91A8B2)),
    PulseTheme("STEALTH", Color(0xFF090B0A), Color(0xFF191D1A), Color(0xFF8BAA91), Color(0xFF34483A), Color(0xFFF0F3F0), Color(0xFF9BA69D)),
    PulseTheme("AMBER", Color(0xFF100D08), Color(0xFF211A11), Color(0xFFE4A64B), Color(0xFF604018), Color(0xFFFFF7EA), Color(0xFFB2A18A))
)

class MainActivity : ComponentActivity() {
    private var permissionGranted by mutableStateOf(false)
    private var message by mutableStateOf("VPN-движок ещё не подключён")
    private var importedServers by mutableStateOf<List<ServerConfig>>(emptyList())
    private var selectedServerId by mutableStateOf<String?>(null)
    private var pendingConfig: String? = null
    @Volatile private var isTestingServers = false
    private var importMessage by mutableStateOf<String?>(null)
    private val configPicker = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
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
    private val vpnPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            permissionGranted = result.resultCode == Activity.RESULT_OK
            if (permissionGranted) runAutoSelection()
            else VpnStatus.update("Разрешение VPN не выдано", false)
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
        permissionGranted = VpnService.prepare(this) == null
        importedServers = ServerConfigStore.load(getSharedPreferences("onpulse_ui", MODE_PRIVATE))
        selectedServerId = importedServers.firstOrNull()?.id
        setContent {
            val runtimeMessage by VpnStatus.message.collectAsState()
            val connected by VpnStatus.connected.collectAsState()
            var selectedTheme by remember { mutableIntStateOf(
                getSharedPreferences("onpulse_ui", MODE_PRIVATE).getInt("theme", 0).coerceIn(0, themes.lastIndex)
            ) }
            var selectedTab by remember { mutableIntStateOf(0) }
            OnPulseApp(
                theme = themes[selectedTheme],
                selectedTheme = selectedTheme,
                selectedTab = selectedTab,
                onThemeSelected = {
                    selectedTheme = it
                    getSharedPreferences("onpulse_ui", MODE_PRIVATE).edit().putInt("theme", it).apply()
                },
                onTabSelected = { selectedTab = it },
                permissionGranted = permissionGranted,
                connected = connected,
                message = runtimeMessage,
                servers = importedServers,
                selectedServerId = selectedServerId,
                onServerSelected = { selectedServerId = it },
                importMessage = importMessage,
                onImport = ::pickConfigFile,
                onVpnAction = { if (connected) stopVpn() else requestVpnPermission() }
            )
        }
    }

    private fun pickConfigFile() { configPicker.launch(arrayOf("text/*", "application/octet-stream", "application/json")) }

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

    private fun runAutoSelection() {
        if (isTestingServers) return
        val candidates = importedServers.toList()
        if (candidates.isEmpty()) {
            VpnStatus.update("Нет импортированных серверов", false)
            return
        }
        isTestingServers = true
        Thread {
            try {
                VpnStatus.update("Проверка серверов: 0/${candidates.size}", false)
                val passed = ServerTester.testAll(candidates) { status ->
                    VpnStatus.update(status, false)
                }
                val best = passed.firstOrNull { it.passed }
                if (best == null) {
                    val reason = passed.firstOrNull()?.detail ?: "Проверка не вернула результатов"
                    VpnStatus.update("Нет прошедших серверов (${passed.size}/${candidates.size}). Причина: $reason", false)
                } else {
                    selectedServerId = best.server.id
                    VpnStatus.update("Лучший сервер: ${best.server.name} · ${best.averageMs} мс. Подключение…", false)
                    startVpn(best.server.raw)
                }
            } catch (error: Throwable) {
                VpnStatus.update("Ошибка проверки: ${error.message ?: "неизвестная ошибка"}", false)
            } finally {
                isTestingServers = false
            }
        }.start()
    }

    private fun startVpn(raw: String) {
        val intent = Intent(this, OnPulseVpnService::class.java)
            .setAction(OnPulseVpnService.ACTION_START)
            .putExtra(OnPulseVpnService.EXTRA_CONFIG, raw)
        ContextCompat.startForegroundService(this, intent)
    }

    private fun stopVpn() {
        val intent = Intent(this, OnPulseVpnService::class.java).setAction(OnPulseVpnService.ACTION_STOP)
        startService(intent)
    }
}

@Composable
private fun OnPulseApp(
    theme: PulseTheme,
    selectedTheme: Int,
    selectedTab: Int,
    onThemeSelected: (Int) -> Unit,
    onTabSelected: (Int) -> Unit,
    permissionGranted: Boolean,
    connected: Boolean,
    message: String,
    servers: List<ServerConfig>,
    selectedServerId: String?,
    onServerSelected: (String) -> Unit,
    importMessage: String?,
    onImport: () -> Unit,
    onVpnAction: () -> Unit
) {
    MaterialTheme(colorScheme = darkColorScheme(
        background = theme.background,
        surface = theme.surface,
        primary = theme.accent,
        onPrimary = Color.White,
        onBackground = theme.text,
        onSurface = theme.text
    )) {
        Box(Modifier.fillMaxSize()) {
            Image(
                painter = painterResource(id = R.drawable.file_00000000f9b48210a57ad8590deb493d),
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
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
                    TextButton(onClick = { onTabSelected(3) }, contentPadding = PaddingValues(8.dp)) {
                        DepthIcon("⚙", theme.accent, Modifier.size(38.dp))
                    }
                }
                Spacer(Modifier.height(22.dp))
                Box(Modifier.weight(1f).fillMaxWidth()) {
                    if (selectedTab == 1) {
                        ServersPanel(theme, servers, selectedServerId, onServerSelected, importMessage, onImport, Modifier.fillMaxSize())
                    } else {
                        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                            when (selectedTab) {
                                0 -> HomeContent(theme, permissionGranted, connected, message, onVpnAction)
                                2 -> SimplePanel(theme, "СТАТИСТИКА", "Здесь появятся скорость, трафик и время соединения.", "Статистика появится после подключения")
                                else -> ThemePanel(theme, selectedTheme, onThemeSelected)
                            }
                            Spacer(Modifier.height(20.dp))
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp))
                        .background(theme.surface.copy(alpha = 0.98f))
                        .border(1.dp, theme.muted.copy(alpha = 0.22f), RoundedCornerShape(28.dp))
                        .padding(vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    listOf("⌂" to "Главная", "▤" to "Серверы", "▥" to "Статистика", "⚙" to "Ещё").forEachIndexed { index, pair ->
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.weight(1f)
                        ) {
                            TextButton(onClick = { onTabSelected(index) }, contentPadding = PaddingValues(2.dp)) {
                                DepthIcon(pair.first, if (selectedTab == index) theme.accent else theme.muted, Modifier.size(34.dp))
                            }
                            Text(pair.second, color = if (selectedTab == index) theme.accent else theme.muted, fontSize = 10.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeContent(theme: PulseTheme, permissionGranted: Boolean, connected: Boolean, message: String, onVpnAction: () -> Unit) {
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Spacer(Modifier.height(8.dp))
        Box(
            Modifier.size(210.dp).clip(CircleShape)
                .clickable(enabled = !message.startsWith("Проверка") && !message.contains("Подключение…")) { onVpnAction() }
                .background(Brush.radialGradient(listOf(theme.accentSoft, theme.surface, theme.background)))
                .border(2.dp, theme.accent.copy(alpha = 0.85f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                PowerGlyph(theme.accent, Modifier.size(76.dp))
                Text(if (connected) "ПОДКЛЮЧЕНО" else if (message.startsWith("Проверка")) "ПРОВЕРКА" else if (message.contains("Подключение…")) "ЗАПУСК" else "НЕ ПОДКЛЮЧЕНО", color = theme.text, fontSize = 13.sp, letterSpacing = 1.sp)
            }
        }
        Spacer(Modifier.height(14.dp))
        Text("ЗАЩИЩЁННОЕ СОЕДИНЕНИЕ", color = theme.muted, fontSize = 10.sp, letterSpacing = 2.sp)
        Spacer(Modifier.height(18.dp))
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp))
                .background(theme.surface.copy(alpha = 0.9f))
                .border(1.dp, theme.muted.copy(alpha = 0.2f), RoundedCornerShape(20.dp))
                .padding(18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            DepthIcon("⌁", theme.accent, Modifier.size(42.dp))
            Spacer(Modifier.width(14.dp))
            Text(message, color = theme.muted, fontSize = 13.sp, modifier = Modifier.weight(1f))
            Text("›", color = theme.muted, fontSize = 28.sp)
        }
        Spacer(Modifier.height(20.dp))
        Text(
            if (connected) "Нажми на круг, чтобы отключиться."
            else "Нажми на круг: тест серверов и автоматическое подключение.",
            color = theme.muted,
            fontSize = 11.sp,
            lineHeight = 17.sp
        )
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
                DepthIcon(if (title == "СЕРВЕРЫ") "◎" else "▥", theme.accent, Modifier.size(58.dp))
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
    importMessage: String?,
    onImport: () -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(top = 30.dp, bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item(key = "servers_title") {
            Text("СЕРВЕРЫ", color = theme.text, fontSize = 22.sp, letterSpacing = 2.sp)
        }
        item(key = "servers_count") {
            Text("СОХРАНЕНО: ${servers.size}", color = theme.muted, fontSize = 11.sp, letterSpacing = 1.5.sp)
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
                    DepthIcon("◎", theme.accent, Modifier.size(58.dp))
                    Spacer(Modifier.height(14.dp))
                    Text("Пока нет серверов", color = theme.text, fontSize = 17.sp)
                    Spacer(Modifier.height(8.dp))
                    Text("Импортируй файл со ссылками или Base64-подпиской. Серверы сохранятся на устройстве.", color = theme.muted, fontSize = 13.sp, lineHeight = 20.sp)
                    Spacer(Modifier.height(20.dp))
                    Button(onClick = onImport, colors = ButtonDefaults.buttonColors(containerColor = theme.accent)) {
                        Text("ИМПОРТ КОНФИГУРАЦИЙ", color = Color.White)
                    }
                }
            }
        } else {
            items(servers, key = { it.id }) { server ->
                Row(
                    Modifier.fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .clickable { onServerSelected(server.id) }
                        .background(theme.surface.copy(alpha = 0.96f))
                        .border(if (server.id == selectedServerId) 1.5.dp else 1.dp, if (server.id == selectedServerId) theme.accent else theme.muted.copy(alpha = 0.2f), RoundedCornerShape(18.dp))
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    DepthIcon("◈", theme.accent, Modifier.size(42.dp))
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(server.name + if (server.id == selectedServerId) "  ✓" else "", color = theme.text, fontSize = 14.sp, maxLines = 1)
                        Spacer(Modifier.height(4.dp))
                        Text("${server.protocol}  •  ${server.address}:${server.port}", color = theme.muted, fontSize = 11.sp, maxLines = 1)
                    }
                }
            }
            item(key = "servers_import_more") {
                Button(onClick = onImport, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = theme.accent)) {
                    Text("ДОБАВИТЬ КОНФИГУРАЦИИ", color = Color.White)
                }
            }
        }
        if (importMessage != null) {
            item(key = "servers_import_message") {
                Text(importMessage, color = theme.muted, fontSize = 12.sp, lineHeight = 18.sp)
            }
        }
    }
}

@Composable
private fun ThemePanel(theme: PulseTheme, selected: Int, onSelect: (Int) -> Unit) {
    Column(Modifier.fillMaxWidth().padding(top = 24.dp)) {
        Text("ОФОРМЛЕНИЕ", color = theme.text, fontSize = 22.sp, letterSpacing = 2.sp)
        Spacer(Modifier.height(8.dp))
        Text("Выбери цвет интерфейса", color = theme.muted, fontSize = 13.sp)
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
        Spacer(Modifier.height(10.dp))
        Text("Темы: Signal Red · Ice · Stealth · Amber", color = theme.muted, fontSize = 11.sp)
    }
}

 

@Composable
private fun DepthIcon(glyph: String, accent: Color, modifier: Modifier = Modifier) {
    Box(
        modifier
            .shadow(9.dp, RoundedCornerShape(13.dp))
            .clip(RoundedCornerShape(13.dp))
            .background(Brush.linearGradient(listOf(Color(0xFF454A52), Color(0xFF202329), Color(0xFF101216))))
            .border(1.dp, Color.White.copy(alpha = 0.20f), RoundedCornerShape(13.dp)),
        contentAlignment = Alignment.Center
    ) {
        Canvas(Modifier.fillMaxSize()) {
            drawRoundRect(
                brush = Brush.linearGradient(
                    listOf(Color.White.copy(alpha = 0.20f), Color.Transparent),
                    start = Offset.Zero,
                    end = Offset(size.width, size.height * 0.72f)
                ),
                size = size,
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(13.dp.toPx())
            )
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(accent.copy(alpha = 0.24f), Color.Transparent),
                    center = Offset(size.width * 0.5f, size.height * 0.78f),
                    radius = size.minDimension * 0.58f
                ),
                radius = size.minDimension * 0.58f,
                center = Offset(size.width * 0.5f, size.height * 0.78f)
            )
        }
        Text(
            text = glyph,
            color = Color.White,
            fontSize = if (glyph.length > 1) 15.sp else 21.sp,
            fontWeight = FontWeight.SemiBold
        )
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
