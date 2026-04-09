package com.example.umco2monitor.ui.eventLog

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.umco2monitor.data.AlarmEventEntity
import com.example.umco2monitor.data.AlarmEventRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

/**
 * Represents the UI state for the Event Log Screen.
 *
 * @property events The list of historical alarm events, ordered newest to oldest.
 */
data class EventLogUiState(
    val events: List<AlarmEventEntity> = emptyList()
)

/**
 * ViewModel managing the retrieval of historical alarm events.
 *
 * @param repository The repository for accessing alarm history.
 */
@HiltViewModel
class EventLogViewModel @Inject constructor(
    private val repository: AlarmEventRepository
) : ViewModel() {

    /**
     * The observable state flow containing the list of past alarms.
     */
    val uiState: StateFlow<EventLogUiState> = repository.allAlarmEvents
        .map { events: List<AlarmEventEntity> ->
            EventLogUiState(events = events)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000), // TODO should this be longer?
            initialValue = EventLogUiState()
        )
}