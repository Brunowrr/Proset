package com.proset.app.platform

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView

object ProximityWatch {
    fun available(context: Context): Boolean {
        val sm = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager ?: return false
        return sm.getDefaultSensor(Sensor.TYPE_PROXIMITY) != null
    }
}

/**
 * Liga o sensor de proximidade enquanto o composable está na tela.
 * [onNear] / [onFar] disparam na thread principal.
 */
@Composable
fun ProximityEffect(
    enabled: Boolean,
    onNear: () -> Unit,
    onFar: () -> Unit
) {
    val context = LocalContext.current
    DisposableEffect(enabled) {
        if (!enabled) return@DisposableEffect onDispose { }
        val sm = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val sensor = sm?.getDefaultSensor(Sensor.TYPE_PROXIMITY)
        if (sm == null || sensor == null) return@DisposableEffect onDispose { }
        val listener = object : SensorEventListener {
            private var lastNear: Boolean? = null
            override fun onSensorChanged(event: SensorEvent) {
                val distance = event.values.firstOrNull() ?: return
                val near = distance < sensor.maximumRange
                if (lastNear == near) return
                lastNear = near
                if (near) onNear() else onFar()
            }
            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }
        sm.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_GAME)
        onDispose { sm.unregisterListener(listener) }
    }
}

@Composable
fun KeepScreenAwake(enabled: Boolean = true) {
    val view = LocalView.current
    DisposableEffect(enabled) {
        val previous = view.keepScreenOn
        if (enabled) view.keepScreenOn = true
        onDispose { view.keepScreenOn = previous }
    }
}

@Composable
fun rememberHasProximity(): Boolean {
    val context = LocalContext.current
    return remember(context) { ProximityWatch.available(context) }
}
