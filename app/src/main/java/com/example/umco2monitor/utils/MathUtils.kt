package com.example.umco2monitor.utils

import kotlin.math.roundToInt
import kotlin.time.Duration
import kotlin.time.Instant

/**
 * Utility object containing mathematical operations for sensor data processing.
 */
object MathUtils {

    /**
     * Calculates an Exponential Moving Average (EMA) to smooth out noisy sensor readings.
     * This helps prevent false alarms caused by temporary single-reading spikes or dips.
     *
     * @param currentValue The latest raw reading from the sensor.
     * @param previousEma The previously calculated EMA, or null if this is the first reading.
     * @param alpha The smoothing factor between 0.0 (max smoothing) and 1.0 (no smoothing).
     * @return The newly calculated smoothed value.
     */
    fun calculateExponentialMovingAverage(
        currentValue: Float,
        previousEma: Float?,
        alpha: Float = 0.3f
    ): Float {
        if (previousEma == null) return currentValue
        return (currentValue * alpha) + (previousEma * (1.0f - alpha))
    }

    /**
     * Helper function to safely apply EMA to unsigned short integers (like CO2 ppm).
     *
     * @param currentValue The raw CO2 reading.
     * @param previousEma The previously calculated float EMA.
     * @param alpha The smoothing factor.
     * @return A Pair containing the rounded UShort for the UI/Alarms, and the raw Float EMA for the next calculation.
     */
    fun calculateSmoothedUShort(
        currentValue: UShort,
        previousEma: Float?,
        alpha: Float = 0.3f
    ): Pair<UShort, Float> {
        val newEma: Float = calculateExponentialMovingAverage(currentValue.toFloat(), previousEma, alpha)
        val smoothedUShort: UShort = newEma.roundToInt().coerceAtLeast(0).toUShort()
        return Pair(smoothedUShort, newEma)
    }

    /**
     * Calculates and formats the duration of an alarm event into a human-readable string.
     * Extracted from the UI layer to allow for comprehensive unit testing of edge cases
     * (e.g., multi-day outages, instantaneous resolutions).
     *
     * @param triggeredAt The exact time the alarm started.
     * @param resolvedAt The time the alarm was dismissed or returned to normal (null if ongoing).
     * @return A formatted string representing the duration, or an ongoing status.
     */
    fun formatEventDuration(triggeredAt: Instant, resolvedAt: Instant?): String {
        if (resolvedAt == null) {
            return "Status: ONGOING"
        }

        val duration: Duration = resolvedAt - triggeredAt

        val days: Long = duration.inWholeDays
        val hours: Long = duration.inWholeHours % 24
        val minutes: Long = duration.inWholeMinutes % 60
        val seconds: Long = duration.inWholeSeconds % 60

        val parts: MutableList<String> = mutableListOf()
        if (days > 0) parts.add("${days}d")
        if (hours > 0) parts.add("${hours}h")
        if (minutes > 0) parts.add("${minutes}m")
        if (seconds > 0 || parts.isEmpty()) parts.add("${seconds}s") // Fallback to 0s if instantaneous

        return "Duration: ${parts.joinToString(" ")}"
    }
}