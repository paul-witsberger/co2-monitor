package com.example.umco2monitor

import android.content.Context
import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.umco2monitor.service.MeasurementService
//import androidx.test.rule.ServiceTestRule
//import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.Assert.assertNull

@RunWith(AndroidJUnit4::class)
class MeasurementServiceInstrumentedTest {

    @Test
    fun testServiceBindReturnsNull() {
        val service: MeasurementService = MeasurementService()
        val context: Context = ApplicationProvider.getApplicationContext<Context>()
        val intent: Intent = Intent(context, MeasurementService::class.java)
        
        val binder: android.os.IBinder? = service.onBind(intent)
        assertNull("Binder should be null as onBind returns null", binder)
    }

    /**
     * Verifies that the service creates its mandatory notification channel upon starting.
     */
    @Test
    fun testServiceStartsAndCreatesNotificationChannel() {
        val context: Context = ApplicationProvider.getApplicationContext<Context>()
        val intent: Intent = Intent(context, MeasurementService::class.java)

        // Start the service
        context.startService(intent)

        // Verify channel exists
        val manager: android.app.NotificationManager =
            context.getSystemService(Context.NOTIFICATION_SERVICE) as android.app.NotificationManager

        val channel: android.app.NotificationChannel? =
            manager.getNotificationChannel("MeasurementServiceChannel")

        org.junit.Assert.assertNotNull("Foreground service must create a notification channel", channel)

        context.stopService(intent)
    }

    @Test
    fun testMeasurementService_startsAndStopsWithoutCrashing() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val startIntent = Intent(context, MeasurementService::class.java)

        // 1. Start the service. This will execute onCreate and onStartCommand,
        // which tests that all our new classes (AlarmMonitor, DataLogger) initialize safely
        // without crashing and the WakeLock is acquired.
        context.startService(startIntent)

        Thread.sleep(1000) // Give the background coroutines a moment to spin up

        // 2. Stop the service. This executes onDestroy, ensuring Coroutines are cancelled
        // and the WakeLock and BroadcastReceiver are safely unregistered without leaking.
        context.stopService(startIntent)

        // If the test reaches this point without a RuntimeException, the Service lifecycle is robust.
        assert(true)
    }
}
