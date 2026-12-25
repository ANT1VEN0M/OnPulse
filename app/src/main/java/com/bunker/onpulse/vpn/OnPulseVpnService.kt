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
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicLong
import java.util.concurrent.ScheduledFuture
import java.util.concurrent.TimeUnit
import androidx.core.app.NotificationCompat
import com.bunker.onpulse.DiagnosticsLog

class OnPulseVpnService : VpnService() {
    companion object {
        const val ACTION_START = "com.bunker.onpulse.vpn.START"
        const val ACTION_STOP = "com.bunker.onpulse.vpn.STOP"
        const val EXTRA_CONFIG = "config_raw"
        private const val CHANNEL_ID = "onpulse_vpn"
        private const val NOTIFICATION_ID = 4101
        private const val PREFS_NAME = "onpulse_vpn_service"
        private const val KEY_LAST_CONFIG = "last_active_config"
        private const val HEALTH_CHECK_INTERVAL_SECONDS = 15L
        private const val HEALTH_FAILURE_THRESHOLD = 2
    }

    private var tun: ParcelFileDescriptor? = null
    private var engineStarted = false
    private val lock = Any()
    // Latest command wins: a delayed START must never resurrect a tunnel after STOP.
    private val commandGeneration = AtomicLong(0L)
    private val healthExecutor = Executors.newSingleThreadScheduledExecutor()
    private var healthTask: ScheduledFuture<*>? = null
    private var consecutiveEngineMisses = 0
    private var healthProblemReported = false

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        DiagnosticsLog.info("VPN_SERVICE", "onStartCommand action=${intent?.action ?: "null"} startId=$startId")
        if (intent?.action == ACTION_STOP) {
            VpnStatus.setEngineBusy(true)
            val generation = synchronized(commandGeneration) {
                commandGeneration.incrementAndGet()
            }
            Thread { stopTunnel(generation, startId) }.start()
            return START_NOT_STICKY
        }

        // Android may recreate a START_STICKY service with a null Intent after
        // process death. Restore only the last explicitly started profile.
        val raw = when {
            intent?.action == ACTION_START -> intent.getStringExtra(EXTRA_CONFIG)
            intent == null -> getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
                .getString(KEY_LAST_CONFIG, null)
            else -> null
        }

        if (raw.isNullOrBlank()) {
            VpnStatus.update("Не выбрана конфигурация", false)
            stopSelf(startId)
            return START_NOT_STICKY
        }

        VpnStatus.setEngineBusy(true)
        val generation = synchronized(commandGeneration) {
            val next = commandGeneration.incrementAndGet()
            getSharedPreferences(PREFS_NAME, MODE_PRIVATE).edit()
                .putString(KEY_LAST_CONFIG, raw)
                .apply()
            next
        }

        createNotificationChannel()
        startForeground(NOTIFICATION_ID, buildNotification("Запуск VPN…"))
        Thread { startTunnel(raw, generation, startId) }.start()
        return START_STICKY
    }

    private fun startTunnel(raw: String, generation: Long, startId: Int) {
        DiagnosticsLog.info("VPN_SERVICE", "startTunnel entered generation=$generation startId=$startId")
        XrayEngine.withLifecycleLock {
            synchronized(lock) {
            if (generation != commandGeneration.get()) return
            // A scan may have briefly released the shared busy flag while this
            // START waited for the lifecycle lock. Reassert ownership here.
            VpnStatus.setEngineBusy(true)
            if (engineStarted) {
                VpnStatus.setEngineBusy(false)
                return
            }
            try {
                // A previous probe executor may still own SOCKS connections even
                // when native Xray reports stopped. Never start the user tunnel
                // until every old probe task and executor has fully drained.
                check(!ServerTester.hasPendingProbeWorkers()) {
                    "Потоки предыдущей проверки ещё завершаются. Запуск VPN временно заблокирован."
                }
                // A previous stop may have timed out while native Xray was still alive.
                // Retry cleanup before creating another TUN session.
                if (runCatching { XrayEngine.isRunning() }.getOrDefault(false)) {
                    XrayEngine.stop()
                    check(!XrayEngine.isRunning()) {
                        "Предыдущий процесс Xray ещё работает; новый туннель не запускался"
                    }
                }
                DiagnosticsLog.info("VPN_SERVICE", "Preparing Android TUN and split routing")
                VpnStatus.update("Подготовка защищённого туннеля…", false)
                val builder = Builder()
                    .setSession("OnPulse")
                    .setMtu(1500)
                    .addAddress("10.111.0.1", 30)
                    .addAddress("fd00:1111:1111::1", 126)
                    .addRoute("0.0.0.0", 0)
                    .addRoute("::", 0)
                    .addDnsServer("1.1.1.1")
                    .addDnsServer("2606:4700:4700::1111")
                val splitPrefs = getSharedPreferences("onpulse_ui", MODE_PRIVATE)
                val splitMode = splitPrefs.getString("split_tunnel_mode", "all") ?: "all"
                val splitPackages = splitPrefs.getStringSet("split_tunnel_packages", emptySet())?.filter { it.isNotBlank() }.orEmpty()
                require(splitMode in setOf("all", "selected", "excluded")) { "Неизвестный режим маршрутизации: $splitMode" }
                if (splitMode == "selected") require(splitPackages.isNotEmpty()) { "Выбери приложения для режима «Только выбранные»." }
                if (splitMode != "all") splitPackages.forEach { packageName ->
                    if (splitMode == "selected") builder.addAllowedApplication(packageName)
                    else builder.addDisallowedApplication(packageName)
                }
                val descriptor = builder.establish() ?: error("Android не создал VPN-интерфейс")
                tun = descriptor
                markStage("TUN создан, fd=${descriptor.fd}")

                val config = XrayEngine.buildTunConfig(raw, descriptor.fd)
                markStage("Конфигурация TUN собрана")
                XrayEngine.validate(config)
                DiagnosticsLog.info("VPN_SERVICE", "Xray config validation passed")
                markStage("Конфигурация прошла testXray")
                XrayEngine.createSocketController(this)
                markStage("Socket controller зарегистрирован")
                markStage("Вызов runXray")
                DiagnosticsLog.info("VPN_SERVICE", "Calling native Xray start")
                XrayEngine.start(config)
                DiagnosticsLog.info("VPN_SERVICE", "Native Xray start returned")
                markStage("runXray вернулся, Xray running=true")
                check(XrayEngine.isRunning()) { "Xray остановился сразу после запуска" }

                engineStarted = true
                consecutiveEngineMisses = 0
                healthProblemReported = false
                startHealthMonitorLocked()
                markStage("Сервис отметил подключение")
                VpnStatus.setEngineBusy(false)
                VpnStatus.update("Защищённое соединение активно", true)
                updateNotification("OnPulse подключён")
            } catch (error: Throwable) {
                DiagnosticsLog.error("VPN_SERVICE", "Tunnel start failed", error)
                Log.e("OnPulse-VPN", "Tunnel start failed", error)
                stopHealthMonitorLocked()
                val probeWorkersPending = ServerTester.hasPendingProbeWorkers()
                val cleanupError = if (probeWorkersPending) {
                    IllegalStateException("Остановка Xray отложена: потоки предыдущей проверки ещё используют SOCKS-порты")
                } else {
                    runCatching { XrayEngine.stop() }.exceptionOrNull()
                }
                VpnStatus.setEngineBusy(cleanupError != null)
                XrayEngine.detachService(this)
                runCatching { tun?.close() }
                tun = null
                engineStarted = false
                synchronized(commandGeneration) {
                    if (generation == commandGeneration.get()) {
                        getSharedPreferences(PREFS_NAME, MODE_PRIVATE).edit()
                            .remove(KEY_LAST_CONFIG)
                            .apply()
                    }
                }
                val failedStage = getSharedPreferences("onpulse_diagnostics", MODE_PRIVATE)
                    .getString("last_stage", "этап не определён") ?: "этап не определён"
                VpnStatus.update(
                    "Ошибка запуска · этап: $failedStage · ${error.message ?: "неизвестная ошибка"}",
                    false
                )
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelfResult(startId)
            }
            }
        }
    }

    /**
     * Checks only the native Xray process state. It deliberately does not send
     * test traffic or restart the engine: probes can loop through the VPN and
     * repeated native restarts have caused instability on some devices.
     */
    private fun startHealthMonitorLocked() {
        stopHealthMonitorLocked()
        healthTask = healthExecutor.scheduleWithFixedDelay(
            { checkEngineHealth() },
            HEALTH_CHECK_INTERVAL_SECONDS,
            HEALTH_CHECK_INTERVAL_SECONDS,
            TimeUnit.SECONDS
        )
    }

    private fun stopHealthMonitorLocked() {
        healthTask?.cancel(false)
        healthTask = null
        consecutiveEngineMisses = 0
        healthProblemReported = false
    }

    private fun checkEngineHealth() {
        XrayEngine.withLifecycleLock {
            synchronized(lock) {
            if (!engineStarted) return
            val running = runCatching { XrayEngine.isRunning() }
                .onFailure { Log.w("OnPulse-VPN", "Xray health check failed", it) }
                .getOrDefault(false)

            if (running) {
                consecutiveEngineMisses = 0
                if (healthProblemReported) {
                    healthProblemReported = false
                    VpnStatus.update("Защищённое соединение восстановлено", true)
                    updateNotification("OnPulse подключён")
                    Log.i("OnPulse-VPN", "Xray health recovered")
                }
                return
            }

            consecutiveEngineMisses++
            Log.w("OnPulse-VPN", "Xray health miss $consecutiveEngineMisses/$HEALTH_FAILURE_THRESHOLD")
            if (consecutiveEngineMisses >= HEALTH_FAILURE_THRESHOLD && !healthProblemReported) {
                healthProblemReported = true
                VpnStatus.update("VPN запущен, но Xray не отвечает", false)
                updateNotification("Проблема с VPN-соединением")
            }
            }
        }
    }

    private fun markStage(stage: String) {
        DiagnosticsLog.info("VPN_STAGE", stage)
        getSharedPreferences("onpulse_diagnostics", MODE_PRIVATE).edit()
            .putString("last_stage", stage)
            .putLong("last_stage_time", System.currentTimeMillis())
            .commit()
        Log.i("OnPulse-VPN", "STAGE: $stage")
    }

    private fun stopTunnel(expectedGeneration: Long? = null, startId: Int? = null) {
        DiagnosticsLog.info("VPN_SERVICE", "stopTunnel entered generation=${expectedGeneration ?: "destroy/revoke"} startId=$startId")
        if (expectedGeneration == null) {
            synchronized(commandGeneration) { commandGeneration.incrementAndGet() }
        }
        XrayEngine.withLifecycleLock {
            synchronized(lock) {
            if (expectedGeneration != null && expectedGeneration != commandGeneration.get()) return
            stopHealthMonitorLocked()
            synchronized(commandGeneration) {
                if (expectedGeneration == null || expectedGeneration == commandGeneration.get()) {
                    getSharedPreferences(PREFS_NAME, MODE_PRIVATE).edit()
                        .remove(KEY_LAST_CONFIG)
                        .apply()
                }
            }
            val stopError = runCatching { XrayEngine.stop() }.exceptionOrNull()
            if (stopError != null) {
                DiagnosticsLog.error("VPN_SERVICE", "Xray did not confirm shutdown", stopError)
                Log.e("OnPulse-VPN", "Xray did not confirm shutdown", stopError)
            }
            XrayEngine.detachService(this)
            engineStarted = false
            runCatching { tun?.close() }
            tun = null
            // A failed native stop must keep the engine locked. Otherwise the UI
            // can launch a probe batch while the previous Xray is still alive,
            // which makes every server look dead on the next scan.
            VpnStatus.setEngineBusy(stopError != null)
            DiagnosticsLog.info("VPN_SERVICE", "Stop completed; confirmed=${stopError == null}")
            VpnStatus.update(
                if (stopError == null) "VPN отключён"
                else "Ошибка остановки Xray: ${stopError.message ?: "процесс не подтвердил остановку"}. Повторное подключение и проверка заблокированы.",
                false
            )
            stopForeground(STOP_FOREGROUND_REMOVE)
            if (startId != null) stopSelfResult(startId) else stopSelf()
            }
        }
    }

    override fun onRevoke() {
        stopTunnel()
        super.onRevoke()
    }

    override fun onDestroy() {
        if (engineStarted || tun != null) stopTunnel()
        synchronized(lock) { stopHealthMonitorLocked() }
        healthExecutor.shutdownNow()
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
