package com.example.umco2monitor.ui.sensor

import android.Manifest
import android.app.Application
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.ActivityCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.umco2monitor.ble.BluetoothHandler
import com.example.umco2monitor.ble.BleConnectionState
import com.example.umco2monitor.ble.DiscoveredDevice
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import javax.inject.Inject

/**
 * Represents the comprehensive UI state for the Sensor Screen.
 *
 * @property connectionState The current Bluetooth connection status.
 */
data class SensorUiState(
    val connectionState: BleConnectionState = BleConnectionState.Disconnected
)

/**
 * ViewModel managing the BLE scanning and connection logic for the Sensor feature.
 *
 * @param application The application instance, used for permission checking.
 */
@HiltViewModel
class SensorViewModel @Inject constructor(
    private val application: Application
) : ViewModel() {

    private val _uiState: MutableStateFlow<SensorUiState> = MutableStateFlow(SensorUiState())

    /**
     * The observable state flow for the Sensor UI.
     */
    val uiState: StateFlow<SensorUiState> = _uiState.asStateFlow()

    init {
        // Observe the global BluetoothHandler state and map it to our UiState
        BluetoothHandler.bleConnectionState.onEach { state: BleConnectionState ->
            _uiState.update { currentState: SensorUiState ->
                currentState.copy(connectionState = state)
            }
        }.launchIn(viewModelScope)
    }

    /**
     * Starts a scan for BLE devices. Validates permissions before scanning.
     */
    fun startScan() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val scanGranted: Boolean = ActivityCompat.checkSelfPermission(application, Manifest.permission.BLUETOOTH_SCAN) == PackageManager.PERMISSION_GRANTED
            val connectGranted: Boolean = ActivityCompat.checkSelfPermission(application, Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED

            if (!scanGranted || !connectGranted) {
                _uiState.update { currentState: SensorUiState ->
                    currentState.copy(connectionState = BleConnectionState.Error("Permissions were denied. Please enable them in settings."))
                }
                return
            }
        }
        BluetoothHandler.startScan()
    }

    /**
     * Stops the current BLE scan.
     */
    fun stopScan() {
        BluetoothHandler.stopScan()
    }

    /**
     * Connects to the specified BLE device.
     *
     * @param device The discovered device to connect to.
     */
    fun connectToDevice(device: DiscoveredDevice) {
        BluetoothHandler.connect(device.peripheral)
    }

    /**
     * Disconnects from the currently connected BLE device.
     */
    fun disconnect() {
        when (val state: BleConnectionState = _uiState.value.connectionState) {
            is BleConnectionState.Connected -> {
                BluetoothHandler.disconnect(state.peripheral)
            }
            is BleConnectionState.Connecting -> {
                state.peripheral?.let { peripheral ->
                    BluetoothHandler.disconnect(peripheral)
                }
                _uiState.update { currentState: SensorUiState ->
                    currentState.copy(connectionState = BleConnectionState.Disconnected)
                }
            }
            else -> { /* No action needed if already disconnected or scanning */ }
        }
    }
}
    