package com.example.umco2monitor.ui.history

import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes

/**
 * Data class to track which sensor types are visible in the history plot.
 *
 * @property showCo2 Whether to show the CO2 plot.
 * @property showTemperature Whether to show the temperature plot.
 * @property showHumidity Whether to show the humidity plot.
 * @property timeRange The time range to display in the plot.
 */
data class HistorySettings(
    val showCo2: Boolean = true,
    val showTemperature: Boolean = true,
    val showHumidity: Boolean = true,
    val timeRange: Duration = 15.minutes
)
