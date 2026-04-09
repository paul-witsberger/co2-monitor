package com.example.umco2monitor.ble

import com.welie.blessed.BluetoothPeripheral

/**
 * Data class representing a discovered BLE device.
 *
 * @property name The name of the discovered device.
 * @property address The MAC address of the device.
 * @property peripheral The BLE peripheral object.
 */
data class DiscoveredDevice(
    val name: String?,
    val address: String,
    val peripheral: BluetoothPeripheral
)

/**
 * Sealed interface representing the possible states of the BLE connection.
 */
sealed interface BleConnectionState {
    object Disconnected : BleConnectionState
    data class Scanning(val discoveredDevices: List<DiscoveredDevice>) : BleConnectionState
    data class Connecting(val deviceName: String?, val peripheral: BluetoothPeripheral? = null) : BleConnectionState
    data class Connected(val peripheral: BluetoothPeripheral) : BleConnectionState
    data class Error(val message: String) : BleConnectionState
}
