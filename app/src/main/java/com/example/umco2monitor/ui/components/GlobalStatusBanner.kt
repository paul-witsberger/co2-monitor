package com.example.umco2monitor.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.umco2monitor.ble.BleConnectionState

/**
 * A persistent banner displayed at the top of the application to show the current sensor status.
 *
 * @param connectionState The current state of the BLE connection.
 */
@Composable
fun GlobalStatusBanner(
    connectionState: BleConnectionState
) {
    val statusColor: Color = when (connectionState) {
        is BleConnectionState.Connected -> Color.Green
        is BleConnectionState.Connecting,
        is BleConnectionState.Scanning -> Color(0xFFFFA500) // Orange
        is BleConnectionState.Disconnected,
        is BleConnectionState.Error -> MaterialTheme.colorScheme.error
    }

    val statusText: String = when (connectionState) {
        is BleConnectionState.Connected -> "Sensor Connected"
        is BleConnectionState.Connecting -> "Connecting..."
        is BleConnectionState.Scanning -> "Scanning..."
        is BleConnectionState.Disconnected -> "Sensor Disconnected"
        is BleConnectionState.Error -> "Connection Error"
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surfaceVariant,
        shadowElevation = 4.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            // Status Indicator Dot
            Box(
                modifier = Modifier
                    .size(12.dp)
                    .clip(CircleShape)
                    .background(statusColor)
            )

            Spacer(modifier = Modifier.width(8.dp))

            // Status Text
            Text(
                text = statusText,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}