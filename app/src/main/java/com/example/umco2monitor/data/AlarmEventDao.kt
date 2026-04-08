package com.example.umco2monitor.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

/**
 * Data Access Object for historical alarm events.
 */
@Dao
interface AlarmEventDao {

    /**
     * Inserts a new alarm event.
     * @return The automatically generated ID of the newly inserted row.
     */
    @Insert
    suspend fun insert(event: AlarmEventEntity): Long

    /**
     * Updates an existing alarm event (e.g., to mark it as resolved or update minimum CO2).
     */
    @Update
    suspend fun update(event: AlarmEventEntity)

    /**
     * Retrieves all alarm events, ordered from newest to oldest.
     */
    @Query("SELECT * FROM alarm_events ORDER BY triggeredAt DESC")
    fun getAllAlarmEvents(): Flow<List<AlarmEventEntity>>

    /**
     * Clears all alarm history.
     */
    @Query("DELETE FROM alarm_events")
    suspend fun deleteAll()
}