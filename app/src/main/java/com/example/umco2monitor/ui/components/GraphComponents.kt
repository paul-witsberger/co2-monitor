package com.example.umco2monitor.ui.components

import android.graphics.Paint
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.umco2monitor.R
import com.example.umco2monitor.data.SensorData
import com.example.umco2monitor.ui.history.HistorySettings
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.log10
import kotlin.math.pow
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

private enum class AxisPosition { LEFT, RIGHT }

private data class AxisRange(
    val yMin: Float,
    val yMax: Float,
    val niceRange: Pair<Double, Double>
)

private class AxisConfig(
    val name: String,
    val color: Color,
    val isVisible: Boolean,
    val valueSelector: (SensorData) -> Float,
    var position: AxisPosition = AxisPosition.LEFT
)

/**
 * Plots sensor history data onto a canvas.
 *
 * @param data A list of historical sensor data points.
 * @param settings Current plot settings.
 */
@Composable
fun SensorPlot(data: List<SensorData>, settings: HistorySettings) {
    val maize: Color = colorResource(id = R.color.michigan_maize)

    var scale: Float by remember { mutableFloatStateOf(1f) }
    var timeShift: Duration by remember { mutableStateOf(Duration.ZERO) }

    LaunchedEffect(settings.timeRange) {
        scale = 1f
        timeShift = Duration.ZERO
    }

    val paddingLeftDp: androidx.compose.ui.unit.Dp = 55.dp
    val paddingRightDp: androidx.compose.ui.unit.Dp = 55.dp
    val paddingTopDp: androidx.compose.ui.unit.Dp = 10.dp
    val paddingBottomDp: androidx.compose.ui.unit.Dp = 40.dp

    val axisConfigs: List<AxisConfig> = listOf(
        AxisConfig("CO2", maize, settings.showCo2, { it.co2Value.toFloat() }),
        AxisConfig("Humidity", Color.Cyan, settings.showHumidity, { it.humidityValue }),
        AxisConfig("Temperature", Color.Red, settings.showTemperature, { it.temperatureValue })
    )

    var isLeftOccupied = false
    axisConfigs.filter { it.isVisible }.forEach { config: AxisConfig ->
        if (!isLeftOccupied) {
            config.position = AxisPosition.LEFT
            isLeftOccupied = true
        } else {
            config.position = AxisPosition.RIGHT
        }
    }

    Canvas(modifier = Modifier
        .fillMaxSize()
        .pointerInput(settings) {
            detectTransformGestures { centroid: Offset, pan: Offset, zoom: Float, _: Float ->
                val paddingLeftPx: Float = paddingLeftDp.toPx()
                val paddingRightPx: Float = paddingRightDp.toPx()
                val plotWidth: Float = size.width - paddingLeftPx - paddingRightPx
                if (plotWidth <= 0f) return@detectTransformGestures

                val oldScale: Float = scale
                val oldVisibleDuration: Duration = settings.timeRange / oldScale.toDouble()

                val newScale: Float = (scale * zoom).coerceIn(0.1f, 20f)
                scale = newScale
                val newVisibleDuration: Duration = settings.timeRange / newScale.toDouble()

                val panInDuration: Duration = oldVisibleDuration * (pan.x / plotWidth).toDouble()

                val durationChangeFromZoom: Duration = oldVisibleDuration - newVisibleDuration
                val zoomShift: Duration = durationChangeFromZoom * (1.0 - (centroid.x - paddingLeftPx) / plotWidth).coerceIn(0.0, 1.0)

                timeShift += panInDuration + zoomShift
                timeShift = timeShift.coerceAtLeast(Duration.ZERO)
            }
        }
    ) {
        val paddingLeftPx: Float = paddingLeftDp.toPx()
        val paddingRightPx: Float = paddingRightDp.toPx()
        val paddingTopPx: Float = paddingTopDp.toPx()
        val paddingBottomPx: Float = paddingBottomDp.toPx()
        val plotWidth: Float = size.width - paddingLeftPx - paddingRightPx

        val now: Instant = Clock.System.now()
        val visibleDuration: Duration = settings.timeRange / scale.toDouble()
        val endTime: Instant = now - timeShift
        val startTime: Instant = endTime - visibleDuration

        val startMs: Long = startTime.toEpochMilliseconds()
        val endMs: Long = endTime.toEpochMilliseconds()
        val durationMs: Double = visibleDuration.inWholeMilliseconds.toDouble()

        val dynamicRanges: Map<AxisConfig, AxisRange> = axisConfigs.filter { it.isVisible }.associateWith { config: AxisConfig ->
            val valuesInView: List<Float> = data
                .filter { it.timestamp in startTime..endTime }
                .map(config.valueSelector)

            val minVal: Float = valuesInView.minOrNull() ?: 0f
            val maxVal: Float = valuesInView.maxOrNull() ?: (if (config.name == "CO2") 1000f else 100f)

            val spread: Float = (maxVal - minVal).coerceAtLeast(if (config.name == "CO2") 100f else 5f)
            val yMin: Float = minVal - spread * 0.1f
            val yMax: Float = maxVal + spread * 0.1f

            AxisRange(yMin, yMax, getNiceRange(yMin.toDouble(), yMax.toDouble()))
        }

        fun getX(timestamp: Long): Float {
            val progress: Double = (timestamp - startMs) / durationMs
            return (paddingLeftPx + progress * plotWidth).toFloat()
        }

        val gridLineCount = 4

        dynamicRanges.forEach { (axis: AxisConfig, range: AxisRange) ->
            drawYAxis(axis, range, gridLineCount, paddingLeftPx, paddingRightPx, paddingTopPx, paddingBottomPx)
        }

        clipRect(left = paddingLeftPx, top = paddingTopPx, right = size.width - paddingRightPx, bottom = size.height - paddingBottomPx) {
            dynamicRanges.entries.firstOrNull()?.let { entry: Map.Entry<AxisConfig, AxisRange> ->
                drawYGridlines(entry.value, gridLineCount, paddingLeftPx, paddingRightPx, paddingTopPx, paddingBottomPx)
            }

            val visibleData: List<SensorData> = data.filter { it.timestamp in startTime..endTime }
            val maxDrawPoints = 1000
            val step: Int = (visibleData.size / maxDrawPoints).coerceAtLeast(1)
            val sampledDataForDrawing: List<SensorData> = if (step > 1) {
                visibleData.filterIndexed { index: Int, _: SensorData -> index % step == 0 }
            } else {
                visibleData
            }

            dynamicRanges.entries.reversed().forEach { (axis: AxisConfig, range: AxisRange) ->
                drawSeries(
                    data = sampledDataForDrawing,
                    valueSelector = axis.valueSelector,
                    minVal = range.yMin,
                    maxVal = range.yMax,
                    color = axis.color,
                    getX = ::getX,
                    maxGapMs = 60000L,
                    paddingTop = paddingTopPx,
                    paddingBottom = paddingBottomPx
                )
            }
        }

        val xLabelPaint: Paint = Paint().apply {
            isAntiAlias = true
            color = android.graphics.Color.WHITE
            textSize = 10.sp.toPx()
            textAlign = Paint.Align.CENTER
        }

        val interval: Duration = getNiceTimeInterval(visibleDuration, gridLineCount)
        val firstTickMs: Long = ceil(startMs / interval.inWholeMilliseconds.toDouble()).toLong() * interval.inWholeMilliseconds

        val labelWidthEstimate: Float = 75.dp.toPx()
        val pixelsPerTick: Double = (interval.inWholeMilliseconds.toDouble() / durationMs) * plotWidth
        val indexStep: Int = ceil(labelWidthEstimate / pixelsPerTick).toInt().coerceAtLeast(1)

        var count = 0
        var labelMs: Long = firstTickMs
        while (labelMs <= endMs) {
            if (count % indexStep == 0) {
                val x: Float = getX(labelMs)
                if (x in (paddingLeftPx - 2f)..(size.width - paddingRightPx + 2f)) {
                    drawContext.canvas.nativeCanvas.drawText(
                        formatTimestamp(labelMs, visibleDuration),
                        x,
                        size.height - paddingBottomPx + 22.dp.toPx(),
                        xLabelPaint
                    )
                }
            }
            labelMs += interval.inWholeMilliseconds
            count++
        }
    }
}

internal fun getNiceTimeInterval(duration: Duration, targetTicks: Int = 4): Duration {
    val niceDurations: List<Duration> = listOf(
        1.seconds, 2.seconds, 5.seconds, 10.seconds, 15.seconds, 30.seconds,
        1.minutes, 2.minutes, 5.minutes, 10.minutes, 15.minutes, 30.minutes,
        1.hours, 2.hours, 3.hours, 4.hours, 6.hours, 12.hours,
        1.days, 2.days, 7.days
    )

    val targetInterval: Duration = duration / targetTicks.toDouble()

    return niceDurations.firstOrNull { it >= targetInterval } ?: niceDurations.last()
}

private fun DrawScope.drawYGridlines(
    range: AxisRange,
    gridLines: Int,
    paddingLeft: Float,
    paddingRight: Float,
    paddingTop: Float,
    paddingBottom: Float
) {
    val plotHeight: Float = size.height - paddingTop - paddingBottom
    val (niceMin: Double, niceMax: Double) = range.niceRange

    for (index in 0..gridLines) {
        val value: Double = niceMin + index * (niceMax - niceMin) / gridLines
        val y: Float = size.height - paddingBottom - ((value - range.yMin) / (range.yMax - range.yMin) * plotHeight).toFloat()
        if (y < paddingTop - 1f || y > size.height - paddingBottom + 1f) continue
        if (index > 0) {
            drawLine(
                color = Color.Gray,
                start = Offset(paddingLeft, y),
                end = Offset(size.width - paddingRight, y),
                strokeWidth = 1f,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 5f))
            )
        }
    }
}

private fun DrawScope.drawYAxis(
    axis: AxisConfig,
    range: AxisRange,
    gridLines: Int,
    paddingLeft: Float,
    paddingRight: Float,
    paddingTop: Float,
    paddingBottom: Float
) {
    val plotHeight: Float = size.height - paddingTop - paddingBottom
    val yLabelPaint: Paint = Paint().apply {
        isAntiAlias = true
        color = axis.color.toArgb()
        textSize = 16.sp.toPx()
    }
    val (niceMin: Double, niceMax: Double) = range.niceRange

    for (index in 0..gridLines) {
        val value: Double = niceMin + index * (niceMax - niceMin) / gridLines
        val y: Float = size.height - paddingBottom - ((value - range.yMin) / (range.yMax - range.yMin) * plotHeight).toFloat()
        if (y < paddingTop - 1f || y > size.height - paddingBottom + 1f) continue

        val label: String = if (axis.name == "CO2") "${value.toInt()}" else "%.1f".format(value)
        val labelX: Float = if (axis.position == AxisPosition.LEFT) {
            paddingLeft - yLabelPaint.measureText(label) - 4.dp.toPx()
        } else {
            size.width - paddingRight + 4.dp.toPx()
        }
        drawContext.canvas.nativeCanvas.drawText(label, labelX, y + yLabelPaint.textSize / 2, yLabelPaint)
    }
}

private fun formatTimestamp(timestamp: Long, range: Duration): String {
    val format: String = when {
        range > 2.days -> "MM/dd"
        range > 1.hours -> "HH:mm"
        else -> "HH:mm:ss"
    }
    return SimpleDateFormat(format, Locale.getDefault()).format(Date(timestamp))
}

internal fun getNiceRange(min: Double, max: Double, ticks: Int = 4): Pair<Double, Double> {
    if (min == max) return Pair(min - 1.0, max + 1.0)

    val range: Double = max - min
    val unroundedTickSize: Double = range / ticks

    val x: Double = ceil(log10(unroundedTickSize) - 1.0)
    val pow10x: Double = 10.0.pow(x)
    val niceTick: Double = ceil(unroundedTickSize / pow10x) * pow10x

    val epsilon = 1e-10
    val niceMin: Double = floor((min / niceTick) + epsilon) * niceTick
    val niceMax: Double = ceil((max / niceTick) - epsilon) * niceTick

    return Pair(niceMin, niceMax)
}

fun DrawScope.drawSeries(
    data: List<SensorData>,
    valueSelector: (SensorData) -> Float,
    minVal: Float,
    maxVal: Float,
    color: Color,
    getX: (Long) -> Float,
    maxGapMs: Long,
    paddingTop: Float,
    paddingBottom: Float
) {
    val path: Path = Path()
    var lastTimestamp: Long? = null
    val plotHeight: Float = size.height - paddingTop - paddingBottom

    data.forEach { sensorData: SensorData ->
        val currentTimestamp: Long = sensorData.timestamp.toEpochMilliseconds()
        val x: Float = getX(currentTimestamp)

        val rawY: Float = valueSelector(sensorData)
        val normalizedY: Float = if (maxVal == minVal) 0.5f else (rawY - minVal) / (maxVal - minVal)
        val y: Float = size.height - paddingBottom - (normalizedY.coerceIn(0f, 1f) * plotHeight)

        val isFirstPoint: Boolean = lastTimestamp == null
        if (isFirstPoint) {
            path.moveTo(x, y)
        } else {
            val gap: Long = abs(currentTimestamp - (lastTimestamp))
            if (gap > maxGapMs) {
                path.moveTo(x, y)
            } else {
                path.lineTo(x, y)
            }
        }
        lastTimestamp = currentTimestamp
    }
    drawPath(path = path, color = color, style = Stroke(width = 2.dp.toPx()))
}
