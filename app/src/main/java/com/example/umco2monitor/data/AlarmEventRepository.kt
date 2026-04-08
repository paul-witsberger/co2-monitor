package com.example.umco2monitor.data

import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Repository abstracting the database logic for alarm events.
 * Note the @Inject constructor telling Hilt how to build this!
 */
@Singleton
class AlarmEventRepository @Inject constructor(private val dao: AlarmEventDao) {

    val allAlarmEvents: Flow<List<AlarmEventEntity>> = dao.getAllAlarmEvents()

    suspend fun insert(event: AlarmEventEntity): Long {
        return dao.insert(event)
    }

    suspend fun update(event: AlarmEventEntity) {
        dao.update(event)
    }
}