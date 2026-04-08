package com.example.umco2monitor.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlin.time.Clock
import kotlin.time.Instant

/**
 * Represents a historical alarm event in the database.
 *
 * @param id The unique ID of the event.
 * @param eventType The type of alarm (e.g., "HIGH_CO2", "LOW_CO2", "CONNECTION_LOST").
 * @param triggeredAt The exact time the alarm started.
 * @param resolvedAt The time the alarm was dismissed or returned to normal (null if ongoing).
 * @param minCo2 The lowest CO2 value recorded during this alarm event.
 */
@Entity(tableName = "alarm_events")
data class AlarmEventEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val eventType: String,
    val triggeredAt: Instant = Clock.System.now(),
    val resolvedAt: Instant? = null,
    val minCo2: UShort? = null
)