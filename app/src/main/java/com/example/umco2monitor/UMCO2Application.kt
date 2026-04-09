package com.example.umco2monitor

import android.app.Application
import com.example.umco2monitor.ble.BluetoothHandler
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class UMCO2Application : Application() {
    override fun onCreate() {
        super.onCreate()
        BluetoothHandler.initialize(this)
    }
}