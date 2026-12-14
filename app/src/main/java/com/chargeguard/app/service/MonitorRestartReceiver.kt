package com.chargeguard.app.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import com.chargeguard.app.data.ChargeGuardPrefs

/**
 * Restarts [ChargingMonitorService] if it was killed by the system,
 * on device boot, or when a charger is connected—provided the user's
 * Background Safety Monitor toggle is enabled.
 */
class MonitorRestartReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        if (action != Intent.ACTION_BOOT_COMPLETED &&
            action != Intent.ACTION_POWER_CONNECTED &&
            action != ACTION_RESTART_MONITOR
        ) {
            return
        }

        val prefs = ChargeGuardPrefs(context)
        if (!prefs.backgroundMonitorEnabled || ChargingMonitorService.isRunning) {
            return
        }

        val serviceIntent = Intent(context, ChargingMonitorService::class.java).apply {
            putExtra(ChargingMonitorService.EXTRA_OVERHEAT_ENABLED, prefs.overheatEnabled)
            putExtra(ChargingMonitorService.EXTRA_OVERHEAT_SOUND, prefs.overheatSoundEnabled)
            putExtra(ChargingMonitorService.EXTRA_CHARGE_LIMIT_ENABLED, prefs.chargeLimitEnabled)
            putExtra(ChargingMonitorService.EXTRA_TARGET_LIMIT, prefs.targetLimitPercent)
        }
        ContextCompat.startForegroundService(context, serviceIntent)
    }

    companion object {
        const val ACTION_RESTART_MONITOR = "com.chargeguard.app.ACTION_RESTART_MONITOR"
    }
}
