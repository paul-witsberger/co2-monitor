package com.example.umco2monitor.ui.sensor

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.umco2monitor.ble.BleConnectionState
import com.example.umco2monitor.ble.DiscoveredDevice

/**
 * The primary screen for managing the BLE connection to the sensor.
 *
 * @param viewModel The Hilt-injected ViewModel managing this screen's state.
 */
@Composable
fun SensorScreen(
    viewModel: SensorViewModel = hiltViewModel()
) {
    val uiState: SensorUiState by viewModel.uiState.collectAsState()

    Box(modifier = Modifier.fillMaxSize()) {
        when (val state: BleConnectionState = uiState.connectionState) {
            is BleConnectionState.Disconnected -> {
                // TODO: Move DisconnectedScreen from old MainActivity here
                DisconnectedScreen(onScanClicked = { viewModel.startScan() })
            }
            is BleConnectionState.Scanning -> {
                // TODO: Move ScanningScreen from old MainActivity here
                ScanningScreen(
                    devices = state.discoveredDevices,
                    onDeviceClicked = { device -> viewModel.connectToDevice(device) },
                    onStopScanClicked = { viewModel.stopScan() }
                )
            }
            is BleConnectionState.Connecting -> {
                // TODO: Move ConnectingScreen from old MainActivity here
                ConnectingScreen(
                    deviceName = state.deviceName,
                    onCancelClicked = { viewModel.disconnect() }
                )
            }
            is BleConnectionState.Connected -> {
                // TODO: Create a simple "Connected" management UI
                // (since live data is moving to the Home Screen)
                ConnectedManagementScreen(
                    deviceName = state.peripheral.name,
                    onDisconnectClicked = { viewModel.disconnect() }
                )
            }
            is BleConnectionState.Error -> {
                // TODO: Move ErrorScreen from old MainActivity here
                ErrorScreen(
                    message = state.message,
                    onRerequestClicked = { viewModel.startScan() },
                    onSettingsClicked = null,
                    firstButtonText = "Restart Scan"
                )
            }
        }
    }
}

/**
 * Screen showing disconnected state.
 *
 * @param onScanClicked Callback when scan button is clicked.
 */
@Composable
fun DisconnectedScreen(onScanClicked: () -> Unit) {
    Column(modifier = Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Text("Ready to scan for your sensor.")
        Spacer(modifier = Modifier.height(16.dp))
        Button(onClick = onScanClicked) { Text("Scan for Devices") }
    }
}

/**
 * Item representing a single discovered BLE device.
 *
 * @param device The discovered device.
 * @param onClick Callback when the device is clicked.
 */
@Composable
fun DeviceListItem(device: DiscoveredDevice, onClick: () -> Unit) {
    Card(modifier = Modifier
        .fillMaxWidth()
        .padding(vertical = 4.dp)
        .clickable(onClick = onClick), elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(text = device.name ?: "Unknown Device", fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(4.dp))
            Text(text = device.address)
        }
    }
}

/**
 * Screen showing scanning state.
 *
 * @param devices List of discovered devices.
 * @param onDeviceClicked Callback when a device is clicked.
 * @param onStopScanClicked Callback when stop scan button is clicked.
 */
@Composable
fun ScanningScreen(devices: List<DiscoveredDevice>, onDeviceClicked: (DiscoveredDevice) -> Unit, onStopScanClicked: () -> Unit) {
    Column(modifier = Modifier
        .fillMaxSize()
        .padding(16.dp)) {
        Text("Scanning...", style = MaterialTheme.typography.titleLarge, modifier = Modifier.align(Alignment.CenterHorizontally))
        Spacer(modifier = Modifier.height(16.dp))
        Box(modifier = Modifier
            .weight(1f)
            .fillMaxWidth()) {
            if (devices.isEmpty()) Text("No devices found yet...", modifier = Modifier.align(Alignment.Center))
            else LazyColumn { items(devices) { device: DiscoveredDevice -> DeviceListItem(device) { onDeviceClicked(device) } } }
        }
        Spacer(modifier = Modifier.height(16.dp))
        Button(onClick = onStopScanClicked, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.errorContainer, contentColor = MaterialTheme.colorScheme.onErrorContainer)) { Text("Stop Scan") }
    }
}

/**
 * Screen showing the connecting state.
 *
 * @param deviceName Name of the device currently being connected to.
 */
@Composable
fun ConnectingScreen(deviceName: String?, onCancelClicked: () -> Unit) {
    Column(modifier = Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        // Loading indicator
        CircularProgressIndicator()
        Spacer(modifier = Modifier.height(16.dp))
        Text("Connecting to ${deviceName ?: "Device"}...", style = MaterialTheme.typography.titleMedium)

        // Cancel Button
        Spacer(modifier = Modifier.height(32.dp))
        Button(
            onClick = onCancelClicked,
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.errorContainer,
                contentColor = MaterialTheme.colorScheme.onErrorContainer
            )
        ) {
            Text("Cancel")
        }
    }
}

/**
 * Screen showing error messages.
 *
 * @param message The error message to display.
 * @param onRerequestClicked Callback when primary button is clicked.
 * @param onSettingsClicked Callback to go to settings, if null button is hidden.
 * @param firstButtonText Text to display on the primary button.
 */
@Composable
fun ErrorScreen(message: String, onRerequestClicked: () -> Unit, onSettingsClicked: (() -> Unit)?, firstButtonText: String) {
    Column(modifier = Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Text("An Error Occurred", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.error)
        Spacer(modifier = Modifier.height(8.dp))
        Text(message, modifier = Modifier.padding(horizontal = 16.dp), textAlign = TextAlign.Center)
        Spacer(modifier = Modifier.height(16.dp))
        Button(onClick = onRerequestClicked) { Text(firstButtonText) }
        onSettingsClicked?.let { callback: () -> Unit -> Spacer(modifier = Modifier.height(8.dp)); Button(onClick = callback) { Text("Go to Settings") } }
    }
}

/**
 * Screen showing that the device is successfully connected, providing an option to disconnect.
 *
 * @param deviceName The name of the connected BLE device.
 * @param onDisconnectClicked Callback invoked when the user clicks the disconnect button.
 */
@Composable
fun ConnectedManagementScreen(
    deviceName: String?,
    onDisconnectClicked: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = Icons.Filled.CheckCircle,
            contentDescription = "Connected",
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(64.dp)
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = "Connected to ${deviceName ?: "Unknown Device"}",
            style = MaterialTheme.typography.titleLarge
        )
        Spacer(modifier = Modifier.height(32.dp))
        Button(
            onClick = onDisconnectClicked,
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.errorContainer,
                contentColor = MaterialTheme.colorScheme.onErrorContainer
            )
        ) {
            Text(text = "Disconnect")
        }
    }
}