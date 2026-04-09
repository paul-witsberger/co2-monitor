package com.example.umco2monitor.ui.eventLog

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.math.MathUtils
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.umco2monitor.data.AlarmEventEntity
import com.example.umco2monitor.utils.MathUtils.formatEventDuration
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.time.Duration

/**
 * Screen displaying the history of triggered alarms and connection events.
 *
 * @param viewModel The Hilt-injected ViewModel for this screen.
 */
@Composable
fun EventLogScreen(viewModel: EventLogViewModel = hiltViewModel()) {
    val uiState: EventLogUiState by viewModel.uiState.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Text("Event Log", style = MaterialTheme.typography.headlineMedium)
        Spacer(modifier = Modifier.height(16.dp))

        if (uiState.events.isEmpty()) {
            Text(
                text = "No events recorded yet.",
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(uiState.events) { event: AlarmEventEntity ->
                    EventCard(event = event)
                }
            }
        }
    }
}

/**
 * A card displaying the details of a single alarm event.
 *
 * @param event The entity containing the alarm data.
 */
@Composable
fun EventCard(event: AlarmEventEntity) {
    val dateFormat: SimpleDateFormat = remember { SimpleDateFormat("MMM dd, yyyy - h:mm:ss a", Locale.getDefault()) }
    val triggeredTimeStr: String = dateFormat.format(Date(event.triggeredAt.toEpochMilliseconds()))

    val durationStr: String = formatEventDuration(
        triggeredAt = event.triggeredAt,
        resolvedAt = event.resolvedAt
    )

    val eventColor: Color = when (event.eventType) {
        "HIGH_CO2", "LOW_CO2" -> MaterialTheme.colorScheme.error
        "CONNECTION_LOST" -> MaterialTheme.colorScheme.tertiary
        else -> MaterialTheme.colorScheme.primary
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = event.eventType.replace("_", " "),
                    fontWeight = FontWeight.Bold,
                    color = eventColor
                )
                Text(
                    text = event.minCo2?.let { "Extreme: $it ppm" } ?: "",
                    style = MaterialTheme.typography.bodyMedium
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(text = "Triggered: $triggeredTimeStr", style = MaterialTheme.typography.bodyMedium)
            Text(text = durationStr, style = MaterialTheme.typography.bodyMedium)
        }
    }
}
