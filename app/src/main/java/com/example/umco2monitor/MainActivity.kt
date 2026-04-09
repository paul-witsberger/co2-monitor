package com.example.umco2monitor

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.umco2monitor.ble.BleConnectionState
import com.example.umco2monitor.service.MeasurementService
import com.example.umco2monitor.ui.navigation.AppNavigation
import com.example.umco2monitor.ui.theme.UMCO2MonitorTheme
import dagger.hilt.android.AndroidEntryPoint

/**
 * Main activity of the application. This is the entry point of the app, handling OS lifecycle,
 * permission requests, and battery optimization settings.
 */
@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    private val requestMultiplePermissions: ActivityResultLauncher<Array<String>> =
        registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { permissions: Map<String, Boolean> ->
            val fineLocationDenied: Boolean = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) false else permissions[Manifest.permission.ACCESS_FINE_LOCATION] == false
            val bluetoothConnectDenied: Boolean = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) permissions[Manifest.permission.BLUETOOTH_CONNECT] == false else false
            val bluetoothScanDenied: Boolean = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) permissions[Manifest.permission.BLUETOOTH_SCAN] == false else false

            if (fineLocationDenied || bluetoothConnectDenied || bluetoothScanDenied) {
                Toast.makeText(this, "Bluetooth and location permissions are required.", Toast.LENGTH_LONG).show()
                // TODO If you need to notify a ViewModel of this failure, it should ideally be broadcast or observed via the BluetoothHandler now.
            } else {
                checkAndStartMeasurementService()
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        requestInitialPermissions()

        checkAndStartMeasurementService()

        setContent {
            UMCO2MonitorTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    var showBatteryWarning: Boolean by remember { mutableStateOf(!isIgnoringBatteryOptimizations()) }

                    if (showBatteryWarning) {
                        BatteryOptimizationWarningDialog(
                            onDismiss = { showBatteryWarning = false },
                            onRequest = {
                                requestIgnoreBatteryOptimizations()
                                showBatteryWarning = false
                            }
                        )
                    }

                    AppNavigation()
                }
            }
        }
    }

    private fun requestInitialPermissions() {
        val initialPermissions: MutableList<String> = mutableListOf()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            initialPermissions.add(Manifest.permission.BLUETOOTH_SCAN)
            initialPermissions.add(Manifest.permission.BLUETOOTH_CONNECT)
        } else {
            initialPermissions.add(Manifest.permission.ACCESS_FINE_LOCATION)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            initialPermissions.add(Manifest.permission.POST_NOTIFICATIONS)
        }
        requestMultiplePermissions.launch(initialPermissions.toTypedArray())
    }

    /**
     * Re-requests required permissions if they were denied.
     */
    fun reRequestPermissions() {
        requestInitialPermissions()
    }

    /**
     * Opens the application settings to allow the user to manually grant permissions.
     */
    fun openAppSettings() {
        startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", packageName, null)))
    }

    /**
     * Checks if the app is currently exempt from battery optimizations.
     *
     * @return True if the app is ignoring battery optimizations, false otherwise.
     */
    private fun isIgnoringBatteryOptimizations(): Boolean {
        val powerManager: PowerManager = getSystemService(POWER_SERVICE) as PowerManager
        return powerManager.isIgnoringBatteryOptimizations(packageName)
    }

    /**
     * Launches the system dialog asking the user to ignore battery optimizations.
     */
    @SuppressLint("BatteryLife")
    private fun requestIgnoreBatteryOptimizations() {
        val intent: Intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
            data = Uri.parse("package:$packageName")
        }
        startActivity(intent)
    }

    /**
     * Shows a standard, swipeable notification when the background service is stopped.
     *
     * @param state The current BLE connection state to display in the notification.
     */
    @SuppressLint("MissingPermission")
    fun showOfflineNotification(state: BleConnectionState) {
        val manager: NotificationManager = this.getSystemService(NOTIFICATION_SERVICE) as NotificationManager

        val statusText: String = when (state) {
            is BleConnectionState.Disconnected -> "Status: Disconnected"
            is BleConnectionState.Scanning -> "Status: Scanning..."
            is BleConnectionState.Error -> "Status: Error"
            else -> return
        }

        val notificationIntent: Intent = Intent(this, MainActivity::class.java)
        val pendingIntent: PendingIntent = PendingIntent.getActivity(
            this,
            0,
            notificationIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val notification = NotificationCompat.Builder(this, "MeasurementServiceChannel")
            .setContentTitle("UM CO2 Monitor")
            .setContentText(statusText)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentIntent(pendingIntent)
            .setSilent(true)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()

        manager.notify(2, notification)
    }

    /**
     * Safely checks for POST_NOTIFICATIONS permission (required on Android 13+)
     * before spinning up the foreground service.
     */
    private fun checkAndStartMeasurementService() {
        val hasPostNotifications: Boolean = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }

        if (hasPostNotifications) {
            val serviceIntent: Intent = Intent(this, MeasurementService::class.java)
            ContextCompat.startForegroundService(this, serviceIntent)
        }
    }
}

/**
 * Dialog suggesting to the user to allow battery optimizations.
 *
 * @param onDismiss Callback when dialog is dismissed.
 * @param onRequest Callback when request button is clicked.
 */
@Composable
fun BatteryOptimizationWarningDialog(
    onDismiss: () -> Unit,
    onRequest: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = { TextButton(onClick = onRequest) { Text("Next") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Ignore") } },
        text = {
            Text(text = buildAnnotatedString {
                append("To ensure alarms sound even when your phone is asleep, it is ")
                withStyle(style = SpanStyle(fontWeight = FontWeight.Bold)) { append("strongly") }
                append(" recommended to allow this app to run without battery restrictions. This" +
                        " will result in slightly increased battery usage, but ensures that " +
                        "notifications are not suppressed when the phone is asleep.\n\n" +
                        "Please click 'Next' and select 'Allow' or 'Unrestricted'.")
            })
        },
        icon = {
            Icon(
                painter = painterResource(id = android.R.drawable.ic_dialog_alert),
                contentDescription = "Warning",
                tint = MaterialTheme.colorScheme.error
            )
        }
    )
}
