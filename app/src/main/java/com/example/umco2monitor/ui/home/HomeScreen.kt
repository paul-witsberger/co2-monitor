package com.example.umco2monitor.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.umco2monitor.R

/**
 * The primary dashboard screen displaying live sensor readings.
 *
 * @param viewModel The Hilt-injected ViewModel for this screen.
 */
@Composable
fun HomeScreen(viewModel: HomeViewModel = hiltViewModel()) {
    val uiState: HomeUiState by viewModel.uiState.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text("Current Readings", style = MaterialTheme.typography.headlineMedium)
        Spacer(modifier = Modifier.height(32.dp))

        // TODO implement a "stale data" check to signify if the most recent update is old
        ReadingCard(
            label = "CO2",
            value = uiState.co2Value?.toString() ?: "--",
            unit = "ppm",
            color = colorResource(id = R.color.michigan_maize)
        )
        ReadingCard(
            label = "Humidity",
            value = uiState.humidityValue?.let { "%.1f".format(it) } ?: "--",
            unit = "%",
            color = Color.Cyan
        )
        ReadingCard(
            label = "Temperature",
            value = uiState.temperatureValue?.let { "%.1f".format(it) } ?: "--",
            unit = "°F",
            color = Color.Red
        )
    }
}

/**
 * Card representing a single sensor reading.
 *
 * @param label The name of the reading.
 * @param value The value string to display.
 * @param unit The unit of the reading.
 * @param color The accent color for the reading text.
 */
@Composable
fun ReadingCard(label: String, value: String, unit: String, color: Color) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Row(
            modifier = Modifier
                .padding(16.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(text = label, style = MaterialTheme.typography.labelLarge, color = color)
                Text(text = "$value $unit", style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.Bold)
            }
        }
    }
}