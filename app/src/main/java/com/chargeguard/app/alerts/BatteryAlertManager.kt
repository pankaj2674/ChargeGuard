package com.chargeguard.app.alerts

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.Ringtone
import android.media.RingtoneManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.chargeguard.app.MainActivity
import com.chargeguard.app.model.BatteryState

/**
 * Manages battery safety notifications and optional alarm/sound alerts:
 * - Overheating Alert when temperature >= 42.0°C
 * - Charge Limit Alarm when battery reaches user-configured target (e.g., 80%, 90%, 100%)
 */
class BatteryAlertManager(private val context: Context) {

    private val notificationManager =
        context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

    private var activeRingtone: Ringtone? = null
    private var overheatAlertSent = false
    private var chargeLimitAlertSent = false

    init {
        createChannels()
    }

    private fun createChannels() {
        val overheatChannel = NotificationChannel(
            CHANNEL_OVERHEAT,
            "Overheating Alerts",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Alerts when battery temperature reaches 42°C or higher"
        }

        val chargeLimitChannel = NotificationChannel(
            CHANNEL_CHARGE_LIMIT,
            "Charge Limit Alarm",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Alerts when battery reaches your target charge limit"
        }

        notificationManager.createNotificationChannel(overheatChannel)
        notificationManager.createNotificationChannel(chargeLimitChannel)
    }

    fun evaluate(
        state: BatteryState,
        overheatEnabled: Boolean,
        overheatSoundEnabled: Boolean,
        chargeLimitEnabled: Boolean,
        targetLimitPercent: Int
    ) {
        // 1. Overheating check (>= 42.0°C, reset below 40.5°C)
        if (overheatEnabled && state.temperatureCelsius >= OVERHEAT_THRESHOLD_C) {
            if (!overheatAlertSent) {
                overheatAlertSent = true
                sendOverheatNotification(state.temperatureCelsius)
                if (overheatSoundEnabled) {
                    playAlertSound(isAlarm = false)
                }
            }
        } else if (state.temperatureCelsius < OVERHEAT_RESET_C) {
            overheatAlertSent = false
        }

        // 2. Charge Limit check
        if (chargeLimitEnabled && state.isCharging && state.percentage >= targetLimitPercent) {
            if (!chargeLimitAlertSent) {
                chargeLimitAlertSent = true
                sendChargeLimitNotification(state.percentage, targetLimitPercent)
                playAlertSound(isAlarm = true)
            }
        } else if (!state.isCharging || state.percentage < targetLimitPercent - 2) {
            chargeLimitAlertSent = false
        }
    }

    fun stopAlarm() {
        try {
            activeRingtone?.stop()
        } catch (_: Exception) {
        }
        activeRingtone = null
    }

    fun isAlarmPlaying(): Boolean = activeRingtone?.isPlaying == true

    private fun playAlertSound(isAlarm: Boolean) {
        stopAlarm()
        val uri = if (isAlarm) {
            RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        } else {
            RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        }
        val ringtone = RingtoneManager.getRingtone(context, uri) ?: return
        ringtone.audioAttributes = AudioAttributes.Builder()
            .setUsage(if (isAlarm) AudioAttributes.USAGE_ALARM else AudioAttributes.USAGE_NOTIFICATION)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        ringtone.play()
        activeRingtone = ringtone
    }

    private fun sendOverheatNotification(tempC: Float) {
        if (!hasNotificationPermission()) return
        val intent = Intent(context, MainActivity::class.java)
        val pendingIntent = PendingIntent.getActivity(
            context,
            101,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_OVERHEAT)
            .setSmallIcon(android.R.drawable.ic_dialog_alert)
            .setContentTitle("Battery Overheating (${String.format("%.1f", tempC)}°C)")
            .setContentText("Battery temperature crossed 42°C. Consider unplugging or cooling your device.")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()

        NotificationManagerCompat.from(context).notify(NOTIFY_OVERHEAT_ID, notification)
    }

    private fun sendChargeLimitNotification(currentPercent: Int, targetPercent: Int) {
        if (!hasNotificationPermission()) return
        val intent = Intent(context, MainActivity::class.java)
        val pendingIntent = PendingIntent.getActivity(
            context,
            102,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_CHARGE_LIMIT)
            .setSmallIcon(android.R.drawable.ic_lock_idle_charging)
            .setContentTitle("Charge Limit Reached ($currentPercent%)")
            .setContentText("Target of $targetPercent% reached. Unplug your charger to preserve battery health.")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()

        NotificationManagerCompat.from(context).notify(NOTIFY_CHARGE_LIMIT_ID, notification)
    }

    private fun hasNotificationPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    companion object {
        const val OVERHEAT_THRESHOLD_C = 42.0f
        private const val OVERHEAT_RESET_C = 40.5f

        private const val CHANNEL_OVERHEAT = "chargeguard_overheat"
        private const val CHANNEL_CHARGE_LIMIT = "chargeguard_charge_limit"
        private const val NOTIFY_OVERHEAT_ID = 1001
        private const val NOTIFY_CHARGE_LIMIT_ID = 1002
    }
}
