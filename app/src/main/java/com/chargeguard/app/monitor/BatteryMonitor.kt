package com.chargeguard.app.monitor

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import com.chargeguard.app.model.BatteryHealthStatus
import com.chargeguard.app.model.BatteryState
import com.chargeguard.app.model.ChargingStatus
import com.chargeguard.app.model.PlugType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.abs

/**
 * Monitors real-time battery metrics using [BatteryManager] and [Intent.ACTION_BATTERY_CHANGED].
 * Normalizes device-specific current units (microamperes vs milliamperes).
 */
class BatteryMonitor(private val context: Context) {

    private val batteryManager =
        context.getSystemService(Context.BATTERY_SERVICE) as BatteryManager

    private val _state = MutableStateFlow(BatteryState())
    val state: StateFlow<BatteryState> = _state.asStateFlow()

    private var lastBatteryIntent: Intent? = null
    private var isStarted = false

    private val handler = Handler(Looper.getMainLooper())
    private val currentRefreshRunnable = object : Runnable {
        override fun run() {
            if (!isStarted) return
            lastBatteryIntent?.let { updateStateFromIntent(it) }
            handler.postDelayed(this, REFRESH_INTERVAL_MS)
        }
    }

    private val batteryReceiver = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context?, intent: Intent?) {
            if (intent?.action == Intent.ACTION_BATTERY_CHANGED) {
                lastBatteryIntent = intent
                updateStateFromIntent(intent)
            }
        }
    }

    fun start() {
        if (isStarted) return
        isStarted = true
        val filter = IntentFilter(Intent.ACTION_BATTERY_CHANGED)
        val stickyIntent = context.registerReceiver(batteryReceiver, filter)
        if (stickyIntent != null) {
            lastBatteryIntent = stickyIntent
            updateStateFromIntent(stickyIntent)
        }
        handler.postDelayed(currentRefreshRunnable, REFRESH_INTERVAL_MS)
    }

    fun stop() {
        if (!isStarted) return
        isStarted = false
        handler.removeCallbacks(currentRefreshRunnable)
        try {
            context.unregisterReceiver(batteryReceiver)
        } catch (_: IllegalArgumentException) {
            // Receiver was already unregistered
        }
    }

    private fun updateStateFromIntent(intent: Intent) {
        val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
        val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100)
        val percentage = if (level >= 0 && scale > 0) (level * 100) / scale else 0

        val statusInt = intent.getIntExtra(BatteryManager.EXTRA_STATUS, BatteryManager.BATTERY_STATUS_UNKNOWN)
        val status = mapStatus(statusInt)

        val pluggedInt = intent.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0)
        val plugType = mapPlugType(pluggedInt)

        val voltageMv = intent.getIntExtra(BatteryManager.EXTRA_VOLTAGE, 0)
        val voltageVolts = voltageMv / 1000f

        val tempTenths = intent.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0)
        val temperatureCelsius = tempTenths / 10f

        val healthInt = intent.getIntExtra(BatteryManager.EXTRA_HEALTH, BatteryManager.BATTERY_HEALTH_UNKNOWN)
        val health = mapHealth(healthInt)

        val technology = intent.getStringExtra(BatteryManager.EXTRA_TECHNOLOGY) ?: "Unknown"

        val currentMa = readNormalizedCurrentMa(isCharging = status == ChargingStatus.CHARGING)
        val powerWatts = voltageVolts * (currentMa / 1000f)
        val estimatedMinutes = if (status == ChargingStatus.CHARGING) {
            estimateChargeTimeMinutes(percentage, currentMa)
        } else {
            null
        }

        _state.value = BatteryState(
            percentage = percentage,
            status = status,
            plugType = plugType,
            voltageVolts = voltageVolts,
            currentMa = currentMa,
            powerWatts = powerWatts,
            temperatureCelsius = temperatureCelsius,
            health = health,
            technology = technology,
            estimatedChargeTimeMinutes = estimatedMinutes
        )
    }

    /**
     * Reads [BatteryManager.BATTERY_PROPERTY_CURRENT_NOW] and normalizes microamperes vs milliamperes.
     * Some OEMs report negative values while charging and positive while discharging, or vice versa.
     * When charging, we return the absolute magnitude in mA.
     */
    private fun readNormalizedCurrentMa(isCharging: Boolean): Float {
        val raw = batteryManager.getIntProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW)
        if (raw == Int.MIN_VALUE || raw == 0) return 0f

        val normalizedMa = if (abs(raw) > 10_000) {
            raw / 1000f
        } else {
            raw.toFloat()
        }

        return if (isCharging) abs(normalizedMa) else normalizedMa
    }

    private fun estimateChargeTimeMinutes(percentage: Int, currentMa: Float): Long? {
        if (percentage >= 100) return 0L

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val remainingMs = batteryManager.computeChargeTimeRemaining()
            if (remainingMs > 0) {
                return (remainingMs / 60_000L).coerceAtLeast(1L)
            }
        }

        if (currentMa <= 50f) return null
        val remainingMah = ((100 - percentage) / 100f) * TYPICAL_CAPACITY_MAH
        val hours = remainingMah / currentMa
        return (hours * 60f).toLong().coerceAtLeast(1L)
    }

    private fun mapStatus(status: Int): ChargingStatus = when (status) {
        BatteryManager.BATTERY_STATUS_CHARGING -> ChargingStatus.CHARGING
        BatteryManager.BATTERY_STATUS_DISCHARGING -> ChargingStatus.DISCHARGING
        BatteryManager.BATTERY_STATUS_FULL -> ChargingStatus.FULL
        BatteryManager.BATTERY_STATUS_NOT_CHARGING -> ChargingStatus.NOT_CHARGING
        else -> ChargingStatus.UNKNOWN
    }

    private fun mapPlugType(plugged: Int): PlugType = when (plugged) {
        BatteryManager.BATTERY_PLUGGED_AC -> PlugType.AC
        BatteryManager.BATTERY_PLUGGED_USB -> PlugType.USB
        BatteryManager.BATTERY_PLUGGED_WIRELESS -> PlugType.WIRELESS
        else -> PlugType.NONE
    }

    private fun mapHealth(health: Int): BatteryHealthStatus = when (health) {
        BatteryManager.BATTERY_HEALTH_GOOD -> BatteryHealthStatus.GOOD
        BatteryManager.BATTERY_HEALTH_OVERHEAT -> BatteryHealthStatus.OVERHEAT
        BatteryManager.BATTERY_HEALTH_DEAD -> BatteryHealthStatus.DEAD
        BatteryManager.BATTERY_HEALTH_OVER_VOLTAGE -> BatteryHealthStatus.OVER_VOLTAGE
        BatteryManager.BATTERY_HEALTH_COLD -> BatteryHealthStatus.COLD
        else -> BatteryHealthStatus.UNKNOWN
    }

    companion object {
        private const val REFRESH_INTERVAL_MS = 1500L
        private const val TYPICAL_CAPACITY_MAH = 5000f
    }
}
