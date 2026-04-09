package com.example.umco2monitor.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.umco2monitor.data.AlarmPreferences
import com.example.umco2monitor.data.AlertType
import com.example.umco2monitor.data.AppPreferencesManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * ViewModel managing the user's customizable settings.
 *
 * @param preferencesManager The repository handling DataStore persistence.
 */
@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val preferencesManager: AppPreferencesManager
) : ViewModel() {

    /**
     * The observable state flow containing the current user preferences.
     */
    val uiState: StateFlow<AlarmPreferences> = preferencesManager.preferencesFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = AlarmPreferences()
        )

    /**
     * Updates the alarm type for initial CO2 outages.
     *
     * @param type The newly selected alert type.
     */
    fun updateInitialOutageType(type: AlertType) {
        viewModelScope.launch {
            val currentPrefs: AlarmPreferences = uiState.value
            preferencesManager.updatePreferences(currentPrefs.copy(initialOutageType = type))
        }
    }

    /**
     * Updates the alarm type for sustained CO2 outages.
     *
     * @param type The newly selected alert type.
     */
    fun updateSustainedOutageType(type: AlertType) {
        viewModelScope.launch {
            val currentPrefs: AlarmPreferences = uiState.value
            preferencesManager.updatePreferences(currentPrefs.copy(sustainedOutageType = type))
        }
    }

    /**
     * Updates the notification type for returning to normal CO2 levels.
     *
     * @param type The newly selected alert type.
     */
    fun updateReturnToNormalType(type: AlertType) {
        viewModelScope.launch {
            val currentPrefs: AlarmPreferences = uiState.value
            preferencesManager.updatePreferences(currentPrefs.copy(returnToNormalType = type))
        }
    }

    /**
     * Updates the alarm type for when the Bluetooth connection is lost.
     *
     * @param type The newly selected alert type.
     */
    fun updateConnectionLostType(type: AlertType) {
        viewModelScope.launch {
            val currentPrefs: AlarmPreferences = uiState.value
            preferencesManager.updatePreferences(currentPrefs.copy(connectionLostType = type))
        }
    }
}