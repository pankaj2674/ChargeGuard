package com.chargeguard.app

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.chargeguard.app.alerts.BatteryAlertManager
import com.chargeguard.app.data.ChargeGuardPrefs
import com.chargeguard.app.monitor.BatteryMonitor
import com.chargeguard.app.optimizer.SafeOptimizer
import com.chargeguard.app.service.ChargingMonitorService
import com.chargeguard.app.ui.components.AppFreezeScreen
import com.chargeguard.app.ui.components.BatterySafetyAlertsCard
import com.chargeguard.app.ui.components.LiveChargingDashboardCard
import com.chargeguard.app.ui.components.OptimizeForChargingCard
import com.chargeguard.app.ui.theme.AmoledBlack
import com.chargeguard.app.ui.theme.ChargeGreen
import com.chargeguard.app.ui.theme.ChargeGuardTheme
import com.chargeguard.app.ui.theme.TextPrimary
import com.chargeguard.app.ui.theme.TextSecondary

class MainActivity : ComponentActivity() {

    private lateinit var batteryMonitor: BatteryMonitor
    private lateinit var alertManager: BatteryAlertManager
    private lateinit var prefs: ChargeGuardPrefs

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (!granted) {
            Toast.makeText(
                this,
                "Notification permission is needed for overheat & charge limit alerts.",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        prefs = ChargeGuardPrefs(this)
        batteryMonitor = BatteryMonitor(this)
        alertManager = BatteryAlertManager(this)
        requestNotificationPermissionIfNeeded()

        if (prefs.backgroundMonitorEnabled) {
            toggleBackgroundService(
                enabled = true,
                overheatEnabled = prefs.overheatEnabled,
                overheatSoundEnabled = prefs.overheatSoundEnabled,
                chargeLimitEnabled = prefs.chargeLimitEnabled,
                targetLimitPercent = prefs.targetLimitPercent
            )
        }

        setContent {
            ChargeGuardTheme {
                ChargeGuardScreen()
            }
        }
    }

    override fun onStart() {
        super.onStart()
        batteryMonitor.start()
    }

    override fun onStop() {
        super.onStop()
        batteryMonitor.stop()
    }

    override fun onDestroy() {
        alertManager.stopAlarm()
        super.onDestroy()
    }

    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    @Composable
    private fun ChargeGuardScreen() {
        val batteryState by batteryMonitor.state.collectAsState()

        var selectedTab by remember { mutableIntStateOf(0) }
        var overheatEnabled by remember { mutableStateOf(prefs.overheatEnabled) }
        var overheatSoundEnabled by remember { mutableStateOf(prefs.overheatSoundEnabled) }
        var chargeLimitEnabled by remember { mutableStateOf(prefs.chargeLimitEnabled) }
        var targetLimitPercent by remember { mutableIntStateOf(prefs.targetLimitPercent) }
        var backgroundMonitorEnabled by remember { mutableStateOf(prefs.backgroundMonitorEnabled) }
        var isAlarmPlaying by remember { mutableStateOf(false) }

        LaunchedEffect(
            batteryState,
            overheatEnabled,
            overheatSoundEnabled,
            chargeLimitEnabled,
            targetLimitPercent
        ) {
            alertManager.evaluate(
                state = batteryState,
                overheatEnabled = overheatEnabled,
                overheatSoundEnabled = overheatSoundEnabled,
                chargeLimitEnabled = chargeLimitEnabled,
                targetLimitPercent = targetLimitPercent
            )
            isAlarmPlaying = alertManager.isAlarmPlaying()
        }

        Scaffold(
            containerColor = AmoledBlack
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(AmoledBlack)
                    .padding(innerPadding)
            ) {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                    Text(
                        text = "ChargeGuard",
                        fontSize = 26.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                    Text(
                        text = "Charging Monitor & Safe Optimizer",
                        fontSize = 13.sp,
                        color = TextSecondary
                    )
                }

                TabRow(
                    selectedTabIndex = selectedTab,
                    containerColor = AmoledBlack,
                    contentColor = ChargeGreen,
                    indicator = { tabPositions ->
                        TabRowDefaults.SecondaryIndicator(
                            modifier = Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                            color = ChargeGreen
                        )
                    }
                ) {
                    Tab(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        text = { Text("Dashboard") }
                    )
                    Tab(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        text = { Text("App Freeze") }
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                if (selectedTab == 0) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 16.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        LiveChargingDashboardCard(state = batteryState)

                        OptimizeForChargingCard(
                            canWriteSettings = SafeOptimizer.canWriteSettings(this@MainActivity),
                            onReduceBrightness = {
                                val applied = SafeOptimizer.reduceScreenBrightness(this@MainActivity)
                                if (applied) {
                                    Toast.makeText(
                                        this@MainActivity,
                                        "Screen brightness reduced for cooler charging.",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            },
                            onOpenWifi = { SafeOptimizer.openWifiSettings(this@MainActivity) },
                            onOpenBluetooth = { SafeOptimizer.openBluetoothSettings(this@MainActivity) },
                            onOpenLocation = { SafeOptimizer.openLocationSettings(this@MainActivity) },
                            onOpenSync = { SafeOptimizer.openSyncSettings(this@MainActivity) }
                        )

                        BatterySafetyAlertsCard(
                            overheatEnabled = overheatEnabled,
                            onOverheatToggle = {
                                overheatEnabled = it
                                prefs.overheatEnabled = it
                            },
                            overheatSoundEnabled = overheatSoundEnabled,
                            onOverheatSoundToggle = {
                                overheatSoundEnabled = it
                                prefs.overheatSoundEnabled = it
                            },
                            chargeLimitEnabled = chargeLimitEnabled,
                            onChargeLimitToggle = {
                                chargeLimitEnabled = it
                                prefs.chargeLimitEnabled = it
                            },
                            targetLimitPercent = targetLimitPercent,
                            onTargetLimitChange = {
                                targetLimitPercent = it
                                prefs.targetLimitPercent = it
                            },
                            backgroundMonitorEnabled = backgroundMonitorEnabled,
                            onBackgroundMonitorToggle = { enabled ->
                                backgroundMonitorEnabled = enabled
                                prefs.backgroundMonitorEnabled = enabled
                                toggleBackgroundService(
                                    enabled = enabled,
                                    overheatEnabled = overheatEnabled,
                                    overheatSoundEnabled = overheatSoundEnabled,
                                    chargeLimitEnabled = chargeLimitEnabled,
                                    targetLimitPercent = targetLimitPercent
                                )
                            },
                            onOpenBatteryOptimization = {
                                SafeOptimizer.openBatteryOptimizationSettings(this@MainActivity)
                            },
                            isAlarmPlaying = isAlarmPlaying,
                            onStopAlarm = {
                                alertManager.stopAlarm()
                                isAlarmPlaying = false
                            }
                        )

                        Spacer(modifier = Modifier.height(16.dp))
                    }
                } else {
                    AppFreezeScreen(prefs = prefs)
                }
            }
        }
    }

    private fun toggleBackgroundService(
        enabled: Boolean,
        overheatEnabled: Boolean,
        overheatSoundEnabled: Boolean,
        chargeLimitEnabled: Boolean,
        targetLimitPercent: Int
    ) {
        val serviceIntent = Intent(this, ChargingMonitorService::class.java).apply {
            putExtra(ChargingMonitorService.EXTRA_OVERHEAT_ENABLED, overheatEnabled)
            putExtra(ChargingMonitorService.EXTRA_OVERHEAT_SOUND, overheatSoundEnabled)
            putExtra(ChargingMonitorService.EXTRA_CHARGE_LIMIT_ENABLED, chargeLimitEnabled)
            putExtra(ChargingMonitorService.EXTRA_TARGET_LIMIT, targetLimitPercent)
        }
        if (enabled) {
            ContextCompat.startForegroundService(this, serviceIntent)
        } else {
            stopService(serviceIntent)
        }
    }
}
