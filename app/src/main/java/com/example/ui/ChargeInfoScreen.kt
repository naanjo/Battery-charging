package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.BatteryHealth
import com.example.data.BatteryStatus
import com.example.data.BatteryTelemetry
import com.example.data.CapacityLevel
import com.example.data.ChargingPolicy
import com.example.data.PowerSource
import com.example.data.ThermalState
import com.example.ui.theme.BatteryHigh
import com.example.ui.theme.BatteryLow
import com.example.ui.theme.BatteryMedium
import com.example.ui.theme.ChargeInfoTheme
import java.text.NumberFormat
import java.util.Locale

private data class MetricItem(
    val label: String,
    val value: String,
    val useNumericStyle: Boolean,
    val valueTag: String,
)

@Composable
fun ChargeInfoScreen(
    telemetry: BatteryTelemetry,
    modifier: Modifier = Modifier,
) {
    val unavailableText = stringResource(R.string.value_unavailable)
    val integerFormat = remember { NumberFormat.getIntegerInstance(Locale.US) }

    val percentageText = telemetry.levelPercent?.let { "$it%" } ?: unavailableText
    val statusText = when (telemetry.status) {
        BatteryStatus.CHARGING -> stringResource(R.string.status_charging)
        BatteryStatus.DISCHARGING -> stringResource(R.string.status_discharging)
        BatteryStatus.FULL -> stringResource(R.string.status_full)
        BatteryStatus.NOT_CHARGING -> stringResource(R.string.status_not_charging)
        BatteryStatus.UNKNOWN -> stringResource(R.string.status_unknown)
    }
    val powerText = telemetry.powerWatts?.let {
        String.format(Locale.US, "%.1fW", it)
    } ?: unavailableText

    val powerSourceText = when (telemetry.powerSource) {
        PowerSource.AC -> stringResource(R.string.source_ac)
        PowerSource.USB -> stringResource(R.string.source_usb)
        PowerSource.WIRELESS -> stringResource(R.string.source_wireless)
        PowerSource.DOCK -> stringResource(R.string.source_dock)
        PowerSource.BATTERY -> stringResource(R.string.source_battery)
    }
    val voltageText = telemetry.voltageVolts?.let {
        String.format(Locale.US, "%.2fV", it)
    } ?: unavailableText
    val temperatureText = telemetry.temperatureCelsius?.let {
        String.format(Locale.US, "%.1f°C", it)
    } ?: unavailableText
    val currentText = telemetry.currentMa?.let {
        "${integerFormat.format(it)}mA"
    } ?: unavailableText
    val currentAvgText = telemetry.currentAvgMa?.let {
        "${integerFormat.format(it)}mA"
    } ?: unavailableText
    val chargeCounterText = telemetry.chargeCounterMah?.let {
        "${integerFormat.format(it)}mAh"
    } ?: unavailableText
    val energyCounterText = telemetry.energyCounterWh?.let {
        String.format(Locale.US, "%.2fWh", it)
    } ?: unavailableText
    val chargeTimeText = formatChargeTime(telemetry.chargeTimeRemainingMs, unavailableText)

    val healthText = when (telemetry.health) {
        BatteryHealth.GOOD -> stringResource(R.string.health_good)
        BatteryHealth.OVERHEAT -> stringResource(R.string.health_overheat)
        BatteryHealth.DEAD -> stringResource(R.string.health_dead)
        BatteryHealth.OVER_VOLTAGE -> stringResource(R.string.health_over_voltage)
        BatteryHealth.UNSPECIFIED_FAILURE -> stringResource(R.string.health_unspecified_failure)
        BatteryHealth.COLD -> stringResource(R.string.health_cold)
        BatteryHealth.UNKNOWN -> unavailableText
    }
    val technologyText = telemetry.technology ?: unavailableText
    val presentText = when (telemetry.isPresent) {
        true -> stringResource(R.string.present_yes)
        false -> stringResource(R.string.present_no)
        null -> unavailableText
    }
    val cycleCountText = telemetry.cycleCount?.let {
        stringResource(R.string.format_cycle_count, it)
    } ?: unavailableText
    val capacityLevelText = when (telemetry.capacityLevel) {
        CapacityLevel.CRITICAL -> stringResource(R.string.capacity_critical)
        CapacityLevel.LOW -> stringResource(R.string.capacity_low)
        CapacityLevel.NORMAL -> stringResource(R.string.capacity_normal)
        CapacityLevel.HIGH -> stringResource(R.string.capacity_high)
        CapacityLevel.FULL -> stringResource(R.string.capacity_full)
        CapacityLevel.UNKNOWN -> unavailableText
    }
    val batteryLowText = when (telemetry.isBatteryLow) {
        true -> stringResource(R.string.battery_low_yes)
        false -> stringResource(R.string.battery_low_no)
        null -> unavailableText
    }
    val chargingPolicyText = when (telemetry.chargingPolicy) {
        ChargingPolicy.DEFAULT -> stringResource(R.string.policy_default)
        ChargingPolicy.ADAPTIVE_AON -> stringResource(R.string.policy_adaptive_aon)
        ChargingPolicy.ADAPTIVE_AC -> stringResource(R.string.policy_adaptive_ac)
        ChargingPolicy.ADAPTIVE_LONGLIFE -> stringResource(R.string.policy_adaptive_longlife)
        ChargingPolicy.UNKNOWN -> unavailableText
    }
    val powerSaveText = when (telemetry.isPowerSaveMode) {
        true -> stringResource(R.string.toggle_on)
        false -> stringResource(R.string.toggle_off)
        null -> unavailableText
    }
    val dozeModeText = when (telemetry.isDeviceIdleMode) {
        true -> stringResource(R.string.doze_active)
        false -> stringResource(R.string.doze_inactive)
        null -> unavailableText
    }
    val thermalStateText = when (telemetry.thermalState) {
        ThermalState.NONE -> stringResource(R.string.thermal_none)
        ThermalState.LIGHT -> stringResource(R.string.thermal_light)
        ThermalState.MODERATE -> stringResource(R.string.thermal_moderate)
        ThermalState.SEVERE -> stringResource(R.string.thermal_severe)
        ThermalState.CRITICAL -> stringResource(R.string.thermal_critical)
        ThermalState.EMERGENCY -> stringResource(R.string.thermal_emergency)
        ThermalState.SHUTDOWN -> stringResource(R.string.thermal_shutdown)
        ThermalState.UNKNOWN -> unavailableText
    }

    val metricRows = listOf(
        MetricItem(stringResource(R.string.label_power_source), powerSourceText, false, "power_source_value") to
            MetricItem(stringResource(R.string.label_voltage), voltageText, true, "voltage_value"),
        MetricItem(stringResource(R.string.label_temperature), temperatureText, true, "temperature_value") to
            MetricItem(stringResource(R.string.label_current), currentText, true, "current_value"),
        MetricItem(stringResource(R.string.label_current_avg), currentAvgText, true, "current_avg_value") to
            MetricItem(stringResource(R.string.label_charge_counter), chargeCounterText, true, "charge_counter_value"),
        MetricItem(stringResource(R.string.label_energy_counter), energyCounterText, true, "energy_counter_value") to
            MetricItem(stringResource(R.string.label_charge_time_remaining), chargeTimeText, false, "charge_time_value"),
        MetricItem(stringResource(R.string.label_health), healthText, false, "health_value") to
            MetricItem(stringResource(R.string.label_technology), technologyText, true, "technology_value"),
        MetricItem(stringResource(R.string.label_present), presentText, false, "present_value") to
            MetricItem(stringResource(R.string.label_cycle_count), cycleCountText, false, "cycle_count_value"),
        MetricItem(stringResource(R.string.label_capacity_level), capacityLevelText, false, "capacity_level_value") to
            MetricItem(stringResource(R.string.label_battery_low), batteryLowText, false, "battery_low_value"),
        MetricItem(stringResource(R.string.label_charging_policy), chargingPolicyText, false, "charging_policy_value") to
            MetricItem(stringResource(R.string.label_power_save), powerSaveText, false, "power_save_value"),
        MetricItem(stringResource(R.string.label_doze_mode), dozeModeText, false, "doze_mode_value") to
            MetricItem(stringResource(R.string.label_thermal_status), thermalStateText, false, "thermal_status_value"),
    )

    val targetPercentageColor = when (telemetry.levelPercent) {
        null -> MaterialTheme.colorScheme.onBackground
        in 0..20 -> BatteryLow
        in 21..59 -> BatteryMedium
        else -> BatteryHigh
    }
    val percentageColor = animateColorAsState(
        targetValue = targetPercentageColor,
        animationSpec = tween(durationMillis = 300),
        label = "battery_percentage_color"
    ).value

    val isCharging = telemetry.status == BatteryStatus.CHARGING
    val hasBatteryIssue = telemetry.isPresent == false ||
        telemetry.health in setOf(
            BatteryHealth.OVERHEAT,
            BatteryHealth.DEAD,
            BatteryHealth.OVER_VOLTAGE,
            BatteryHealth.UNSPECIFIED_FAILURE,
            BatteryHealth.COLD
        ) ||
        telemetry.thermalState in setOf(
            ThermalState.SEVERE,
            ThermalState.CRITICAL,
            ThermalState.EMERGENCY,
            ThermalState.SHUTDOWN
        )

    val scrollState = rememberScrollState()
    val showBottomFade by remember { derivedStateOf { scrollState.canScrollForward } }
    val backgroundColor = MaterialTheme.colorScheme.background

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(backgroundColor)
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.TopStart
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 600.dp)
                .verticalScroll(scrollState)
                .padding(PaddingValues(start = 24.dp, end = 24.dp, top = 48.dp, bottom = 72.dp)),
            horizontalAlignment = Alignment.Start
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    horizontalAlignment = Alignment.Start,
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(horizontalAlignment = Alignment.Start) {
                        Text(
                            text = percentageText,
                            style = MaterialTheme.typography.displayLarge,
                            color = percentageColor,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.testTag("battery_percentage_text")
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        Text(
                            text = statusText,
                            style = MaterialTheme.typography.displayMedium,
                            color = percentageColor,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.testTag("battery_status_text")
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = powerText,
                        style = MaterialTheme.typography.displayMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.testTag("battery_power_text")
                    )
                }

                LiquidBatteryIcon(
                    levelPercent = telemetry.levelPercent,
                    isCharging = isCharging,
                    hasIssue = hasBatteryIssue,
                    modifier = Modifier
                        .padding(end = 18.dp)
                        .width(108.dp)
                        .fillMaxHeight()
                )
            }

            Spacer(modifier = Modifier.height(40.dp))

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(26.dp)
            ) {
                metricRows.forEach { (left, right) ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(24.dp)
                    ) {
                        MetricBlock(
                            item = left,
                            modifier = Modifier.weight(1f)
                        )
                        MetricBlock(
                            item = right,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = showBottomFade,
            enter = fadeIn(animationSpec = tween(durationMillis = 220)),
            exit = fadeOut(animationSpec = tween(durationMillis = 220)),
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(96.dp)
                    .background(
                        Brush.verticalGradient(
                            0.0f to Color.Transparent,
                            0.45f to backgroundColor.copy(alpha = 0.52f),
                            0.80f to backgroundColor.copy(alpha = 0.88f),
                            1.0f to backgroundColor
                        )
                    )
            )
        }
    }
}

@Composable
private fun MetricBlock(
    item: MetricItem,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.Start
    ) {
        Text(
            text = item.label,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            softWrap = false
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = item.value,
            style = if (item.useNumericStyle) {
                MaterialTheme.typography.headlineSmall
            } else {
                MaterialTheme.typography.titleLarge
            },
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.testTag(item.valueTag)
        )
    }
}

@Composable
private fun formatChargeTime(remainingMs: Long?, fallback: String): String {
    if (remainingMs == null || remainingMs <= 0L) return fallback
    val totalMinutes = (remainingMs / 60_000L).toInt()
    if (totalMinutes < 1) return stringResource(R.string.charge_time_less_than_minute)
    val hours = totalMinutes / 60
    val minutes = totalMinutes % 60
    return when {
        hours > 0 && minutes > 0 -> stringResource(R.string.format_charge_hours_minutes, hours, minutes)
        hours > 0 -> stringResource(R.string.format_charge_hours, hours)
        else -> stringResource(R.string.format_charge_minutes, minutes)
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF000000)
@Composable
private fun ChargeInfoScreenPreview() {
    ChargeInfoTheme {
        ChargeInfoScreen(
            telemetry = BatteryTelemetry(
                levelPercent = 82,
                status = BatteryStatus.CHARGING,
                powerSource = PowerSource.AC,
                voltageVolts = 4.35,
                temperatureCelsius = 29.4,
                currentMa = 1850,
                currentAvgMa = 1720,
                powerWatts = 8.0,
                chargeCounterMah = 3980,
                energyCounterWh = 15.12,
                chargeTimeRemainingMs = 2_700_000L,
                health = BatteryHealth.GOOD,
                technology = "Li-ion",
                isPresent = true,
                isBatteryLow = false,
                cycleCount = 142,
                capacityLevel = CapacityLevel.HIGH,
                chargingPolicy = ChargingPolicy.DEFAULT,
                isPowerSaveMode = false,
                isDeviceIdleMode = false,
                thermalState = ThermalState.NONE
            )
        )
    }
}
