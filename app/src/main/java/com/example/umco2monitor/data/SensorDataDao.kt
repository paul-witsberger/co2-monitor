package com.example.umco2monitor.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow
import kotlin.time.Instant

/**
 * The Data Access Object for the Room database.
 */
@Dao
interface SensorDataDao {
    /**
     * Inserts a new sensor reading into the database.
     * @param sensorData The [SensorDataEntity] to insert.
     */
    @Insert
    suspend fun insert(sensorData: SensorDataEntity)

    /**
     * Retrieves all sensor readings from the database, ordered by timestamp descending.
     * @return A Flow emitting the list of all sensor readings.
     */
    @Query("SELECT * FROM sensor_data ORDER BY timestamp DESC")
    fun getAllReadings(): Flow<List<SensorDataEntity>>

    /**
     * Retrieves sensor readings within a specific time range.
     * @param start The start of the time range.
     * @param end The end of the time range.
     * @return A Flow emitting the list of sensor readings in the given range.
     */
    @Query("SELECT * FROM sensor_data WHERE timestamp BETWEEN :start AND :end")
    fun getReadingsInRange(start: Instant, end: Instant): Flow<List<SensorDataEntity>>

    /**
     * Deletes all sensor readings from the database.
     */
    @Query("DELETE FROM sensor_data")
    suspend fun deleteAll()

    /**
     * Deletes sensor readings within a specific time range.
     * @param start The start of the time range.
     * @param end The end of the time range.
     */
    @Query("DELETE FROM sensor_data WHERE timestamp BETWEEN :start AND :end")
    fun deleteReadingsInRange(start: Instant, end: Instant)
}