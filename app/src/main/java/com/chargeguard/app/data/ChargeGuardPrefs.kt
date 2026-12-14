package com.chargeguard.app.data

import android.content.Context
import android.content.SharedPreferences

/**
 * Persists ChargeGuard alert settings, background monitor state, and App Freeze selections.
 */
class ChargeGuardPrefs(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    var overheatEnabled: Boolean
        get() = prefs.getBoolean(KEY_OVERHEAT_ENABLED, true)
        set(value) = prefs.edit().putBoolean(KEY_OVERHEAT_ENABLED, value).apply()

    var overheatSoundEnabled: Boolean
        get() = prefs.getBoolean(KEY_OVERHEAT_SOUND, true)
        set(value) = prefs.edit().putBoolean(KEY_OVERHEAT_SOUND, value).apply()

    var chargeLimitEnabled: Boolean
        get() = prefs.getBoolean(KEY_CHARGE_LIMIT_ENABLED, false)
        set(value) = prefs.edit().putBoolean(KEY_CHARGE_LIMIT_ENABLED, value).apply()

    var targetLimitPercent: Int
        get() = prefs.getInt(KEY_TARGET_LIMIT, 80)
        set(value) = prefs.edit().putInt(KEY_TARGET_LIMIT, value).apply()

    var backgroundMonitorEnabled: Boolean
        get() = prefs.getBoolean(KEY_BACKGROUND_MONITOR, false)
        set(value) = prefs.edit().putBoolean(KEY_BACKGROUND_MONITOR, value).apply()

    var freezeSelectedPackages: Set<String>
        get() = prefs.getStringSet(KEY_FREEZE_PACKAGES, emptySet()) ?: emptySet()
        set(value) = prefs.edit().putStringSet(KEY_FREEZE_PACKAGES, value).apply()

    companion object {
        private const val PREFS_NAME = "chargeguard_prefs"
        private const val KEY_OVERHEAT_ENABLED = "overheat_enabled"
        private const val KEY_OVERHEAT_SOUND = "overheat_sound"
        private const val KEY_CHARGE_LIMIT_ENABLED = "charge_limit_enabled"
        private const val KEY_TARGET_LIMIT = "target_limit"
        private const val KEY_BACKGROUND_MONITOR = "background_monitor"
        private const val KEY_FREEZE_PACKAGES = "freeze_packages"
    }
}
