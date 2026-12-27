package com.example.ui

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.hardware.display.DisplayManager
import android.view.Display
import android.view.Surface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.ui.theme.BatteryHigh
import com.example.ui.theme.PureWhite
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.math.sqrt

@Immutable
private data class GravityVector(
    val x: Float = 0f,
    val y: Float = 9.81f,
)

@Composable
private fun rememberDeviceGravity(): GravityVector {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var gravity by remember { mutableStateOf(GravityVector()) }

    DisposableEffect(context, lifecycleOwner) {
        val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val displayManager = context.getSystemService(DisplayManager::class.java)
        val sensor = sensorManager?.getDefaultSensor(Sensor.TYPE_GRAVITY)
            ?: sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

        var filteredX = 0f
        var filteredY = 9.81f
        var isRegistered = false

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                val rawX = event.values[0]
                val rawY = event.values[1]
                val rotation =
                    displayManager?.getDisplay(Display.DEFAULT_DISPLAY)?.rotation ?: Surface.ROTATION_0

                // Convert Android reaction-force acceleration into screen-space downward gravity.
                val screenX: Float
                val screenY: Float
                when (rotation) {
                    Surface.ROTATION_90 -> {
                        screenX = rawY
                        screenY = rawX
                    }
                    Surface.ROTATION_180 -> {
                        screenX = rawX
                        screenY = -rawY
                    }
                    Surface.ROTATION_270 -> {
                        screenX = -rawY
                        screenY = -rawX
                    }
                    else -> {
                        screenX = -rawX
                        screenY = rawY
                    }
                }

                // TYPE_GRAVITY is already fused; apply a gentle low-pass filter on accelerometer fallback.
                val alpha = if (event.sensor.type == Sensor.TYPE_GRAVITY) 0.45f else 0.18f
                filteredX += alpha * (screenX - filteredX)
                filteredY += alpha * (screenY - filteredY)

                val planarMagnitude = hypot(filteredX, filteredY)
                if (planarMagnitude > 0.6f) {
                    gravity = GravityVector(x = filteredX, y = filteredY)
                } else {
                    // Phone is lying nearly flat face-up/down; smoothly settle to level surface.
                    gravity = GravityVector(x = 0f, y = 9.81f)
                }
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }

        fun register() {
            if (!isRegistered && sensor != null && sensorManager != null) {
                sensorManager.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_GAME)
                isRegistered = true
            }
        }

        fun unregister() {
            if (isRegistered && sensorManager != null) {
                sensorManager.unregisterListener(listener)
                isRegistered = false
            }
        }

        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> register()
                Lifecycle.Event.ON_PAUSE -> unregister()
                else -> Unit
            }
        }

        lifecycleOwner.lifecycle.addObserver(observer)
        if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
            register()
        }

        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            unregister()
        }
    }

    return gravity
}

@Composable
fun LiquidBatteryIcon(
    levelPercent: Int?,
    isCharging: Boolean,
    hasIssue: Boolean,
    modifier: Modifier = Modifier,
) {
    val targetFraction = (levelPercent?.coerceIn(0, 100) ?: 0) / 100f
    val gravity = rememberDeviceGravity()

    var currentAngle by remember { mutableFloatStateOf(0f) }
    var currentFill by remember { mutableFloatStateOf(targetFraction) }
    var wavePhase by remember { mutableFloatStateOf(0f) }
    var sloshAmplitude by remember { mutableFloatStateOf(0f) }

    val latestTargetFill by rememberUpdatedState(targetFraction)
    val latestGravity by rememberUpdatedState(gravity)

    LaunchedEffect(Unit) {
        var lastFrameNanos = 0L
        var angleVelocity = 0f
        var lastTargetAngle = 0f
        var lastGravityX = latestGravity.x
        var lastGravityY = latestGravity.y

        while (true) {
            withFrameNanos { frameNanos ->
                val dt = if (lastFrameNanos == 0L) {
                    0.016f
                } else {
                    ((frameNanos - lastFrameNanos) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
                }
                lastFrameNanos = frameNanos

                val targetAngle = atan2(latestGravity.x, latestGravity.y)
                val angleDelta = wrapAngleRadians(targetAngle - currentAngle)

                // Damped spring oscillator for realistic liquid inertia and tilt overshoot.
                val stiffness = 22f
                val damping = 4.6f
                val angularAccel = angleDelta * stiffness - angleVelocity * damping
                angleVelocity += angularAccel * dt
                currentAngle = wrapAngleRadians(currentAngle + angleVelocity * dt)

                // Excite surface waves from tilt speed and lateral acceleration changes.
                val targetAngleSpeed = abs(wrapAngleRadians(targetAngle - lastTargetAngle)) / dt
                val gravityDelta = hypot(
                    latestGravity.x - lastGravityX,
                    latestGravity.y - lastGravityY
                ) / dt
                lastTargetAngle = targetAngle
                lastGravityX = latestGravity.x
                lastGravityY = latestGravity.y

                val impulse = (targetAngleSpeed * 0.03f + gravityDelta * 0.012f + abs(angleVelocity) * 0.045f)
                    .coerceAtMost(1f)
                sloshAmplitude = maxOf(sloshAmplitude * (1f - dt * 2.2f), impulse)

                // Smoothly animate fill level transitions.
                currentFill += (latestTargetFill - currentFill) * (dt * 6f).coerceAtMost(1f)

                // Advance wave phase faster when liquid is sloshing.
                wavePhase = (wavePhase + dt * (2.6f + sloshAmplitude * 5.2f)) % (2f * PI.toFloat())
            }
        }
    }

    val batteryDescription = buildString {
        append(levelPercent?.let { "배터리 $it%" } ?: "배터리")
        if (hasIssue) {
            append(", 문제 감지")
        } else if (isCharging) {
            append(", 충전중")
        }
    }

    Box(
        modifier = modifier
            .testTag("liquid_battery_icon")
            .semantics { contentDescription = batteryDescription }
    ) {
        val chamberPath = remember { Path() }
        val frontWavePath = remember { Path() }
        val backWavePath = remember { Path() }
        val boltPath = remember { Path() }

        Canvas(modifier = Modifier.fillMaxSize()) {
            val capWidth = size.width * 0.34f
            val capHeight = 6.dp.toPx()
            val capGap = 4.dp.toPx()

            val bodyTop = capHeight + capGap
            val bodyWidth = size.width
            val bodyHeight = (size.height - bodyTop).coerceAtLeast(0f)
            val bodyCornerRadius = minOf(30.dp.toPx(), bodyWidth * 0.32f)

            if (bodyWidth <= 0f || bodyHeight <= 0f) return@Canvas

            // Subtle rounded top terminal cap (iOS vertical battery silhouette, no outline stroke).
            val capColor = PureWhite.copy(alpha = 0.24f)
            drawRoundRect(
                color = capColor,
                topLeft = Offset((size.width - capWidth) / 2f, 0f),
                size = Size(capWidth, capHeight),
                cornerRadius = CornerRadius(capHeight / 2f, capHeight / 2f)
            )

            // Borderless smooth rounded capsule body track.
            chamberPath.reset()
            chamberPath.addRoundRect(
                RoundRect(
                    rect = Rect(0f, bodyTop, bodyWidth, bodyTop + bodyHeight),
                    cornerRadius = CornerRadius(bodyCornerRadius, bodyCornerRadius)
                )
            )

            val center = Offset(bodyWidth / 2f, bodyTop + bodyHeight / 2f)
            val diagonal = sqrt(bodyWidth * bodyWidth + bodyHeight * bodyHeight)

            // Projected half-extent along gravity axis keeps fill height accurate at any rotation.
            val sinAngle = sin(currentAngle)
            val cosAngle = cos(currentAngle)
            val halfSpan = abs(sinAngle) * (bodyWidth / 2f) + abs(cosAngle) * (bodyHeight / 2f)
            val clampedFill = currentFill.coerceIn(0f, 1f)

            val baseWaveAmp = 1.8.dp.toPx()
            val dynamicWaveAmp = baseWaveAmp + sloshAmplitude * 8.dp.toPx()
            val rotationDegrees = -Math.toDegrees(currentAngle.toDouble()).toFloat()

            clipPath(chamberPath) {
                // Unfilled translucent monochrome interior track.
                drawRect(
                    color = PureWhite.copy(alpha = 0.16f),
                    topLeft = Offset(0f, bodyTop),
                    size = Size(bodyWidth, bodyHeight)
                )

                if (clampedFill >= 0.995f) {
                    // Fill cleanly edge-to-edge at 100%; reveal liquid shimmer only when tilted/sloshing.
                    drawRect(
                        color = BatteryHigh,
                        topLeft = Offset(0f, bodyTop),
                        size = Size(bodyWidth, bodyHeight)
                    )
                    if (sloshAmplitude > 0.04f) {
                        rotate(degrees = rotationDegrees, pivot = center) {
                            val rippleY = center.y - halfSpan + 10.dp.toPx() + sloshAmplitude * 6.dp.toPx()
                            buildWavePath(
                                path = backWavePath,
                                centerX = center.x,
                                surfaceY = rippleY,
                                halfWidth = diagonal,
                                edgeY = center.y - halfSpan - diagonal * 0.25f,
                                amplitude = dynamicWaveAmp * 0.7f,
                                phase = wavePhase,
                                frequency = 1.8f
                            )
                            drawPath(
                                path = backWavePath,
                                color = PureWhite.copy(alpha = (sloshAmplitude * 0.22f).coerceAtMost(0.22f))
                            )
                        }
                    }
                } else if (clampedFill > 0.002f) {
                    val surfaceY = center.y + halfSpan * (1f - 2f * clampedFill)
                    val bottomY = center.y + halfSpan + diagonal * 0.5f

                    rotate(degrees = rotationDegrees, pivot = center) {
                        // Secondary back wave for translucent liquid depth.
                        buildWavePath(
                            path = backWavePath,
                            centerX = center.x,
                            surfaceY = surfaceY - 2.dp.toPx(),
                            halfWidth = diagonal,
                            edgeY = bottomY,
                            amplitude = dynamicWaveAmp * 0.9f,
                            phase = wavePhase + 1.9f,
                            frequency = 1.5f
                        )
                        drawPath(
                            path = backWavePath,
                            color = BatteryHigh.copy(alpha = 0.42f)
                        )

                        // Primary front green liquid wave.
                        buildWavePath(
                            path = frontWavePath,
                            centerX = center.x,
                            surfaceY = surfaceY,
                            halfWidth = diagonal,
                            edgeY = bottomY,
                            amplitude = dynamicWaveAmp,
                            phase = wavePhase,
                            frequency = 1.9f
                        )
                        drawPath(
                            path = frontWavePath,
                            color = BatteryHigh
                        )
                    }
                }
            }

            // Centered upright status symbol (drawn above liquid so it never tilts with waves).
            if (hasIssue || isCharging) {
                val symbolColor = PureWhite
                if (hasIssue) {
                    // Issue alert takes priority: crisp centered exclamation mark.
                    val barHalfHeight = bodyHeight * 0.095f
                    val barTop = center.y - bodyHeight * 0.12f
                    val barBottom = barTop + barHalfHeight * 1.45f
                    val strokeW = (bodyWidth * 0.072f).coerceAtLeast(3.5.dp.toPx())
                    drawLine(
                        color = symbolColor,
                        start = Offset(center.x, barTop),
                        end = Offset(center.x, barBottom),
                        strokeWidth = strokeW,
                        cap = StrokeCap.Round
                    )
                    drawCircle(
                        color = symbolColor,
                        radius = strokeW * 0.56f,
                        center = Offset(center.x, barBottom + strokeW * 1.35f)
                    )
                } else {
                    // Charging: refined smaller pure white centered lightning bolt.
                    val s = minOf(bodyWidth * 0.26f, bodyHeight * 0.16f)
                    val cx = center.x
                    val cy = center.y
                    boltPath.reset()
                    boltPath.moveTo(cx + s * 0.12f, cy - s * 0.95f)
                    boltPath.lineTo(cx - s * 0.56f, cy + s * 0.10f)
                    boltPath.lineTo(cx - s * 0.04f, cy + s * 0.10f)
                    boltPath.lineTo(cx - s * 0.14f, cy + s * 0.95f)
                    boltPath.lineTo(cx + s * 0.56f, cy - s * 0.10f)
                    boltPath.lineTo(cx + s * 0.04f, cy - s * 0.10f)
                    boltPath.close()
                    drawPath(
                        path = boltPath,
                        color = symbolColor
                    )
                }
            }
        }
    }
}

private fun buildWavePath(
    path: Path,
    centerX: Float,
    surfaceY: Float,
    halfWidth: Float,
    edgeY: Float,
    amplitude: Float,
    phase: Float,
    frequency: Float,
) {
    path.reset()
    val startX = centerX - halfWidth
    val endX = centerX + halfWidth
    val steps = 40
    val stepSize = (endX - startX) / steps

    path.moveTo(startX, edgeY)
    for (i in 0..steps) {
        val x = startX + i * stepSize
        val normalized = (i.toFloat() / steps) * (2f * PI.toFloat()) * frequency
        val y = surfaceY + sin(normalized + phase) * amplitude
        path.lineTo(x, y)
    }
    path.lineTo(endX, edgeY)
    path.close()
}

private fun wrapAngleRadians(angle: Float): Float {
    return atan2(sin(angle), cos(angle))
}
