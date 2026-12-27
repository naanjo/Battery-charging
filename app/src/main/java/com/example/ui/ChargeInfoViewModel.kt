package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.BatteryMonitor
import com.example.data.BatteryTelemetry
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

class ChargeInfoViewModel(application: Application) : AndroidViewModel(application) {

    private val batteryMonitor = BatteryMonitor(application.applicationContext)

    val telemetry: StateFlow<BatteryTelemetry> = batteryMonitor
        .observeTelemetry(pollIntervalMs = 1_000L)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = BatteryTelemetry()
        )
}
