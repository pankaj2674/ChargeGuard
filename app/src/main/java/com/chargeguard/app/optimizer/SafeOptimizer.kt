package com.chargeguard.app.optimizer

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings

/**
 * Safe, non-root charging optimization helpers.
 * Uses only standard Android system intents and [Settings.System.canWrite] checks.
 */
object SafeOptimizer {

    fun canWriteSettings(context: Context): Boolean =
        Settings.System.canWrite(context)

    fun requestWriteSettingsPermission(context: Context) {
        val intent = Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS).apply {
            data = Uri.parse("package:${context.packageName}")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    /**
     * Safely reduces screen brightness to a low level (25/255) if WRITE_SETTINGS is granted.
     * Otherwise, opens Display Settings so the user can adjust it manually.
     * Returns true if brightness was applied directly, false if redirected to Settings.
     */
    fun reduceScreenBrightness(context: Context): Boolean {
        return if (canWriteSettings(context)) {
            Settings.System.putInt(
                context.contentResolver,
                Settings.System.SCREEN_BRIGHTNESS_MODE,
                Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL
            )
            Settings.System.putInt(
                context.contentResolver,
                Settings.System.SCREEN_BRIGHTNESS,
                25
            )
            true
        } else {
            openDisplaySettings(context)
            false
        }
    }

    fun openWifiSettings(context: Context) = startSettingsIntent(context, Settings.ACTION_WIFI_SETTINGS)
    fun openBluetoothSettings(context: Context) = startSettingsIntent(context, Settings.ACTION_BLUETOOTH_SETTINGS)
    fun openLocationSettings(context: Context) = startSettingsIntent(context, Settings.ACTION_LOCATION_SOURCE_SETTINGS)
    fun openSyncSettings(context: Context) = startSettingsIntent(context, Settings.ACTION_SYNC_SETTINGS)
    fun openDisplaySettings(context: Context) = startSettingsIntent(context, Settings.ACTION_DISPLAY_SETTINGS)
    fun openBatteryOptimizationSettings(context: Context) =
        startSettingsIntent(context, Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)

    private fun startSettingsIntent(context: Context, action: String) {
        val intent = Intent(action).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }
}
