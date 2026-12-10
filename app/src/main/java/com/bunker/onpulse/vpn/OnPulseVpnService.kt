package com.bunker.onpulse.vpn

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Intent
import android.net.VpnService
import android.os.Build
import android.os.ParcelFileDescriptor
import android.util.Log
import java.net.HttpURLConnection
import java.net.URL
import androidx.core.app.NotificationCompat

class OnPulseVpnService : VpnService() {
    companion object {
        const val ACTION_START = "com.bunker.onpulse.vpn.START"
        const val ACTION_STOP = "com.bunker.onpulse.vpn.STOP"
        const val EXTRA_CONFIG = "config_raw"
        private const val CHANNEL_ID = "onpulse_vpn"
        private const val NOTIFICATION_ID = 4101
    }

    private var tun: ParcelFileDescriptor? = null
    private var engineStarted = false
    private val lock = Any()

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopTunnel()
                return START_NOT_STICKY
            }
            ACTION_START -> {
                val raw = intent.getStringExtra(EXTRA_CONFIG)
                if (raw.isNullOrBlank()) {
                    VpnStatus.update("Не выбрана конфигурация", false)
                    stopSelf(startId)
                    return START_NOT_STICKY
                }
                createNotificationChannel()
                startForeground(NOTIFICATION_ID, buildNotification("Запуск VPN…"))
                Thread { startTunnel(raw) }.start()
            }
        }
        return START_NOT_STICKY
    }

    private fun startTunnel(raw: String) {
        synchronized(lock) {
            if (engineStarted) return
            try {
                VpnStatus.update("Подготовка защищённого туннеля…", false)
                val descriptor = Builder()
                    .setSession("OnPulse")
                    .setMtu(1500)
                    .addAddress("10.111.0.1", 30)
                    .addAddress("fd00:1111:1111::1", 126)
                    .addRoute("0.0.0.0", 0)
                    .addRoute("::", 0)
                    .addDnsServer("1.1.1.1")
                    .addDnsServer("2606:4700:4700::1111")
                    .establish() ?: error("Android не создал VPN-интерфейс")
                tun = descriptor
                markStage("TUN создан, fd=${descriptor.fd}")

                val config = XrayEngine.buildTunConfig(raw, descriptor.fd)
                markStage("Конфигурация TUN собрана")
                XrayEngine.validate(config)
                markStage("Конфигурация прошла testXray")
                XrayEngine.createSocketController(this)
                markStage("Socket controller зарегистрирован")
                markStage("Вызов runXray")
                XrayEngine.start(config)
                markStage("runXray вернулся, Xray running=true")
                // Do not issue an HTTP request from the VPN startup path.
                // Keep startup isolated from Android's network stack while diagnosing
                // the native SIGABRT observed immediately after runXray.
                check(XrayEngine.isRunning()) { "Xray остановился сразу после запуска" }

                engineStarted = true
                markStage("Сервис отметил подключение")
                VpnStatus.update("Защищённое соединение активно", true)
                updateNotification("OnPulse подключён")
            } catch (error: Throwable) {
                Log.e("OnPulse-VPN", "Tunnel start failed", error)
                runCatching { XrayEngine.stop() }
                XrayEngine.detachService(this)
                runCatching { tun?.close() }
                tun = null
                engineStarted = false
                VpnStatus.update("Ошибка запуска: ${error.message ?: "неизвестная ошибка"}", false)
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
            }
        }
    }

    private fun markStage(stage: String) {
        getSharedPreferences("onpulse_diagnostics", MODE_PRIVATE).edit()
            .putString("last_stage", stage)
            .putLong("last_stage_time", System.currentTimeMillis())
            .commit()
        Log.i("OnPulse-VPN", "STAGE: $stage")
    }

    private fun verifyTunnelConnectivity() {
        val connection = (URL("https://web.telegram.org/").openConnection() as HttpURLConnection)
        try {
            connection.requestMethod = "GET"
            connection.connectTimeout = 8000
            connection.readTimeout = 8000
            connection.instanceFollowRedirects = false
            connection.setRequestProperty("User-Agent", "OnPulse-Android/1.0")
            val code = connection.responseCode
            check(code in 200..399) { "VPN-туннель поднялся, но проверка трафика вернула HTTP $code" }
            Log.i("OnPulse-VPN", "Tunnel traffic verified: HTTP $code")
        } finally {
            connection.disconnect()
        }
    }

    private fun stopTunnel() {
        synchronized(lock) {
            runCatching { XrayEngine.stop() }
            XrayEngine.detachService(this)
            engineStarted = false
            runCatching { tun?.close() }
            tun = null
            VpnStatus.update("VPN отключён", false)
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
        }
    }

    override fun onRevoke() {
        stopTunnel()
        super.onRevoke()
    }

    override fun onDestroy() {
        if (engineStarted || tun != null) stopTunnel()
        super.onDestroy()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(CHANNEL_ID, "OnPulse VPN", NotificationManager.IMPORTANCE_LOW)
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
    }

    private fun buildNotification(text: String): Notification {
        val stopIntent = Intent(this, OnPulseVpnService::class.java).setAction(ACTION_STOP)
        val stopPending = PendingIntent.getService(
            this, 0, stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_sys_warning)
            .setContentTitle("OnPulse")
            .setContentText(text)
            .setOngoing(true)
            .addAction(0, "Отключить", stopPending)
            .build()
    }

    private fun updateNotification(text: String) {
        getSystemService(NotificationManager::class.java).notify(NOTIFICATION_ID, buildNotification(text))
    }
}
