package com.example.umco2monitor.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.umco2monitor.data.AlertType

/**
 * A reusable UI component that displays a setting title, a description, and a row of selectable
 * chips for choosing an AlertType priority.
 *
 * @param title The name of the setting.
 * @param description A brief explanation of what the setting does.
 * @param selectedType The currently active AlertType.
 * @param onTypeSelected Callback invoked when the user selects a new AlertType.
 */
@Composable
fun AlertTypeSelectionRow(
    title: String,
    description: String,
    selectedType: AlertType,
    onTypeSelected: (AlertType) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(text = title, style = MaterialTheme.typography.titleMedium)
        Text(text = description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            AlertType.entries.forEach { type: AlertType ->
                FilterChip(
                    selected = type == selectedType,
                    onClick = { onTypeSelected(type) },
                    label = { Text(type.name) }
                )
            }
        }
    }
}