package com.chargeguard.app.ui.components

import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chargeguard.app.data.ChargeGuardPrefs
import com.chargeguard.app.freeze.AppFreezeAccessibilityService
import com.chargeguard.app.ui.theme.AmoledBlack
import com.chargeguard.app.ui.theme.AmoledSurface
import com.chargeguard.app.ui.theme.AmoledSurfaceVariant
import com.chargeguard.app.ui.theme.ChargeGreen
import com.chargeguard.app.ui.theme.TextSecondary

data class InstalledAppItem(
    val packageName: String,
    val label: String
)

@Composable
fun AppFreezeScreen(prefs: ChargeGuardPrefs) {
    val context = LocalContext.current
    val summary by AppFreezeAccessibilityService.freezeSummary.collectAsState()

    var apps by remember { mutableStateOf<List<InstalledAppItem>>(emptyList()) }
    var selectedPackages by remember { mutableStateOf(prefs.freezeSelectedPackages) }
    var showAccessibilityPrompt by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        apps = loadUserInstalledApps(context)
    }

    if (showAccessibilityPrompt) {
        AlertDialog(
            onDismissRequest = { showAccessibilityPrompt = false },
            title = { Text("Enable Accessibility Service") },
            text = {
                Text(
                    "ChargeGuard needs Accessibility permission to tap \"Force stop\" on your selected apps without root. Enable ChargeGuard in Accessibility Settings, then return and tap Freeze again."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showAccessibilityPrompt = false
                        AppFreezeAccessibilityService.openAccessibilitySettings(context)
                    }
                ) {
                    Text("Open Settings", color = ChargeGreen)
                }
            },
            dismissButton = {
                TextButton(onClick = { showAccessibilityPrompt = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        if (summary != null) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = AmoledSurface),
                border = BorderStroke(1.dp, ChargeGreen.copy(alpha = 0.5f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = summary ?: "",
                        color = ChargeGreen,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp
                    )
                    TextButton(onClick = { AppFreezeAccessibilityService.clearSummary() }) {
                        Text("Dismiss", fontSize = 12.sp)
                    }
                }
            }
        }

        Button(
            onClick = {
                val toFreeze = selectedPackages.toList()
                if (toFreeze.isEmpty()) return@Button
                if (!AppFreezeAccessibilityService.isAccessibilityEnabled(context)) {
                    showAccessibilityPrompt = true
                } else {
                    AppFreezeAccessibilityService.startFreezing(context, toFreeze)
                }
            },
            enabled = selectedPackages.isNotEmpty(),
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(
                containerColor = ChargeGreen,
                contentColor = AmoledBlack
            ),
            shape = RoundedCornerShape(14.dp)
        ) {
            Text(
                text = "Freeze Selected Apps (${selectedPackages.size})",
                fontWeight = FontWeight.SemiBold
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        Text(
            text = "User-installed apps (${apps.size})",
            fontSize = 12.sp,
            color = TextSecondary
        )

        Spacer(modifier = Modifier.height(6.dp))

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            items(apps, key = { it.packageName }) { app ->
                val isChecked = selectedPackages.contains(app.packageName)
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            val updated = selectedPackages.toMutableSet()
                            if (isChecked) updated.remove(app.packageName) else updated.add(app.packageName)
                            selectedPackages = updated
                            prefs.freezeSelectedPackages = updated
                        },
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = AmoledSurface),
                    border = BorderStroke(1.dp, AmoledSurfaceVariant)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = isChecked,
                            onCheckedChange = { checked ->
                                val updated = selectedPackages.toMutableSet()
                                if (checked) updated.add(app.packageName) else updated.remove(app.packageName)
                                selectedPackages = updated
                                prefs.freezeSelectedPackages = updated
                            }
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = app.label,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = app.packageName,
                                fontSize = 11.sp,
                                color = TextSecondary
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun loadUserInstalledApps(context: Context): List<InstalledAppItem> {
    val pm = context.packageManager
    val packages = pm.getInstalledApplications(PackageManager.GET_META_DATA)
    return packages
        .asSequence()
        .filter { (it.flags and ApplicationInfo.FLAG_SYSTEM) == 0 }
        .filter { it.packageName != context.packageName }
        .map {
            InstalledAppItem(
                packageName = it.packageName,
                label = pm.getApplicationLabel(it).toString()
            )
        }
        .sortedBy { it.label.lowercase() }
        .toList()
}
