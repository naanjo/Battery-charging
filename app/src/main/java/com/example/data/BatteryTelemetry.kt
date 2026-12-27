package com.example.data

enum class BatteryStatus {
    CHARGING,
    DISCHARGING,
    FULL,
    NOT_CHARGING,
    UNKNOWN
}

enum class PowerSource {
    AC,
    USB,
    WIRELESS,
    DOCK,
    BATTERY
}

enum class BatteryHealth {
    GOOD,
    OVERHEAT,
    DEAD,
    OVER_VOLTAGE,
    UNSPECIFIED_FAILURE,
    COLD,
    UNKNOWN
}

enum class CapacityLevel {
    CRITICAL,
    LOW,
    NORMAL,
    HIGH,
    FULL,
    UNKNOWN
}

enum class ChargingPolicy {
    DEFAULT,
    ADAPTIVE_AON,
    ADAPTIVE_AC,
    ADAPTIVE_LONGLIFE,
    UNKNOWN
}

enum class ThermalState {
    NONE,
    LIGHT,
    MODERATE,
    SEVERE,
    CRITICAL,
    EMERGENCY,
    SHUTDOWN,
    UNKNOWN
}

data class BatteryTelemetry(
    val levelPercent: Int? = null,
    val status: BatteryStatus = BatteryStatus.UNKNOWN,
    val powerSource: PowerSource = PowerSource.BATTERY,
    val voltageVolts: Double? = null,
    val temperatureCelsius: Double? = null,
    val currentMa: Int? = null,
    val currentAvgMa: Int? = null,
    val powerWatts: Double? = null,
    val chargeCounterMah: Int? = null,
    val energyCounterWh: Double? = null,
    val chargeTimeRemainingMs: Long? = null,
    val health: BatteryHealth = BatteryHealth.UNKNOWN,
    val technology: String? = null,
    val isPresent: Boolean? = null,
    val isBatteryLow: Boolean? = null,
    val cycleCount: Int? = null,
    val capacityLevel: CapacityLevel = CapacityLevel.UNKNOWN,
    val chargingPolicy: ChargingPolicy = ChargingPolicy.UNKNOWN,
    val isPowerSaveMode: Boolean? = null,
    val isDeviceIdleMode: Boolean? = null,
    val thermalState: ThermalState = ThermalState.UNKNOWN,
)
