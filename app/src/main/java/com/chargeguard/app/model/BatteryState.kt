package com.chargeguard.app.model

enum class ChargingStatus(val label: String) {
    CHARGING("Charging"),
    DISCHARGING("Discharging"),
    FULL("Full"),
    NOT_CHARGING("Not Charging"),
    UNKNOWN("Unknown")
}

enum class PlugType(val label: String) {
    AC("AC Charger"),
    USB("USB"),
    WIRELESS("Wireless"),
    NONE("Unplugged")
}

enum class BatteryHealthStatus(val label: String) {
    GOOD("Good"),
    OVERHEAT("Overheat"),
    DEAD("Dead"),
    OVER_VOLTAGE("Over Voltage"),
    COLD("Cold"),
    UNKNOWN("Unknown")
}

data class BatteryState(
    val percentage: Int = 0,
    val status: ChargingStatus = ChargingStatus.UNKNOWN,
    val plugType: PlugType = PlugType.NONE,
    val voltageVolts: Float = 0f,
    val currentMa: Float = 0f,
    val powerWatts: Float = 0f,
    val temperatureCelsius: Float = 0f,
    val health: BatteryHealthStatus = BatteryHealthStatus.UNKNOWN,
    val technology: String = "Unknown",
    val estimatedChargeTimeMinutes: Long? = null
) {
    val isCharging: Boolean
        get() = status == ChargingStatus.CHARGING

    val isOverheating: Boolean
        get() = temperatureCelsius >= 42.0f
}
