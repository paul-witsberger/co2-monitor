package com.example.umco2monitor.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.umco2monitor.ble.BluetoothHandler
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

/**
 * Represents the UI state for the Home Screen.
 *
 * @property co2Value The current CO2 reading, or null if unavailable.
 * @property temperatureValue The current temperature reading, or null if unavailable.
 * @property humidityValue The current humidity reading, or null if unavailable.
 */
data class HomeUiState(
    val co2Value: UShort? = null,
    val temperatureValue: Float? = null,
    val humidityValue: Float? = null
)

/**
 * ViewModel managing the live data streams for the Home Screen.
 */
@HiltViewModel
class HomeViewModel @Inject constructor() : ViewModel() {

    /**
     * The observable state flow containing live sensor data.
     */
    val uiState: StateFlow<HomeUiState> = combine(
        BluetoothHandler.co2Value,
        BluetoothHandler.temperatureValue,
        BluetoothHandler.humidityValue
    ) { co2: UShort?, temp: Float?, humid: Float? ->
        HomeUiState(
            co2Value = co2,
            temperatureValue = temp,
            humidityValue = humid
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = HomeUiState()
    )
}