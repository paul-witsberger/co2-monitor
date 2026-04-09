package com.example.umco2monitor.ui.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.umco2monitor.data.SensorData
import com.example.umco2monitor.data.SensorDataEntity
import com.example.umco2monitor.data.SensorRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import javax.inject.Inject
import kotlin.time.Duration

/**
 * Represents the UI state for the History Screen.
 *
 * @property history The list of historical sensor data points.
 * @property settings The current settings for the historical plot.
 */
data class HistoryUiState(
    val history: List<SensorData> = emptyList(),
    val settings: HistorySettings = HistorySettings()
)

/**
 * ViewModel managing historical data retrieval and graph settings.
 *
 * @param repository The repository for accessing sensor data.
 */
@HiltViewModel
class HistoryViewModel @Inject constructor(
    private val repository: SensorRepository
) : ViewModel() {

    private val _settings: MutableStateFlow<HistorySettings> = MutableStateFlow(HistorySettings())

    /**
     * The observable state flow combining history data and plot settings.
     */
    val uiState: StateFlow<HistoryUiState> = combine(
        repository.allReadings,
        _settings
    ) { entities: List<SensorDataEntity>, currentSettings: HistorySettings ->
        val mappedData: List<SensorData> = entities.map { entity: SensorDataEntity ->
            SensorData(
                co2Value = entity.co2Reading,
                temperatureValue = entity.temperatureReading,
                humidityValue = entity.humidityReading,
                timestamp = entity.timestamp
            )
        }
        HistoryUiState(history = mappedData, settings = currentSettings)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = HistoryUiState()
    )

    /**
     * Updates the plot settings. Null parameters are ignored.
     *
     * @param showCo2 Whether to show the CO2 line.
     * @param showTemperature Whether to show the temperature line.
     * @param showHumidity Whether to show the humidity line.
     * @param timeRange The duration of time to display.
     */
    fun updateHistorySettings(
        showCo2: Boolean? = null,
        showTemperature: Boolean? = null,
        showHumidity: Boolean? = null,
        timeRange: Duration? = null
    ) {
        _settings.update { current: HistorySettings ->
            current.copy(
                showCo2 = showCo2 ?: current.showCo2,
                showTemperature = showTemperature ?: current.showTemperature,
                showHumidity = showHumidity ?: current.showHumidity,
                timeRange = timeRange ?: current.timeRange
            )
        }
    }
}