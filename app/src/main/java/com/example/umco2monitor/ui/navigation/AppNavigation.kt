package com.example.umco2monitor.ui.navigation

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.umco2monitor.ble.BluetoothHandler
import com.example.umco2monitor.ble.BleConnectionState
import com.example.umco2monitor.ui.components.GlobalStatusBanner
import com.example.umco2monitor.ui.eventLog.EventLogScreen
import com.example.umco2monitor.ui.history.HistoryScreen
import com.example.umco2monitor.ui.home.HomeScreen
import com.example.umco2monitor.ui.sensor.SensorScreen
import com.example.umco2monitor.ui.settings.SettingsScreen

// 1. Define the Routes and Icons
sealed class Screen(val route: String, val title: String, val icon: ImageVector) {
    object Home : Screen("home", "Home", Icons.Filled.Home)
    object Sensor : Screen("sensor", "Sensor", Icons.Filled.Bluetooth)
    object History : Screen("history", "History", Icons.Filled.Timeline)
    object EventLog : Screen("eventlog", "Log", Icons.Filled.List)
    object Settings : Screen("settings", "Settings", Icons.Filled.Settings)
}

@Composable
fun AppNavigation() {
    val navController = rememberNavController()

    val bleState: BleConnectionState by BluetoothHandler.bleConnectionState.collectAsState()

    val items = listOf(
        Screen.Home,
        Screen.Sensor,
        Screen.History,
        Screen.EventLog,
        Screen.Settings
    )

    // 2. The Scaffold wraps the entire app, providing the Bottom Bar
    Scaffold(
        topBar = {
            GlobalStatusBanner(connectionState = bleState)
        },
        bottomBar = {
            NavigationBar {
                val navBackStackEntry by navController.currentBackStackEntryAsState()
                val currentDestination = navBackStackEntry?.destination

                items.forEach { screen ->
                    NavigationBarItem(
                        icon = { Icon(screen.icon, contentDescription = screen.title) },
                        label = { Text(screen.title) },
                        selected = currentDestination?.hierarchy?.any { it.route == screen.route } == true,
                        onClick = {
                            navController.navigate(screen.route) {
                                // Pop up to the start destination to avoid massive back stacks
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true // Don't create multiple copies of the same screen
                                restoreState = true    // Restore state when returning to a previous tab
                            }
                        }
                    )
                }
            }
        }
    ) { innerPadding ->
        // 3. The NavHost controls which screen is currently visible
        NavHost(
            navController = navController,
            startDestination = Screen.Home.route,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(Screen.Home.route) { HomeScreen() }
            composable(Screen.Sensor.route) { SensorScreen() }
            composable(Screen.History.route) { HistoryScreen() }
            composable(Screen.EventLog.route) { EventLogScreen() }
            composable(Screen.Settings.route) { SettingsScreen() }
        }
    }
}