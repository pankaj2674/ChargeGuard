package com.chargeguard.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.BrightnessLow
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Thermostat
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chargeguard.app.model.BatteryState
import com.chargeguard.app.ui.theme.AmoledSurface
import com.chargeguard.app.ui.theme.AmoledSurfaceVariant
import com.chargeguard.app.ui.theme.ChargeBlue
import com.chargeguard.app.ui.theme.ChargeGreen
import com.chargeguard.app.ui.theme.OverheatRed
import com.chargeguard.app.ui.theme.TextSecondary
import com.chargeguard.app.ui.theme.WarningAmber

@Composable
fun LiveChargingDashboardCard(state: BatteryState) {
    val accentColor = when {
        state.isOverheating -> OverheatRed
        state.isCharging -> ChargeGreen
        else -> ChargeBlue
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = AmoledSurface),
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.35f))
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.BatteryChargingFull,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(28.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "${state.percentage}%",
                            fontSize = 34.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "${state.status.label} • ${state.plugType.label}",
                            fontSize = 13.sp,
                            color = accentColor
                        )
                        if (state.isCharging) {
                            Text(
                                text = formatEstimatedTime(state.estimatedChargeTimeMinutes),
                                fontSize = 12.sp,
                                color = TextSecondary
                            )
                        }
                    }
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = String.format("%.1f W", state.powerWatts),
                        fontSize = 24.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = accentColor
                    )
                    Text(
                        text = "Power",
                        fontSize = 12.sp,
                        color = TextSecondary
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            LinearProgressIndicator(
                progress = { (state.percentage / 100f).coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp)),
                color = accentColor,
                trackColor = AmoledSurfaceVariant
            )

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                MetricItem(
                    label = "Current",
                    value = "${state.currentMa.toInt()} mA"
                )
                MetricItem(
                    label = "Voltage",
                    value = String.format("%.2f V", state.voltageVolts)
                )
                MetricItem(
                    label = "Temp",
                    value = String.format("%.1f °C", state.temperatureCelsius),
                    valueColor = if (state.isOverheating) OverheatRed else MaterialTheme.colorScheme.onSurface
                )
                MetricItem(
                    label = "Health",
                    value = state.health.label,
                    valueColor = if (state.health.label == "Good") ChargeGreen else WarningAmber
                )
            }
        }
    }
}

@Composable
private fun MetricItem(
    label: String,
    value: String,
    valueColor: Color = MaterialTheme.colorScheme.onSurface
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
            color = valueColor
        )
        Text(
            text = label,
            fontSize = 12.sp,
            color = TextSecondary
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OptimizeForChargingCard(
    canWriteSettings: Boolean,
    onReduceBrightness: () -> Unit,
    onOpenWifi: () -> Unit,
    onOpenBluetooth: () -> Unit,
    onOpenLocation: () -> Unit,
    onOpenSync: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = AmoledSurface),
        border = BorderStroke(1.dp, AmoledSurfaceVariant)
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Text(
                text = "Optimize for Charging",
                fontSize = 17.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "Safe system shortcuts to reduce heat & background drain",
                fontSize = 12.sp,
                color = TextSecondary
            )

            Spacer(modifier = Modifier.height(12.dp))

            Button(
                onClick = onReduceBrightness,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = AmoledSurfaceVariant,
                    contentColor = ChargeGreen
                ),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.BrightnessLow,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (canWriteSettings) {
                        "Reduce Screen Brightness"
                    } else {
                        "Open Display Settings (Brightness)"
                    }
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                QuickSettingChip("Wi-Fi", Icons.Default.Wifi, onOpenWifi)
                QuickSettingChip("Bluetooth", Icons.Default.Bluetooth, onOpenBluetooth)
                QuickSettingChip("Location", Icons.Default.LocationOn, onOpenLocation)
                QuickSettingChip("Sync", Icons.Default.Sync, onOpenSync)
            }

            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(color = AmoledSurfaceVariant)
            Spacer(modifier = Modifier.height(10.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.DarkMode,
                    contentDescription = null,
                    tint = TextSecondary,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Tip: Keep screen off & use Dark Mode to minimize heat.",
                    fontSize = 12.sp,
                    color = TextSecondary
                )
            }
        }
    }
}

@Composable
private fun QuickSettingChip(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit
) {
    AssistChip(
        onClick = onClick,
        label = { Text(label, fontSize = 12.sp) },
        leadingIcon = {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(16.dp)
            )
        }
    )
}

@Composable
fun BatterySafetyAlertsCard(
    overheatEnabled: Boolean,
    onOverheatToggle: (Boolean) -> Unit,
    overheatSoundEnabled: Boolean,
    onOverheatSoundToggle: (Boolean) -> Unit,
    chargeLimitEnabled: Boolean,
    onChargeLimitToggle: (Boolean) -> Unit,
    targetLimitPercent: Int,
    onTargetLimitChange: (Int) -> Unit,
    backgroundMonitorEnabled: Boolean,
    onBackgroundMonitorToggle: (Boolean) -> Unit,
    onOpenBatteryOptimization: () -> Unit,
    isAlarmPlaying: Boolean,
    onStopAlarm: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = AmoledSurface),
        border = BorderStroke(1.dp, AmoledSurfaceVariant)
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.NotificationsActive,
                    contentDescription = null,
                    tint = WarningAmber,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Battery Safety Alerts",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Overheat Alert Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Thermostat,
                        contentDescription = null,
                        tint = OverheatRed,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text("Overheating Alert (42°C+)", fontSize = 14.sp)
                        Text("Notify if battery gets too hot", fontSize = 12.sp, color = TextSecondary)
                    }
                }
                Switch(checked = overheatEnabled, onCheckedChange = onOverheatToggle)
            }

            if (overheatEnabled) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 26.dp, top = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Play sound on overheat", fontSize = 13.sp, color = TextSecondary)
                    Switch(checked = overheatSoundEnabled, onCheckedChange = onOverheatSoundToggle)
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(color = AmoledSurfaceVariant)
            Spacer(modifier = Modifier.height(10.dp))

            // Charge Limit Alarm Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Charge Limit Alarm", fontSize = 14.sp)
                    Text("Ring alarm when target % is reached", fontSize = 12.sp, color = TextSecondary)
                }
                Switch(checked = chargeLimitEnabled, onCheckedChange = onChargeLimitToggle)
            }

            if (chargeLimitEnabled) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(80, 90, 100).forEach { limit ->
                        FilterChip(
                            selected = targetLimitPercent == limit,
                            onClick = { onTargetLimitChange(limit) },
                            label = { Text("$limit%") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ChargeGreen.copy(alpha = 0.2f),
                                selectedLabelColor = ChargeGreen
                            )
                        )
                    }
                }
            }

            if (isAlarmPlaying) {
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedButton(
                    onClick = onStopAlarm,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = OverheatRed),
                    border = BorderStroke(1.dp, OverheatRed)
                ) {
                    Icon(
                        imageVector = Icons.Default.Warning,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Stop Active Alarm")
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(color = AmoledSurfaceVariant)
            Spacer(modifier = Modifier.height(10.dp))

            // Background Service Toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Background Safety Monitor", fontSize = 14.sp)
                    Text(
                        "Keep alerts active when app is minimized",
                        fontSize = 12.sp,
                        color = TextSecondary
                    )
                }
                Switch(
                    checked = backgroundMonitorEnabled,
                    onCheckedChange = onBackgroundMonitorToggle
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            OutlinedButton(
                onClick = onOpenBatteryOptimization,
                modifier = Modifier.fillMaxWidth(),
                border = BorderStroke(1.dp, AmoledSurfaceVariant),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(
                    text = "Keep Alive (Battery Settings)",
                    fontSize = 12.sp,
                    color = ChargeBlue
                )
            }
        }
    }
}

private fun formatEstimatedTime(minutes: Long?): String {
    if (minutes == null) return "Full in: Calculating..."
    if (minutes <= 0L) return "Almost full"
    val hours = minutes / 60
    val mins = minutes % 60
    return if (hours > 0) {
        "Full in ~${hours}h ${mins}m"
    } else {
        "Full in ~${mins}m"
    }
}
