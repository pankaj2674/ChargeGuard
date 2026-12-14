package com.chargeguard.app.service

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.IBinder
import android.os.SystemClock
import androidx.core.app.NotificationCompat
import com.chargeguard.app.MainActivity
import com.chargeguard.app.alerts.BatteryAlertManager
import com.chargeguard.app.data.ChargeGuardPrefs
import com.chargeguard.app.monitor.BatteryMonitor
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * Optional Foreground Service for keeping overheat and charge-limit safety alerts
 * active while the app is in the background.
 */
class ChargingMonitorService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var batteryMonitor: BatteryMonitor
    private lateinit var alertManager: BatteryAlertManager
    private lateinit var prefs: ChargeGuardPrefs

    private var overheatEnabled = true
    private var overheatSoundEnabled = true
    private var chargeLimitEnabled = false
    private var targetLimitPercent = 80

    override fun onCreate() {
        super.onCreate()
        isRunning = true
        createServiceChannel()
        prefs = ChargeGuardPrefs(this)
        overheatEnabled = prefs.overheatEnabled
        overheatSoundEnabled = prefs.overheatSoundEnabled
        chargeLimitEnabled = prefs.chargeLimitEnabled
        targetLimitPercent = prefs.targetLimitPercent

        batteryMonitor = BatteryMonitor(this)
        alertManager = BatteryAlertManager(this)
        batteryMonitor.start()

        serviceScope.launch {
            batteryMonitor.state.collect { state ->
                alertManager.evaluate(
                    state = state,
                    overheatEnabled = overheatEnabled,
                    overheatSoundEnabled = overheatSoundEnabled,
                    chargeLimitEnabled = chargeLimitEnabled,
                    targetLimitPercent = targetLimitPercent
                )
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        intent?.let {
            overheatEnabled = it.getBooleanExtra(EXTRA_OVERHEAT_ENABLED, overheatEnabled)
            overheatSoundEnabled = it.getBooleanExtra(EXTRA_OVERHEAT_SOUND, overheatSoundEnabled)
            chargeLimitEnabled = it.getBooleanExtra(EXTRA_CHARGE_LIMIT_ENABLED, chargeLimitEnabled)
            targetLimitPercent = it.getIntExtra(EXTRA_TARGET_LIMIT, targetLimitPercent)
        }

        val openAppIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_lock_idle_charging)
            .setContentTitle("ChargeGuard Safety Monitor Active")
            .setContentText("Monitoring battery temperature & charge limit")
            .setOngoing(true)
            .setContentIntent(openAppIntent)
            .build()

        startForeground(NOTIFICATION_ID, notification)
        return START_STICKY
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        super.onTaskRemoved(rootIntent)
        if (::prefs.isInitialized && prefs.backgroundMonitorEnabled) {
            sendRestartBroadcast()
        }
    }

    override fun onDestroy() {
        isRunning = false
        batteryMonitor.stop()
        alertManager.stopAlarm()
        serviceScope.cancel()
        if (::prefs.isInitialized && prefs.backgroundMonitorEnabled) {
            sendRestartBroadcast()
        }
        super.onDestroy()
    }

    private fun sendRestartBroadcast() {
        val restartIntent = Intent(this, MonitorRestartReceiver::class.java).apply {
            action = MonitorRestartReceiver.ACTION_RESTART_MONITOR
        }
        sendBroadcast(restartIntent)

        val pendingIntent = PendingIntent.getBroadcast(
            this,
            RESTART_ALARM_REQUEST_CODE,
            restartIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val alarmManager = getSystemService(Context.ALARM_SERVICE) as AlarmManager
        alarmManager.setAndAllowWhileIdle(
            AlarmManager.ELAPSED_REALTIME_WAKEUP,
            SystemClock.elapsedRealtime() + RESTART_DELAY_MS,
            pendingIntent
        )
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun createServiceChannel() {
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Background Safety Monitor",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Keeps ChargeGuard safety alerts active in the background"
        }
        manager.createNotificationChannel(channel)
    }

    companion object {
        @Volatile
        var isRunning: Boolean = false
            private set

        const val EXTRA_OVERHEAT_ENABLED = "overheat_enabled"
        const val EXTRA_OVERHEAT_SOUND = "overheat_sound"
        const val EXTRA_CHARGE_LIMIT_ENABLED = "charge_limit_enabled"
        const val EXTRA_TARGET_LIMIT = "target_limit"

        private const val CHANNEL_ID = "chargeguard_monitor_service"
        private const val NOTIFICATION_ID = 2001
        private const val RESTART_ALARM_REQUEST_CODE = 2002
        private const val RESTART_DELAY_MS = 5_000L
    }
}
