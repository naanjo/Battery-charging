package com.example

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.ChargeInfoScreen
import com.example.ui.ChargeInfoViewModel
import com.example.ui.theme.ChargeInfoTheme

class MainActivity : ComponentActivity() {

    private val viewModel: ChargeInfoViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.BLACK),
            navigationBarStyle = SystemBarStyle.dark(Color.BLACK)
        )
        setContent {
            ChargeInfoTheme {
                val telemetry by viewModel.telemetry.collectAsStateWithLifecycle()
                ChargeInfoScreen(telemetry = telemetry)
            }
        }
    }
}
