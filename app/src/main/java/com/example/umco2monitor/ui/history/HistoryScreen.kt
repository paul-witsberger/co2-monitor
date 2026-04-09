package com.example.umco2monitor.ui.history

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.umco2monitor.ui.components.SensorPlot
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes

/**
 * Screen displaying the historical data chart and settings.
 *
 * @param viewModel The Hilt-injected ViewModel for this screen.
 */
@Composable
fun HistoryScreen(viewModel: HistoryViewModel = hiltViewModel()) {
    val uiState: HistoryUiState by viewModel.uiState.collectAsState()

    val timeRanges: List<Pair<String, Duration>> = listOf(
        "15M" to 15.minutes,
        "1H" to 1.hours,
        "6H" to 6.hours,
        "24H" to 24.hours
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Text("Sensor History", style = MaterialTheme.typography.titleLarge)
        Spacer(modifier = Modifier.height(16.dp))

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(Color.DarkGray.copy(alpha = 0.8f))
        ) {
            SensorPlot(data = uiState.history, settings = uiState.settings)
        }

        Spacer(modifier = Modifier.height(16.dp))

        Text("Time Range", style = MaterialTheme.typography.labelLarge)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            timeRanges.forEach { (label: String, duration: Duration) ->
                FilterChip(
                    selected = uiState.settings.timeRange == duration,
                    onClick = { viewModel.updateHistorySettings(timeRange = duration) },
                    label = { Text(label) }
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Text("Visible Sensors", style = MaterialTheme.typography.labelLarge)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            FilterChip(
                selected = uiState.settings.showCo2,
                onClick = { viewModel.updateHistorySettings(showCo2 = !uiState.settings.showCo2) },
                label = { Text("CO2") }
            )
            FilterChip(
                selected = uiState.settings.showHumidity,
                onClick = { viewModel.updateHistorySettings(showHumidity = !uiState.settings.showHumidity) },
                label = { Text("Humid") }
            )
            FilterChip(
                selected = uiState.settings.showTemperature,
                onClick = { viewModel.updateHistorySettings(showTemperature = !uiState.settings.showTemperature) },
                label = { Text("Temp") }
            )
        }
    }
}