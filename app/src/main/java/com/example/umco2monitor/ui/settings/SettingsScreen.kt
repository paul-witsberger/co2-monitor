package com.example.umco2monitor.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.umco2monitor.data.AlarmPreferences
import com.example.umco2monitor.ui.components.AlertTypeSelectionRow

/**
 * Screen allowing the user to configure alarm priorities and other app settings.
 *
 * @param viewModel The Hilt-injected ViewModel for this screen.
 */
@Composable
fun SettingsScreen(viewModel: SettingsViewModel = hiltViewModel()) {
    val uiState: AlarmPreferences by viewModel.uiState.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(24.dp)
    ) {
        Text("Alarm Configurations", style = MaterialTheme.typography.headlineMedium)
        Spacer(modifier = Modifier.height(8.dp))

        AlertTypeSelectionRow(
            title = "Initial Outage Alert",
            description = "Triggered immediately when CO2 leaves the acceptable range.",
            selectedType = uiState.initialOutageType,
            onTypeSelected = { viewModel.updateInitialOutageType(it) }
        )

        AlertTypeSelectionRow(
            title = "Sustained Outage Alert",
            description = "Triggered when CO2 remains outside the acceptable range for over 30 seconds.",
            selectedType = uiState.sustainedOutageType,
            onTypeSelected = { viewModel.updateSustainedOutageType(it) }
        )

        AlertTypeSelectionRow(
            title = "Return to Normal Alert",
            description = "Triggered when the CO2 levels return to safe baseline levels.",
            selectedType = uiState.returnToNormalType,
            onTypeSelected = { viewModel.updateReturnToNormalType(it) }
        )

        AlertTypeSelectionRow(
            title = "Connection Lost Alert",
            description = "Triggered when the Bluetooth connection is unexpectedly dropped.",
            selectedType = uiState.connectionLostType,
            onTypeSelected = { viewModel.updateConnectionLostType(it) }
        )

        Spacer(modifier = Modifier.height(32.dp))
    }
}