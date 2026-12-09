package com.bunker.onpulse

import android.app.Activity
import android.net.VpnService
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
    private val vpnPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            permissionGranted = result.resultCode == Activity.RESULT_OK
            message = if (permissionGranted) "Разрешение Android получено. Движок ещё не запущен." else "Разрешение VPN не выдано"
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
        setContent {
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
                message = message,
                onVpnAction = ::requestVpnPermission
            )
        }
    }

    private fun requestVpnPermission() {
        val intent = VpnService.prepare(this)
        if (intent != null) vpnPermissionLauncher.launch(intent)
        else {
            permissionGranted = true
            message = "Разрешение Android получено. Движок ещё не запущен."
        }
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
    message: String,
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
                painter = painterResource(id = R.drawable.onpulse_background),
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
                    Box(Modifier.size(48.dp).clip(CircleShape).background(theme.accentSoft), contentAlignment = Alignment.Center) {
                        Text("◈", color = theme.accent, fontSize = 28.sp)
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text("OnPulse", color = theme.text, fontSize = 29.sp, fontWeight = FontWeight.Light)
                        Text("BUNKER NETWORK", color = theme.accent, fontSize = 10.sp, letterSpacing = 3.sp)
                    }
                    TextButton(onClick = { onTabSelected(3) }, contentPadding = PaddingValues(8.dp)) {
                        Text("⚙", color = theme.text, fontSize = 25.sp)
                    }
                }
                Spacer(Modifier.height(22.dp))
                Box(Modifier.weight(1f).fillMaxWidth()) {
                    Column(
                        Modifier.fillMaxSize().verticalScroll(rememberScrollState())
                    ) {
                        when (selectedTab) {
                            0 -> HomeContent(theme, permissionGranted, message, onVpnAction)
                            1 -> SimplePanel(theme, "СЕРВЕРЫ", "Список серверов появится после подключения формата конфигураций.", "Импорт конфигураций")
                            2 -> SimplePanel(theme, "СТАТИСТИКА", "Здесь появятся скорость, трафик и время соединения.", "Статистика появится после подключения")
                            else -> ThemePanel(theme, selectedTheme, onThemeSelected)
                        }
                        Spacer(Modifier.height(20.dp))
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
                    listOf("⌂" to "Главная", "▤" to "Серверы", "▥" to "Статистика", "▦" to "Ещё").forEachIndexed { index, pair ->
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.weight(1f)
                        ) {
                            TextButton(onClick = { onTabSelected(index) }, contentPadding = PaddingValues(2.dp)) {
                                Text(pair.first, color = if (selectedTab == index) theme.accent else theme.muted, fontSize = 23.sp)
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
private fun HomeContent(theme: PulseTheme, permissionGranted: Boolean, message: String, onVpnAction: () -> Unit) {
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Spacer(Modifier.height(8.dp))
        Box(
            Modifier.size(210.dp).clip(CircleShape)
                .background(Brush.radialGradient(listOf(theme.accentSoft, theme.surface, theme.background)))
                .border(2.dp, theme.accent.copy(alpha = 0.85f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                PowerGlyph(theme.accent, Modifier.size(76.dp))
                Text("НЕ ПОДКЛЮЧЕНО", color = theme.text, fontSize = 13.sp, letterSpacing = 1.sp)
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
            Text("⬡", color = theme.accent, fontSize = 28.sp)
            Spacer(Modifier.width(14.dp))
            Text(message, color = theme.muted, fontSize = 13.sp, modifier = Modifier.weight(1f))
            Text("›", color = theme.muted, fontSize = 28.sp)
        }
        Spacer(Modifier.height(20.dp))
        Button(
            onClick = onVpnAction,
            modifier = Modifier.fillMaxWidth(0.82f).height(62.dp),
            shape = RoundedCornerShape(50),
            colors = ButtonDefaults.buttonColors(containerColor = theme.accent)
        ) {
            Text(if (permissionGranted) "VPN РАЗРЕШЁН" else "РАЗРЕШИТЬ VPN", color = Color.White, fontSize = 15.sp, letterSpacing = 1.sp)
        }
        Spacer(Modifier.height(12.dp))
        Text("Подключение станет доступно после интеграции движка.", color = theme.muted, fontSize = 11.sp)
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
                Text(if (title == "СЕРВЕРЫ") "◎" else "▥", color = theme.accent, fontSize = 38.sp)
                Spacer(Modifier.height(14.dp))
                Text(subtitle, color = theme.muted, fontSize = 14.sp, lineHeight = 22.sp)
                Spacer(Modifier.height(18.dp))
                Text(hint.uppercase(), color = theme.accent, fontSize = 10.sp, letterSpacing = 1.4.sp)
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
                Box(Modifier.size(34.dp).clip(CircleShape).background(item.accent))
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
