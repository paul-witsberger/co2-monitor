package com.example.umco2monitor.data

import kotlin.time.Instant

/**
 * Data class representing sensor data for the UI.
 *
 * @property co2Value The CO2 reading in ppm.
 * @property temperatureValue The temperature reading.
 * @property humidityValue The humidity reading.
 * @property timestamp The time the reading was taken.
 */
data class SensorData(
    val co2Value: UShort,
    val temperatureValue: Float,
    val humidityValue: Float,
    val timestamp: Instant
)
