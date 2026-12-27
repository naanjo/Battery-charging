package com.example.data

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Build
import android.os.PowerManager
import androidx.core.content.ContextCompat
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

class BatteryMonitor(private val context: Context) {

    private val batteryManager =
        context.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager
    private val powerManager =
        context.getSystemService(Context.POWER_SERVICE) as? PowerManager

    fun observeTelemetry(pollIntervalMs: Long = 1_000L): Flow<BatteryTelemetry> = callbackFlow {
        val intentFilter = IntentFilter(Intent.ACTION_BATTERY_CHANGED)

        fun emitSnapshot(intent: Intent?) {
            trySend(readTelemetry(intent))
        }

        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) {
                if (intent?.action == Intent.ACTION_BATTERY_CHANGED) {
                    emitSnapshot(intent)
                }
            }
        }

        val stickyIntent = ContextCompat.registerReceiver(
            context,
            receiver,
            intentFilter,
            ContextCompat.RECEIVER_NOT_EXPORTED
        )
        emitSnapshot(stickyIntent)

        // Poll BatteryManager/PowerManager every second for live current, wattage, and power states.
        val tickerJob = launch {
            while (isActive) {
                delay(pollIntervalMs)
                val latestIntent = context.registerReceiver(null, intentFilter)
                emitSnapshot(latestIntent)
            }
        }

        awaitClose {
            tickerJob.cancel()
            runCatching { context.unregisterReceiver(receiver) }
        }
    }

    private fun readTelemetry(intent: Intent?): BatteryTelemetry {
        val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
        val levelPercent = if (level >= 0 && scale > 0) {
            ((level * 100f) / scale).roundToInt().coerceIn(0, 100)
        } else {
            batteryManager?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
                ?.takeIf { it in 0..100 }
        }

        val rawStatus = intent?.getIntExtra(
            BatteryManager.EXTRA_STATUS,
            BatteryManager.BATTERY_STATUS_UNKNOWN
        ) ?: BatteryManager.BATTERY_STATUS_UNKNOWN
        val status = mapStatus(rawStatus)

        val rawPlugged = intent?.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) ?: 0
        val powerSource = mapPowerSource(rawPlugged)

        val rawVoltage = intent?.getIntExtra(BatteryManager.EXTRA_VOLTAGE, -1) ?: -1
        val voltageVolts = normalizeVoltageVolts(rawVoltage)

        val rawTemperature = intent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, Int.MIN_VALUE)
            ?: Int.MIN_VALUE
        val temperatureCelsius = if (rawTemperature != Int.MIN_VALUE) {
            rawTemperature / 10.0
        } else {
            null
        }

        val rawCurrent = batteryManager?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW)
            ?: Int.MIN_VALUE
        val currentMa = normalizeCurrentMa(rawCurrent, status)

        val rawCurrentAvg =
            batteryManager?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_AVERAGE)
                ?: Int.MIN_VALUE
        val currentAvgMa = normalizeCurrentMa(rawCurrentAvg, status)

        val powerWatts = if (voltageVolts != null && currentMa != null) {
            abs(voltageVolts * (currentMa / 1000.0))
        } else {
            null
        }

        val rawChargeCounter =
            batteryManager?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CHARGE_COUNTER)
                ?: Int.MIN_VALUE
        val chargeCounterMah = if (rawChargeCounter > 0 && rawChargeCounter != Int.MAX_VALUE) {
            (rawChargeCounter / 1000.0).roundToInt()
        } else {
            null
        }

        val rawEnergyCounter =
            batteryManager?.getLongProperty(BatteryManager.BATTERY_PROPERTY_ENERGY_COUNTER)
                ?: Long.MIN_VALUE
        val energyCounterWh = if (rawEnergyCounter > 0L && rawEnergyCounter != Long.MAX_VALUE) {
            rawEnergyCounter / 1_000_000_000.0
        } else {
            null
        }

        val chargeTimeRemainingMs = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P &&
            status == BatteryStatus.CHARGING
        ) {
            batteryManager?.computeChargeTimeRemaining()?.takeIf { it > 0L }
        } else {
            null
        }

        val rawHealth = intent?.getIntExtra(
            BatteryManager.EXTRA_HEALTH,
            BatteryManager.BATTERY_HEALTH_UNKNOWN
        ) ?: BatteryManager.BATTERY_HEALTH_UNKNOWN
        val health = mapHealth(rawHealth)

        val technology = intent?.getStringExtra(BatteryManager.EXTRA_TECHNOLOGY)
            ?.trim()
            ?.takeIf { it.isNotEmpty() }

        val isPresent = if (intent?.hasExtra(BatteryManager.EXTRA_PRESENT) == true) {
            intent.getBooleanExtra(BatteryManager.EXTRA_PRESENT, true)
        } else {
            null
        }

        val isBatteryLow = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P &&
            intent?.hasExtra(BatteryManager.EXTRA_BATTERY_LOW) == true
        ) {
            intent.getBooleanExtra(BatteryManager.EXTRA_BATTERY_LOW, false)
        } else {
            null
        }

        val cycleCount = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE &&
            intent?.hasExtra(BatteryManager.EXTRA_CYCLE_COUNT) == true
        ) {
            intent.getIntExtra(BatteryManager.EXTRA_CYCLE_COUNT, -1).takeIf { it >= 0 }
        } else {
            null
        }

        val capacityLevel = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.BAKLAVA &&
            intent?.hasExtra(BatteryManager.EXTRA_CAPACITY_LEVEL) == true
        ) {
            mapCapacityLevel(
                intent.getIntExtra(
                    BatteryManager.EXTRA_CAPACITY_LEVEL,
                    BatteryManager.BATTERY_CAPACITY_LEVEL_UNKNOWN
                )
            )
        } else {
            CapacityLevel.UNKNOWN
        }

        val chargingPolicy = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE &&
            intent?.hasExtra(BatteryManager.EXTRA_CHARGING_STATUS) == true
        ) {
            mapChargingPolicy(intent.getIntExtra(BatteryManager.EXTRA_CHARGING_STATUS, -1))
        } else {
            ChargingPolicy.UNKNOWN
        }

        val isPowerSaveMode = powerManager?.isPowerSaveMode
        val isDeviceIdleMode = powerManager?.isDeviceIdleMode
        val thermalState = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            powerManager?.currentThermalStatus?.let(::mapThermalStatus) ?: ThermalState.UNKNOWN
        } else {
            ThermalState.UNKNOWN
        }

        return BatteryTelemetry(
            levelPercent = levelPercent,
            status = status,
            powerSource = powerSource,
            voltageVolts = voltageVolts,
            temperatureCelsius = temperatureCelsius,
            currentMa = currentMa,
            currentAvgMa = currentAvgMa,
            powerWatts = powerWatts,
            chargeCounterMah = chargeCounterMah,
            energyCounterWh = energyCounterWh,
            chargeTimeRemainingMs = chargeTimeRemainingMs,
            health = health,
            technology = technology,
            isPresent = isPresent,
            isBatteryLow = isBatteryLow,
            cycleCount = cycleCount,
            capacityLevel = capacityLevel,
            chargingPolicy = chargingPolicy,
            isPowerSaveMode = isPowerSaveMode,
            isDeviceIdleMode = isDeviceIdleMode,
            thermalState = thermalState
        )
    }

    private fun mapStatus(rawStatus: Int): BatteryStatus = when (rawStatus) {
        BatteryManager.BATTERY_STATUS_CHARGING -> BatteryStatus.CHARGING
        BatteryManager.BATTERY_STATUS_DISCHARGING -> BatteryStatus.DISCHARGING
        BatteryManager.BATTERY_STATUS_FULL -> BatteryStatus.FULL
        BatteryManager.BATTERY_STATUS_NOT_CHARGING -> BatteryStatus.NOT_CHARGING
        else -> BatteryStatus.UNKNOWN
    }

    private fun mapPowerSource(rawPlugged: Int): PowerSource {
        if (rawPlugged and BatteryManager.BATTERY_PLUGGED_AC != 0) return PowerSource.AC
        if (rawPlugged and BatteryManager.BATTERY_PLUGGED_USB != 0) return PowerSource.USB
        if (rawPlugged and BatteryManager.BATTERY_PLUGGED_WIRELESS != 0) return PowerSource.WIRELESS
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            rawPlugged and BatteryManager.BATTERY_PLUGGED_DOCK != 0
        ) {
            return PowerSource.DOCK
        }
        return PowerSource.BATTERY
    }

    private fun mapHealth(rawHealth: Int): BatteryHealth = when (rawHealth) {
        BatteryManager.BATTERY_HEALTH_GOOD -> BatteryHealth.GOOD
        BatteryManager.BATTERY_HEALTH_OVERHEAT -> BatteryHealth.OVERHEAT
        BatteryManager.BATTERY_HEALTH_DEAD -> BatteryHealth.DEAD
        BatteryManager.BATTERY_HEALTH_OVER_VOLTAGE -> BatteryHealth.OVER_VOLTAGE
        BatteryManager.BATTERY_HEALTH_UNSPECIFIED_FAILURE -> BatteryHealth.UNSPECIFIED_FAILURE
        BatteryManager.BATTERY_HEALTH_COLD -> BatteryHealth.COLD
        else -> BatteryHealth.UNKNOWN
    }

    private fun mapCapacityLevel(rawLevel: Int): CapacityLevel = when (rawLevel) {
        BatteryManager.BATTERY_CAPACITY_LEVEL_CRITICAL -> CapacityLevel.CRITICAL
        BatteryManager.BATTERY_CAPACITY_LEVEL_LOW -> CapacityLevel.LOW
        BatteryManager.BATTERY_CAPACITY_LEVEL_NORMAL -> CapacityLevel.NORMAL
        BatteryManager.BATTERY_CAPACITY_LEVEL_HIGH -> CapacityLevel.HIGH
        BatteryManager.BATTERY_CAPACITY_LEVEL_FULL -> CapacityLevel.FULL
        else -> CapacityLevel.UNKNOWN
    }

    private fun mapChargingPolicy(rawPolicy: Int): ChargingPolicy = when (rawPolicy) {
        1 -> ChargingPolicy.DEFAULT
        2 -> ChargingPolicy.ADAPTIVE_AON
        3 -> ChargingPolicy.ADAPTIVE_AC
        4 -> ChargingPolicy.ADAPTIVE_LONGLIFE
        else -> ChargingPolicy.UNKNOWN
    }

    private fun mapThermalStatus(rawStatus: Int): ThermalState = when (rawStatus) {
        PowerManager.THERMAL_STATUS_NONE -> ThermalState.NONE
        PowerManager.THERMAL_STATUS_LIGHT -> ThermalState.LIGHT
        PowerManager.THERMAL_STATUS_MODERATE -> ThermalState.MODERATE
        PowerManager.THERMAL_STATUS_SEVERE -> ThermalState.SEVERE
        PowerManager.THERMAL_STATUS_CRITICAL -> ThermalState.CRITICAL
        PowerManager.THERMAL_STATUS_EMERGENCY -> ThermalState.EMERGENCY
        PowerManager.THERMAL_STATUS_SHUTDOWN -> ThermalState.SHUTDOWN
        else -> ThermalState.UNKNOWN
    }

    private fun normalizeVoltageVolts(rawVoltage: Int): Double? {
        if (rawVoltage <= 0) return null
        val voltageMv = if (rawVoltage < 100) rawVoltage * 1000 else rawVoltage
        return voltageMv / 1000.0
    }

    private fun normalizeCurrentMa(rawCurrent: Int, status: BatteryStatus): Int? {
        if (rawCurrent == Int.MIN_VALUE || rawCurrent == Int.MAX_VALUE) {
            return null
        }
        if (rawCurrent == 0) {
            return 0
        }
        // BatteryManager specifies microamperes (uA); some OEM kernels report milliamperes (mA).
        val magnitudeMa = if (abs(rawCurrent) >= 10_000) {
            abs(rawCurrent) / 1000.0
        } else {
            abs(rawCurrent).toDouble()
        }
        val roundedMa = magnitudeMa.roundToInt()
        if (roundedMa == 0) return 0
        return when (status) {
            BatteryStatus.CHARGING -> roundedMa
            BatteryStatus.DISCHARGING -> -roundedMa
            else -> if (rawCurrent < 0) -roundedMa else roundedMa
        }
    }
}
