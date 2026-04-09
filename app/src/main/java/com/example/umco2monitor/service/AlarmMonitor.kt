package com.example.umco2monitor.service

import com.example.umco2monitor.data.AlarmEventEntity
import com.example.umco2monitor.data.AlarmEventRepository
import com.example.umco2monitor.data.AlarmPreferences
import com.example.umco2monitor.data.AppPreferencesManager
import com.example.umco2monitor.ble.BluetoothHandler
import com.example.umco2monitor.utils.MathUtils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import timber.log.Timber
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

private enum class AlarmStatus { NORMAL, INITIAL_ALARM, URGENT_ALARM }

/**
 * Tracks the state of an alarm, including its database ID so it can be updated.
 * @property status The current status of the alarm.
 * @property triggeredAt The time the alarm was triggered.
 * @property dbEventId The ID of the row in the database.
 * @property extremeCo2Value The highest/lowest value recorded during the alarm.
 */
private data class AlarmState(
    var status: AlarmStatus = AlarmStatus.NORMAL,
    var triggeredAt: Instant? = null,
    var dbEventId: Long? = null, // Tracks the Room DB row
    var extremeCo2Value: UShort? = null // Tracks the highest/lowest value hit during the alarm
)

/**
 * Contains the business logic for analyzing sensor data and triggering alarms.
 *
 * @param scope The coroutine scope for background processing.
 * @param preferencesManager Manages user-selected alarm priorities.
 * @param notifier The interface to the Android OS for showing notifications.
 * @param eventRepository The database repository to save historical alarm events.
 */
class AlarmMonitor(
    private val scope: CoroutineScope,
    private val preferencesManager: AppPreferencesManager,
    private val notifier: AlarmNotifier,
    private val eventRepository: AlarmEventRepository
) {
    private var currentPreferences: AlarmPreferences = AlarmPreferences()

    private val highCo2Alarm: AlarmState = AlarmState()
    private val lowCo2Alarm: AlarmState = AlarmState()

    // TODO: Expose these to AppPreferencesManager so the user can customize them
    private val lowCo2Threshold: UShort = 400u
    private val highCo2Threshold: UShort = 2000u

    private var watchdogJob: Job? = null
    private var smoothedCo2Ema: Float? = null

    init {
        observePreferences()
        observeSensorData()
    }

    private fun observePreferences() {
        preferencesManager.preferencesFlow
            .onEach { preferences: AlarmPreferences ->
                currentPreferences = preferences
            }
            .launchIn(scope)
    }

    private fun observeSensorData() {
        BluetoothHandler.co2Value
            .onEach { rawCo2: UShort? ->
                if (rawCo2 != null) {
                    resetWatchdog()

                    // Apply EMA smoothing to reduce false positives
                    val (smoothedCo2: UShort, newEma: Float) = MathUtils.calculateSmoothedUShort(
                        currentValue = rawCo2,
                        previousEma = smoothedCo2Ema
                    )
                    smoothedCo2Ema = newEma

                    checkAlarms(smoothedCo2)
                }
            }
            .launchIn(scope)
    }

    private fun resetWatchdog() {
        watchdogJob?.cancel()
        watchdogJob = scope.launch {
            delay(15.seconds)
            notifier.showAlarm(
                title = "Sensor Connection Lost",
                message = "No CO2 data received for 15 seconds. Check device and battery.",
                alertType = currentPreferences.connectionLostType,
                notificationId = WATCHDOG_NOTIFICATION_ID
            )
            // Log connection loss to database
            eventRepository.insert(AlarmEventEntity(eventType = "CONNECTION_LOST"))
        }
    }

    private suspend fun checkAlarms(co2Reading: UShort) {
        val now: Instant = Clock.System.now()
        val timeFormat: SimpleDateFormat = SimpleDateFormat("h:mm:ss a", Locale.getDefault())

        checkAlarmState(co2Reading, highCo2Threshold, true, highCo2Alarm, HIGH_CO2_NOTIFICATION_ID, now, timeFormat)
        checkAlarmState(co2Reading, lowCo2Threshold, false, lowCo2Alarm, LOW_CO2_NOTIFICATION_ID, now, timeFormat)
    }

    private suspend fun checkAlarmState(
        currentValue: UShort,
        threshold: UShort,
        isHighAlarm: Boolean,
        alarmState: AlarmState,
        notificationId: Int,
        now: Instant,
        timeFormat: SimpleDateFormat
    ) {
        val isOutOfRange: Boolean = if (isHighAlarm) currentValue > threshold else currentValue < threshold

        if (isOutOfRange) {
            // Track the most extreme value recorded during this alarm
            val isMoreExtreme: Boolean = alarmState.extremeCo2Value == null ||
                    (isHighAlarm && currentValue > alarmState.extremeCo2Value!!) ||
                    (!isHighAlarm && currentValue < alarmState.extremeCo2Value!!)

            if (isMoreExtreme) {
                alarmState.extremeCo2Value = currentValue
            }

            when (alarmState.status) {
                AlarmStatus.NORMAL -> {
                    alarmState.status = AlarmStatus.INITIAL_ALARM
                    alarmState.triggeredAt = now

                    val eventType: String = if (isHighAlarm) "HIGH_CO2" else "LOW_CO2"
                    val eventEntity: AlarmEventEntity = AlarmEventEntity(
                        eventType = eventType,
                        minCo2 = currentValue
                    )

                    // Insert into DB and save the ID
                    val insertedId: Long = eventRepository.insert(eventEntity)
                    alarmState.dbEventId = insertedId

                    val timeString: String = timeFormat.format(Date(now.toEpochMilliseconds()))
                    val direction: String = if (isHighAlarm) "exceeded" else "dropped below"

                    notifier.showAlarm(
                        title = "CO2 Alert",
                        message = "CO2 level $direction $threshold ppm at $timeString.",
                        alertType = currentPreferences.initialOutageType,
                        notificationId = notificationId
                    )
                }
                AlarmStatus.INITIAL_ALARM -> {
                    val duration: Duration = now - alarmState.triggeredAt!!
                    if (duration > 30.seconds) {
                        alarmState.status = AlarmStatus.URGENT_ALARM
                        val direction: String = if (isHighAlarm) "above" else "below"

                        notifier.showAlarm(
                            title = "Sustained CO2 Alert",
                            message = "CO2 level has been $direction $threshold ppm for over 30 seconds.",
                            alertType = currentPreferences.sustainedOutageType,
                            notificationId = notificationId
                        )
                    }
                }
                AlarmStatus.URGENT_ALARM -> {
                    // Update the DB row periodically if the extreme value changes
                    alarmState.dbEventId?.let { id: Long ->
                        eventRepository.update(AlarmEventEntity(
                            id = id.toInt(),
                            eventType = if (isHighAlarm) "HIGH_CO2" else "LOW_CO2",
                            triggeredAt = alarmState.triggeredAt!!,
                            minCo2 = alarmState.extremeCo2Value
                        ))
                    }
                }
            }
        } else {
            if (alarmState.status != AlarmStatus.NORMAL) {
                val timeString: String = timeFormat.format(Date(now.toEpochMilliseconds()))
                notifier.showAlarm(
                    title = "CO2 Level Normal",
                    message = "CO2 level returned to normal range at $timeString.",
                    alertType = currentPreferences.returnToNormalType,
                    notificationId = notificationId
                )

                notifier.resolveUrgentAlarm(notificationId)

                // Close out the event in the database
                alarmState.dbEventId?.let { id: Long ->
                    eventRepository.update(AlarmEventEntity(
                        id = id.toInt(),
                        eventType = if (isHighAlarm) "HIGH_CO2" else "LOW_CO2",
                        triggeredAt = alarmState.triggeredAt!!,
                        resolvedAt = now,
                        minCo2 = alarmState.extremeCo2Value
                    ))
                }

                // Reset the alarm state
                alarmState.status = AlarmStatus.NORMAL
                alarmState.triggeredAt = null
                alarmState.dbEventId = null
                alarmState.extremeCo2Value = null
            }
        }
    }

    /**
     * Called when the user manually dismisses the alarm, or when conditions return to normal.
     * @param notificationId The ID of the notification to mute.
     */
    fun muteAlarm(notificationId: Int) {
        notifier.resolveUrgentAlarm(notificationId)
        notifier.cancelNotification(notificationId)
        if (notificationId == WATCHDOG_NOTIFICATION_ID) {
            watchdogJob?.cancel()
        }
    }

    // TODO where should this function be called?
    /**
     * Called when the user manually dismisses the alarm, or when conditions return to normal.
     * @param notificationId The ID of the notification to mute.
     */
    fun dismissAlarm(notificationId: Int) {
        notifier.resolveUrgentAlarm(notificationId)

        when (notificationId) {
            HIGH_CO2_NOTIFICATION_ID -> {
                highCo2Alarm.status = AlarmStatus.NORMAL
                highCo2Alarm.triggeredAt = null
            }
            LOW_CO2_NOTIFICATION_ID -> {
                lowCo2Alarm.status = AlarmStatus.NORMAL
                lowCo2Alarm.triggeredAt = null
            }
        }
    }

    companion object {
        const val HIGH_CO2_NOTIFICATION_ID: Int = 101
        const val LOW_CO2_NOTIFICATION_ID: Int = 102
        const val WATCHDOG_NOTIFICATION_ID: Int = 103
    }
}