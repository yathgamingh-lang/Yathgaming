package com.example.ui.screens

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.BrightnessHigh
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Downloading
import androidx.compose.material.icons.filled.FlashlightOff
import androidx.compose.material.icons.filled.FlashlightOn
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.android.DynamicIslandStateHolder
import com.example.android.SystemControlManager
import com.example.domain.model.IslandMode
import com.example.domain.model.PermissionStatusState
import com.example.ui.components.GlassPanel
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalNowGlidePalette
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.OrbitronFontFamily
import com.example.ui.theme.TextSecondary

@Composable
fun QuickPanelScreen(
    permissions: PermissionStatusState,
    systemControlManager: SystemControlManager,
    onRefreshPermissions: () -> Unit,
    onStartTimer: (Int) -> Unit,
    onStopTimer: () -> Unit,
    onToggleStopwatch: () -> Unit,
    onResetStopwatch: () -> Unit,
    onStartMicVisualizer: () -> Boolean,
    onStopMicVisualizer: () -> Unit,
    onPreviewClipboard: () -> Unit,
    onTriggerNotificationPreview: () -> Unit
) {
    val palette = LocalNowGlidePalette.current
    val quickPanel by DynamicIslandStateHolder.quickPanel.collectAsState()
    val battery by DynamicIslandStateHolder.battery.collectAsState()
    val mic by DynamicIslandStateHolder.mic.collectAsState()
    val liveActivity by DynamicIslandStateHolder.liveActivity.collectAsState()

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        onRefreshPermissions()
        if (granted) {
            onStartMicVisualizer()
        }
    }

    LaunchedEffect(Unit) {
        onRefreshPermissions()
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            Row(
                modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "QUICK PANEL & TOOLS",
                    style = MaterialTheme.typography.titleLarge.copy(fontFamily = OrbitronFontFamily),
                    color = Color.White
                )
                Text(
                    text = "REAL HARDWARE",
                    style = MaterialTheme.typography.labelSmall,
                    color = EmeraldSuccess
                )
            }
        }

        // Connectivity & Flashlight Row
        item {
            GlassPanel(modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth()) {
                Text("System Shortcuts", style = MaterialTheme.typography.titleMedium, color = Color.White)
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    QuickActionTile(
                        icon = Icons.Filled.Wifi,
                        title = "Wi-Fi",
                        subtitle = quickPanel.wifiLabel,
                        active = quickPanel.wifiConnected,
                        onClick = { systemControlManager.openWifiPanelOrSettings() },
                        modifier = Modifier.weight(1f).testTag("quick_wifi_tile")
                    )
                    QuickActionTile(
                        icon = Icons.Filled.Bluetooth,
                        title = "Bluetooth",
                        subtitle = if (quickPanel.bluetoothEnabled) "On • Open Settings" else "Off • Open Settings",
                        active = quickPanel.bluetoothEnabled,
                        onClick = { systemControlManager.openBluetoothSettings() },
                        modifier = Modifier.weight(1f).testTag("quick_bt_tile")
                    )
                    QuickActionTile(
                        icon = if (quickPanel.flashlightOn) Icons.Filled.FlashlightOn else Icons.Filled.FlashlightOff,
                        title = "Torch",
                        subtitle = if (quickPanel.flashlightOn) "On" else "Off",
                        active = quickPanel.flashlightOn,
                        onClick = { systemControlManager.toggleFlashlight() },
                        modifier = Modifier.weight(1f).testTag("quick_torch_tile")
                    )
                }
            }
        }

        // Volume & Brightness Real Sliders
        item {
            GlassPanel(modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = "Volume", tint = palette.primaryGlow)
                    Spacer(Modifier.width(8.dp))
                    Text("Media Volume", style = MaterialTheme.typography.titleMedium, color = Color.White)
                    Spacer(Modifier.weight(1f))
                    Text("${quickPanel.volumePercent}%", fontFamily = JetBrainsMonoFontFamily, color = palette.primaryGlow)
                }
                Slider(
                    value = quickPanel.volumePercent.toFloat(),
                    onValueChange = { systemControlManager.setMediaVolumePercent(it.toInt()) },
                    valueRange = 0f..100f,
                    colors = SliderDefaults.colors(
                        thumbColor = palette.primaryGlow,
                        activeTrackColor = palette.primaryGlow
                    )
                )

                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.BrightnessHigh, contentDescription = "Brightness", tint = AmberWarning)
                    Spacer(Modifier.width(8.dp))
                    Text("Screen Brightness", style = MaterialTheme.typography.titleMedium, color = Color.White)
                    Spacer(Modifier.weight(1f))
                    Text(
                        if (quickPanel.canWriteBrightness) "${quickPanel.brightnessPercent}%" else "Permission Needed",
                        fontFamily = JetBrainsMonoFontFamily,
                        color = if (quickPanel.canWriteBrightness) AmberWarning else TextSecondary
                    )
                }
                if (quickPanel.canWriteBrightness) {
                    Slider(
                        value = quickPanel.brightnessPercent.toFloat(),
                        onValueChange = { systemControlManager.setBrightnessPercent(it.toInt()) },
                        valueRange = 5f..100f,
                        colors = SliderDefaults.colors(
                            thumbColor = AmberWarning,
                            activeTrackColor = AmberWarning
                        )
                    )
                } else {
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(
                            onClick = { systemControlManager.openWriteSettingsPermission() },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Allow Write Settings")
                        }
                        OutlinedButton(
                            onClick = { systemControlManager.openDisplaySettings() },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Display Settings")
                        }
                    }
                }
            }
        }

        // Battery Telemetry & Charging Island
        item {
            GlassPanel(modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.BatteryChargingFull, contentDescription = "Battery", tint = EmeraldSuccess)
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text("Battery Telemetry", style = MaterialTheme.typography.titleMedium, color = Color.White)
                            Text(
                                "${battery.levelPercent}% • ${battery.plugSource} • ${battery.temperatureCelsius}°C • ${battery.voltageMv}mV",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary
                            )
                        }
                    }
                    OutlinedButton(onClick = {
                        DynamicIslandStateHolder.setMode(IslandMode.CHARGING, expand = true)
                    }) {
                        Text("Show FX")
                    }
                }
            }
        }

        // Notification Listener & Microphone Indicator
        item {
            GlassPanel(modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth()) {
                Text("Notifications & Microphone Guard", style = MaterialTheme.typography.titleMedium, color = Color.White)
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = {
                            if (!permissions.notificationListenerGranted) {
                                systemControlManager.openNotificationListenerSettings()
                            } else {
                                onTriggerNotificationPreview()
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue),
                        modifier = Modifier.weight(1f).testTag("notif_action_button")
                    ) {
                        Icon(Icons.Filled.NotificationsActive, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            if (permissions.notificationListenerGranted) "Test Island Alert" else "Enable Listener",
                            maxLines = 1
                        )
                    }
                    Button(
                        onClick = {
                            if (mic.active) {
                                onStopMicVisualizer()
                            } else if (permissions.recordAudioGranted) {
                                onStartMicVisualizer()
                            } else {
                                micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (mic.active) Color(0xFFFF9100) else Color(0xFF281D0A),
                            contentColor = if (mic.active) ObsidianBlack else Color.White
                        ),
                        modifier = Modifier.weight(1f).testTag("mic_toggle_button")
                    ) {
                        Icon(Icons.Filled.Mic, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (mic.active) "Stop Mic Check" else "Mic Indicator", maxLines = 1)
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Microphone audio is never recorded or stored. It activates only while you test the live indicator.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
            }
        }

        // Additional Live Island Activities (Timer, Stopwatch, Alarm, Download, Clipboard, Call)
        item {
            GlassPanel(modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth()) {
                Text("Live Island Activities", style = MaterialTheme.typography.titleMedium, color = Color.White)
                Spacer(Modifier.height(10.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = {
                            if (liveActivity.timerRunning) onStopTimer() else onStartTimer(60)
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Filled.Timer, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (liveActivity.timerRunning) "Stop 1m" else "1m Timer")
                    }
                    OutlinedButton(
                        onClick = onToggleStopwatch,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(if (liveActivity.stopwatchRunning) "Pause Watch" else "Stopwatch")
                    }
                    OutlinedButton(
                        onClick = onResetStopwatch,
                        modifier = Modifier.weight(0.8f)
                    ) {
                        Text("Reset")
                    }
                }

                Spacer(Modifier.height(10.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = onPreviewClipboard,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Filled.ContentPaste, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Clipboard")
                    }
                    OutlinedButton(
                        onClick = {
                            DynamicIslandStateHolder.updateLiveActivity {
                                it.copy(downloadTitle = "Theme Bundle", downloadProgress = 78)
                            }
                            DynamicIslandStateHolder.setMode(IslandMode.DOWNLOAD, expand = true)
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Filled.Downloading, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Download")
                    }
                }

                Spacer(Modifier.height(8.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = {
                            DynamicIslandStateHolder.updateLiveActivity { it.copy(alarmLabel = "07:00 AM • Alarm") }
                            DynamicIslandStateHolder.setMode(IslandMode.ALARM, expand = true)
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Filled.Alarm, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Alarm")
                    }
                    OutlinedButton(
                        onClick = {
                            DynamicIslandStateHolder.updateLiveActivity { it.copy(callerName = "Priority Call Preview") }
                            DynamicIslandStateHolder.setMode(IslandMode.CALL, expand = true)
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Filled.Call, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Call FX")
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickActionTile(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalNowGlidePalette.current
    GlassPanel(
        highlightBorder = active,
        onClick = onClick,
        modifier = modifier
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(10.dp))
                .background((if (active) palette.primaryGlow else Color.White).copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = if (active) palette.primaryGlow else Color.White,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(Modifier.height(8.dp))
        Text(title, style = MaterialTheme.typography.titleMedium, color = Color.White, maxLines = 1)
        Text(subtitle, style = MaterialTheme.typography.labelSmall, color = TextSecondary, maxLines = 1)
    }
}
