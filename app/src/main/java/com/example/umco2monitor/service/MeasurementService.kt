package com.example.umco2monitor.service

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.umco2monitor.data.AppPreferencesManager
import com.example.umco2monitor.ble.BluetoothHandler
import com.example.umco2monitor.MainActivity
import com.example.umco2monitor.R
import com.example.umco2monitor.ble.BleConnectionState
import com.example.umco2monitor.data.AlarmEventRepository
import com.example.umco2monitor.data.SensorRepository
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import timber.log.Timber
import javax.inject.Inject

/**
 * A foreground service that ensures continuous BLE connection and data recording.
 */
@AndroidEntryPoint
class MeasurementService : Service() {

    @Inject lateinit var repository: SensorRepository
    @Inject lateinit var alarmEventRepository: AlarmEventRepository
    @Inject lateinit var preferencesManager: AppPreferencesManager
    @Inject lateinit var alarmNotifier: AlarmNotifier

    private val serviceScope: CoroutineScope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    private lateinit var dataLogger: DataLogger
    private lateinit var alarmMonitor: AlarmMonitor

    private var wakeLock: PowerManager.WakeLock? = null

    // Define the BroadcastReceiver to catch the button click
    private val dismissReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == ACTION_DISMISS_ALARM) {
                Timber.d("User dismissed the alarm via Broadcast.")
                val notificationId = intent.getIntExtra("NOTIFICATION_ID", -1)

                if (notificationId != -1 && ::alarmMonitor.isInitialized) {
                    alarmMonitor.muteAlarm(notificationId)
                }
            }
        }
    }

    /**
     * Called when the service is created.
     */
    override fun onCreate() {
        super.onCreate()
        Timber.d("MeasurementService is being created.")

        // Get the PowerManager
        val powerManager: PowerManager = getSystemService(POWER_SERVICE) as PowerManager

        // Create the WakeLock
        wakeLock = powerManager.newWakeLock(
            PowerManager.PARTIAL_WAKE_LOCK,
            "UMCO2Monitor::WakeLock"
        )

        // Acquire the lock
        // TODO should I set a timeout?
        wakeLock?.acquire()
        Timber.d("MeasurementService has acquired the wake lock.")

        dataLogger = DataLogger(repository, serviceScope)
        alarmMonitor = AlarmMonitor(serviceScope, preferencesManager, alarmNotifier, alarmEventRepository)

        // Register the BroadcastReceiver dynamically
        val filter = IntentFilter(ACTION_DISMISS_ALARM)
        ContextCompat.registerReceiver(this, dismissReceiver, filter,
            ContextCompat.RECEIVER_NOT_EXPORTED)

        // Observe the BLE state and update the notification dynamically
        BluetoothHandler.bleConnectionState.onEach { state: BleConnectionState ->
            val statusText: String = getStatusText(state)
            val manager: NotificationManager = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
            manager.notify(NOTIFICATION_ID, createServiceNotification(statusText))
        }.launchIn(serviceScope)
    }

    /**
     * Called when the service is destroyed.
     */
    override fun onDestroy() {
        super.onDestroy()
        Timber.d("MeasurementService is being destroyed.")
        serviceScope.cancel()

        // Unregister the receiver to prevent memory leaks
        unregisterReceiver(dismissReceiver)

        // Release the WakeLock
        if (wakeLock?.isHeld == true) {
            wakeLock?.release()
            Timber.d("Partial WakeLock released.")
        }
    }

    /**
     * Called when the service is started.
     *
     * @param intent The intent used to start the service.
     * @param flags Additional data about this start request.
     * @param startId A unique integer representing this specific request to start.
     * @return The return value indicates what semantics the system should use for the service's current started state.
     */
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        Timber.d("MeasurementService is starting.")
        createNotificationChannel()

        val currentState: BleConnectionState = BluetoothHandler.bleConnectionState.value
        val notification: Notification = createServiceNotification(getStatusText(currentState))

        // On API 33 and above, POST_NOTIFICATIONS permission is required
        val postNotificationsGranted: Boolean = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ActivityCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        } else {
            true // On API 32 and below, no runtime permission is needed
        }

        if (!postNotificationsGranted) {
            Timber.w("Cannot start foreground service: POST_NOTIFICATIONS permission not granted.")
            stopSelf()
            return START_NOT_STICKY
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }

        return START_STICKY
    }

    /**
     * Called when a client binds to the service.
     *
     * @param intent The intent used to bind to the service.
     * @return The IBinder for communication, or null if binding is not supported.
     */
    override fun onBind(intent: Intent?): IBinder? = null

    private fun getStatusText(state: BleConnectionState): String {
        return when (state) {
            is BleConnectionState.Connected -> "Status: Active"
            is BleConnectionState.Connecting -> "Status: Connecting"
            is BleConnectionState.Disconnected -> "Status: Disconnected"
            is BleConnectionState.Error -> "Status: Error"
            is BleConnectionState.Scanning -> "Status: Scanning"
        }
    }

    private fun createServiceNotification(statusText: String): Notification {
        val notificationIntent: Intent = Intent(this, MainActivity::class.java)
        val pendingIntent: PendingIntent = PendingIntent.getActivity(
            this,
            0,
            notificationIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("UM CO2 Monitor")
            .setContentText(statusText)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentIntent(pendingIntent)
            .setOngoing(true)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_LOW) // Move notification to "Silent" section
            .build()
    }

    private fun createNotificationChannel() {
        val serviceChannel: NotificationChannel = NotificationChannel(
            CHANNEL_ID,
            "Measurement Service",
            NotificationManager.IMPORTANCE_LOW
        )
        val manager: NotificationManager = getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(serviceChannel)
    }

    companion object {
        private const val NOTIFICATION_ID: Int = 1
        private const val CHANNEL_ID: String = "MeasurementServiceChannel"
        const val ACTION_DISMISS_ALARM = "com.example.umco2monitor.DISMISS_ALARM"
    }
}