package com.chargeguard.app.service

import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.Worker
import androidx.work.WorkerParameters
import com.chargeguard.app.data.ChargeGuardPrefs
import java.util.concurrent.TimeUnit

/**
 * Periodic 15-minute watchdog that restarts [ChargingMonitorService]
 * if the user's Background Safety Monitor toggle is ON and the service is not running.
 */
class MonitorWatchdogWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : Worker(appContext, workerParams) {

    override fun doWork(): Result {
        val prefs = ChargeGuardPrefs(applicationContext)
        if (prefs.backgroundMonitorEnabled && !ChargingMonitorService.isRunning) {
            val serviceIntent = Intent(applicationContext, ChargingMonitorService::class.java).apply {
                putExtra(ChargingMonitorService.EXTRA_OVERHEAT_ENABLED, prefs.overheatEnabled)
                putExtra(ChargingMonitorService.EXTRA_OVERHEAT_SOUND, prefs.overheatSoundEnabled)
                putExtra(ChargingMonitorService.EXTRA_CHARGE_LIMIT_ENABLED, prefs.chargeLimitEnabled)
                putExtra(ChargingMonitorService.EXTRA_TARGET_LIMIT, prefs.targetLimitPercent)
            }
            ContextCompat.startForegroundService(applicationContext, serviceIntent)
        }
        return Result.success()
    }

    companion object {
        private const val WORK_NAME = "chargeguard_monitor_watchdog"

        fun schedule(context: Context) {
            val request = PeriodicWorkRequestBuilder<MonitorWatchdogWorker>(
                15,
                TimeUnit.MINUTES
            ).build()

            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        }

        fun cancel(context: Context) {
            WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME)
        }
    }
}
