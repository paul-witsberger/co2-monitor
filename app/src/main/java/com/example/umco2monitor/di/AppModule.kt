package com.example.umco2monitor.di

import android.content.Context
import com.example.umco2monitor.AlarmPreferencesManager
import com.example.umco2monitor.data.AlarmEventDao
import com.example.umco2monitor.data.AlarmEventRepository
import com.example.umco2monitor.data.SensorDataDao
import com.example.umco2monitor.data.SensorDatabase
import com.example.umco2monitor.data.SensorRepository
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * Dagger Hilt module that provides singleton dependencies for the entire application.
 */
@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    /**
     * Provides the singleton instance of the [SensorDatabase].
     *
     * @param context The application context provided by Hilt.
     * @return The [SensorDatabase] instance.
     */
    @Provides
    @Singleton
    fun provideSensorDatabase(@ApplicationContext context: Context): SensorDatabase {
        return SensorDatabase.getInstance(context)
    }

    /**
     * Provides the Data Access Object for sensor readings.
     *
     * @param database The [SensorDatabase] provided by Hilt.
     * @return The [SensorDataDao].
     */
    @Provides
    @Singleton
    fun provideSensorDataDao(database: SensorDatabase): SensorDataDao {
        return database.sensorDataDao()
    }

    /**
     * Provides the [SensorRepository] used to access sensor data.
     *
     * @param dao The [SensorDataDao] provided by Hilt.
     * @return The [SensorRepository] instance.
     */
    @Provides
    @Singleton
    fun provideSensorRepository(dao: SensorDataDao): SensorRepository {
        return SensorRepository(dao)
    }

    /**
     * Provides the [AlarmPreferencesManager] used to store user settings.
     *
     * @param context The application context provided by Hilt.
     * @return The [AlarmPreferencesManager] instance.
     */
    @Provides
    @Singleton
    fun provideAlarmPreferencesManager(@ApplicationContext context: Context): AlarmPreferencesManager {
        return AlarmPreferencesManager(context)
    }

    /**
     * Provides the Data Access Object for alarm events.
     */
    @Provides
    @Singleton
    fun provideAlarmEventDao(database: SensorDatabase): AlarmEventDao {
        return database.alarmEventDao()
    }

    /**
     * Provides the [AlarmEventRepository] used to access alarm history.
     */
    @Provides
    @Singleton
    fun provideAlarmEventRepository(dao: AlarmEventDao): AlarmEventRepository {
        return AlarmEventRepository(dao)
    }
}