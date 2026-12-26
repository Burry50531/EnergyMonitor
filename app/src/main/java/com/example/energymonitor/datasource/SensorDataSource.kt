
package com.example.energymonitor.datasource

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.sqrt

data class SensorReadings(
    val lightLux: Float? = null,
    val accelerationX: Float? = null,
    val accelerationY: Float? = null,
    val accelerationZ: Float? = null,
    val accelerationMagnitude: Float? = null,
    val lightAvailable: Boolean = false,
    val accelerometerAvailable: Boolean = false
)

class SensorDataSource(context: Context) : SensorEventListener {

    private val sensorManager =
        context.applicationContext.getSystemService(
            Context.SENSOR_SERVICE
        ) as SensorManager

    private val lightSensor =
        sensorManager.getDefaultSensor(Sensor.TYPE_LIGHT)

    private val accelerometer =
        sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

    private val _readings = MutableStateFlow(
        SensorReadings(
            lightAvailable = lightSensor != null,
            accelerometerAvailable = accelerometer != null
        )
    )

    val readings = _readings.asStateFlow()

    fun startListening() {
        lightSensor?.let {
            sensorManager.registerListener(
                this,
                it,
                SensorManager.SENSOR_DELAY_UI
            )
        }

        accelerometer?.let {
            sensorManager.registerListener(
                this,
                it,
                SensorManager.SENSOR_DELAY_UI
            )
        }
    }

    fun stopListening() {
        sensorManager.unregisterListener(this)
    }

    override fun onSensorChanged(event: SensorEvent?) {
        if (event == null) return

        when (event.sensor.type) {

            Sensor.TYPE_LIGHT -> {
                _readings.value = _readings.value.copy(
                    lightLux = event.values[0]
                )
            }

            Sensor.TYPE_ACCELEROMETER -> {
                val x = event.values[0]
                val y = event.values[1]
                val z = event.values[2]

                val magnitude = sqrt(
                    x * x + y * y + z * z
                )

                _readings.value = _readings.value.copy(
                    accelerationX = x,
                    accelerationY = y,
                    accelerationZ = z,
                    accelerationMagnitude = magnitude
                )
            }
        }
    }

    override fun onAccuracyChanged(
        sensor: Sensor?,
        accuracy: Int
    ) {
    }
}
