package com.bunker.onpulse

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.content.pm.PackageManager
import androidx.core.content.FileProvider
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

private const val ONPULSE_UPDATE_MANIFEST =
    "https://raw.githubusercontent.com/ANT1VEN0M/OnPulse/main/version.json"

private data class OnPulseRelease(
    val versionName: String,
    val versionCode: Long,
    val downloadUrl: String,
    val sha256: String,
    val notes: String
)

private sealed interface UpdateState {
    data object Checking : UpdateState
    data object Current : UpdateState
    data class Available(val release: OnPulseRelease) : UpdateState
    data class Downloading(val release: OnPulseRelease, val message: String) : UpdateState
    data class Ready(val release: OnPulseRelease, val apk: File) : UpdateState
    data class Failed(val message: String) : UpdateState
}

private fun readInstalledVersion(context: Context): Long {
    val info = if (Build.VERSION.SDK_INT >= 33) {
        context.packageManager.getPackageInfo(context.packageName, PackageManager.PackageInfoFlags.of(0))
    } else {
        @Suppress("DEPRECATION")
        context.packageManager.getPackageInfo(context.packageName, 0)
    }
    return if (Build.VERSION.SDK_INT >= 28) info.longVersionCode else {
        @Suppress("DEPRECATION")
        info.versionCode.toLong()
    }
}

private fun fetchReleaseManifest(): OnPulseRelease {
    val candidates = listOf(
        "https://ghfast.top/$ONPULSE_UPDATE_MANIFEST",
        "https://raw.githubusercontent.com/ANT1VEN0M/OnPulse/main/version.json",
        "https://cdn.jsdelivr.net/gh/ANT1VEN0M/OnPulse@main/version.json"
    )
    var lastError: Exception? = null
    for (candidate in candidates) {
        var connection: HttpURLConnection? = null
        try {
            connection = URL(candidate).openConnection() as HttpURLConnection
            connection.connectTimeout = 12_000
            connection.readTimeout = 18_000
            connection.instanceFollowRedirects = true
            connection.setRequestProperty("User-Agent", "OnPulse-Android-Updater")
            connection.setRequestProperty("Accept", "application/json")
            if (connection.responseCode !in 200..299) error("Сервер обновлений ответил HTTP ${connection.responseCode}")
            val body = connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            val json = JSONObject(body)
            val version = json.getString("version").trim()
            val code = json.getLong("versionCode")
            val url = json.getString("downloadUrl").trim()
            val hash = json.getString("sha256").trim().lowercase()
            require(version.isNotBlank() && code > 0) { "Некорректная версия в манифесте" }
            require(url.startsWith("https://github.com/ANT1VEN0M/OnPulse/releases/download/")) { "APK должен загружаться из официального канала OnPulse" }
            require(hash.matches(Regex("[a-f0-9]{64}"))) { "В манифесте отсутствует корректная SHA-256 сумма APK" }
            return OnPulseRelease(version, code, url, hash, json.optString("releaseNotes", ""))
        } catch (e: Exception) {
            lastError = e
        } finally {
            connection?.disconnect()
        }
    }
    throw lastError ?: IllegalStateException("Не удалось получить сведения об обновлении")
}

private fun downloadVerifiedApk(context: Context, release: OnPulseRelease): File {
    val urls = listOf(
        "https://ghfast.top/${release.downloadUrl}",
        "https://ghproxy.net/${release.downloadUrl}",
        release.downloadUrl
    ).distinct()
    val folder = File(context.cacheDir, "updates").apply { mkdirs() }
    val target = File(folder, "onpulse-${release.versionName}.apk")
    var lastError: Exception? = null

    for (candidate in urls) {
        var connection: HttpURLConnection? = null
        val partial = File(folder, "onpulse-update.part")
        try {
            connection = URL(candidate).openConnection() as HttpURLConnection
            connection.connectTimeout = 15_000
            connection.readTimeout = 30_000
            connection.instanceFollowRedirects = true
            connection.setRequestProperty("User-Agent", "OnPulse-Android-Updater")
            if (connection.responseCode !in 200..299) error("Загрузка: HTTP ${connection.responseCode}")
            val length = connection.contentLengthLong
            require(length == -1L || length in 1..(120L * 1024L * 1024L)) { "Некорректный размер APK" }
            connection.inputStream.use { input ->
                FileOutputStream(partial).use { output ->
                    val buffer = ByteArray(64 * 1024)
                    var total = 0L
                    while (true) {
                        val count = input.read(buffer)
                        if (count < 0) break
                        total += count
                        require(total <= 120L * 1024L * 1024L) { "APK превышает допустимый размер" }
                        output.write(buffer, 0, count)
                    }
                    output.fd.sync()
                }
            }
            val digestEngine = MessageDigest.getInstance("SHA-256")
            partial.inputStream().buffered().use { input ->
                val buffer = ByteArray(64 * 1024)
                while (true) {
                    val count = input.read(buffer)
                    if (count < 0) break
                    digestEngine.update(buffer, 0, count)
                }
            }
            val digest = digestEngine.digest().joinToString("") { "%02x".format(it.toInt() and 0xff) }
            require(digest == release.sha256) { "Контрольная сумма APK не совпала. Установка отменена." }
            val archive = context.packageManager.getPackageArchiveInfo(partial.absolutePath, 0)
                ?: error("Файл не является Android-приложением")
            require(archive.packageName == context.packageName) { "APK принадлежит другому приложению" }
            val archiveVersion = if (Build.VERSION.SDK_INT >= 28) archive.longVersionCode else {
                @Suppress("DEPRECATION")
                archive.versionCode.toLong()
            }
            require(archiveVersion == release.versionCode) { "Версия APK не совпадает с манифестом" }
            if (target.exists()) target.delete()
            check(partial.renameTo(target)) { "Не удалось сохранить загруженный APK" }
            return target
        } catch (e: Exception) {
            lastError = e
            partial.delete()
        } finally {
            connection?.disconnect()
        }
    }
    throw lastError ?: IllegalStateException("Не удалось скачать APK")
}

private fun launchApkInstaller(context: Context, apk: File) {
    if (Build.VERSION.SDK_INT >= 26 && !context.packageManager.canRequestPackageInstalls()) {
        val settings = Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES)
            .setData(Uri.parse("package:${context.packageName}"))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(settings)
        return
    }
    val apkUri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", apk)
    val install = Intent(Intent.ACTION_VIEW).apply {
        setDataAndType(apkUri, "application/vnd.android.package-archive")
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    context.startActivity(install)
}

@Composable
fun UpdatePanel(theme: PulseTheme) {
    val context = LocalContext.current
    var state by remember { mutableStateOf<UpdateState>(UpdateState.Checking) }
    var checkRequest by remember { mutableIntStateOf(0) }
    val downloadingLabel = localizedText("Загружаю APK…")

    suspend fun checkUpdate() {
        state = UpdateState.Checking
        state = try {
            val release = withContext(Dispatchers.IO) { fetchReleaseManifest() }
            if (release.versionCode > readInstalledVersion(context)) UpdateState.Available(release)
            else UpdateState.Current
        } catch (e: Exception) {
            UpdateState.Failed(e.message ?: "Не удалось проверить обновления")
        }
    }

    LaunchedEffect(checkRequest) { checkUpdate() }

    Card(
        modifier = Modifier.fillMaxWidth().padding(top = 22.dp),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = theme.surface)
    ) {
        Column(Modifier.fillMaxWidth().padding(16.dp)) {
            Text(localizedText("ОБНОВЛЕНИЕ ONPULSE"), color = theme.text, fontSize = 14.sp)
            Spacer(Modifier.height(6.dp))
            Text(localizedText("Проверка новых версий и установка без удаления приложения и потери настроек."), color = theme.muted, fontSize = 11.sp)
            Spacer(Modifier.height(12.dp))
            when (val current = state) {
                UpdateState.Checking -> Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    CircularProgressIndicator(color = theme.accent, modifier = Modifier.padding(2.dp))
                    Text(localizedText("Проверяю обновления…"), color = theme.muted, fontSize = 12.sp)
                }
                UpdateState.Current -> Text(localizedText("Установлена последняя версия."), color = theme.text, fontSize = 12.sp)
                is UpdateState.Available -> {
                    Text("${localizedText("Доступна версия")} ${current.release.versionName}", color = theme.accent, fontSize = 13.sp)
                    if (current.release.notes.isNotBlank()) {
                        Spacer(Modifier.height(6.dp))
                        Text(current.release.notes, color = theme.muted, fontSize = 11.sp)
                    }
                    Spacer(Modifier.height(10.dp))
                    Button(
                        onClick = {
                            state = UpdateState.Downloading(current.release, downloadingLabel)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = theme.accent)
                    ) { Text(localizedText("СКАЧАТЬ ОБНОВЛЕНИЕ")) }
                }
                is UpdateState.Downloading -> {
                    Text(localizedRuntimeMessage(current.message), color = theme.muted, fontSize = 12.sp)
                    LaunchedEffect(current.release.versionCode) {
                        state = try {
                            val apk = withContext(Dispatchers.IO) { downloadVerifiedApk(context, current.release) }
                            UpdateState.Ready(current.release, apk)
                        } catch (e: Exception) {
                            UpdateState.Failed(e.message ?: "Не удалось загрузить обновление")
                        }
                    }
                }
                is UpdateState.Ready -> {
                    Text("${localizedText("Версия")} ${current.release.versionName} ${localizedText("загружена и проверена.")}", color = theme.text, fontSize = 12.sp)
                    Spacer(Modifier.height(8.dp))
                    Button(onClick = { runCatching { launchApkInstaller(context, current.apk) }.onFailure { state = UpdateState.Failed(it.message ?: "Не удалось открыть установщик") } }, colors = ButtonDefaults.buttonColors(containerColor = theme.accent)) {
                        Text(localizedText("УСТАНОВИТЬ ОБНОВЛЕНИЕ"))
                    }
                    Text(localizedText("Android попросит подтвердить установку. Настройки и подписки сохраняются."), color = theme.muted, fontSize = 10.sp)
                }
                is UpdateState.Failed -> {
                    Text(localizedRuntimeMessage(current.message), color = MaterialTheme.colorScheme.error, fontSize = 11.sp)
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedButton(onClick = { state = UpdateState.Checking; checkRequest++ }) {
                    Text(localizedText("ПРОВЕРИТЬ ЕЩЁ РАЗ"), color = theme.text)
                }
            }
        }
    }
}
