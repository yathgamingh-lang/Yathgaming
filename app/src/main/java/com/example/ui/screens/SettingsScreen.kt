package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.android.SystemControlManager
import com.example.domain.model.IslandConfig
import com.example.domain.model.MembershipTier
import com.example.domain.model.PermissionStatusState
import com.example.domain.model.UiThemeMode
import com.example.domain.model.UserProfile
import com.example.ui.components.GlassPanel
import com.example.ui.components.MembershipBadge
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CoralError
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.LocalNowGlidePalette
import com.example.ui.theme.MetallicGold
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.OrbitronFontFamily
import com.example.ui.theme.TextSecondary

@Composable
fun SettingsScreen(
    profile: UserProfile,
    config: IslandConfig,
    permissions: PermissionStatusState,
    systemControlManager: SystemControlManager,
    onRefreshPermissions: () -> Unit,
    onOpenUpgrade: () -> Unit,
    onUpdateThemeMode: (UiThemeMode) -> Unit,
    onUpdateLanguage: (String) -> Unit,
    onUpdateConfig: ((IslandConfig) -> IslandConfig) -> Unit,
    onSaveConfig: () -> Unit,
    onResetSettings: () -> Unit,
    onLogout: () -> Unit
) {
    val palette = LocalNowGlidePalette.current
    var showPrivacyDialog by remember { mutableStateOf(false) }
    var showAboutDialog by remember { mutableStateOf(false) }

    val postNotifLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { onRefreshPermissions() }

    val micLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { onRefreshPermissions() }

    LaunchedEffect(Unit) {
        onRefreshPermissions()
    }

    val languages = listOf(
        "en" to "English",
        "hi" to "Hindi",
        "es" to "Spanish",
        "ar" to "Arabic",
        "ja" to "Japanese"
    )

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
                    text = "SETTINGS & PERMISSIONS",
                    style = MaterialTheme.typography.titleLarge.copy(fontFamily = OrbitronFontFamily),
                    color = Color.White
                )
                MembershipBadge(tier = profile.tier)
            }
        }

        // Membership Management
        item {
            GlassPanel(highlightBorder = true, modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(profile.displayName, style = MaterialTheme.typography.titleMedium, color = Color.White)
                        if (profile.email.isNotBlank()) {
                            Text(profile.email, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                        }
                        Text(
                            text = if (profile.tier == MembershipTier.PREMIUM) {
                                "Royal Gold Premium Active"
                            } else {
                                "Free Plan • Upgrade available"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (profile.tier == MembershipTier.PREMIUM) MetallicGold else palette.primaryGlow
                        )
                    }
                    if (profile.tier == MembershipTier.FREE) {
                        Button(
                            onClick = onOpenUpgrade,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MetallicGold,
                                contentColor = ObsidianBlack
                            ),
                            modifier = Modifier.testTag("settings_upgrade_button")
                        ) {
                            Icon(Icons.Filled.WorkspacePremium, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("Upgrade")
                        }
                    }
                }
            }
        }

        // Theme & Language Settings
        item {
            GlassPanel(modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth()) {
                Text("App Theme", style = MaterialTheme.typography.titleMedium, color = Color.White)
                Spacer(Modifier.height(8.dp))
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    UiThemeMode.entries.chunked(2).forEach { rowModes ->
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            rowModes.forEach { mode ->
                                FilterChip(
                                    selected = profile.themeMode == mode,
                                    onClick = { onUpdateThemeMode(mode) },
                                    label = { Text(mode.label, maxLines = 1) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = palette.primaryGlow.copy(alpha = 0.25f),
                                        selectedLabelColor = Color.White
                                    ),
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))
                Text("Language", style = MaterialTheme.typography.titleMedium, color = Color.White)
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    languages.forEach { (code, label) ->
                        FilterChip(
                            selected = profile.languageCode == code,
                            onClick = { onUpdateLanguage(code) },
                            label = { Text(label.take(3).uppercase()) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = palette.primaryGlow.copy(alpha = 0.25f),
                                selectedLabelColor = Color.White
                            )
                        )
                    }
                }
            }
        }

        // Independent Feature Toggles
        item {
            GlassPanel(modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth()) {
                Text("Feature Controls", style = MaterialTheme.typography.titleMedium, color = Color.White)
                Spacer(Modifier.height(6.dp))
                FeatureToggleRow("Charging Animation", config.chargingEnabled) { v ->
                    onUpdateConfig { it.copy(chargingEnabled = v) }; onSaveConfig()
                }
                FeatureToggleRow("Notification Preview", config.notificationsEnabled) { v ->
                    onUpdateConfig { it.copy(notificationsEnabled = v) }; onSaveConfig()
                }
                FeatureToggleRow("Media Player Sync", config.mediaEnabled) { v ->
                    onUpdateConfig { it.copy(mediaEnabled = v) }; onSaveConfig()
                }
                FeatureToggleRow("Microphone Indicator", config.micIndicatorEnabled) { v ->
                    onUpdateConfig { it.copy(micIndicatorEnabled = v) }; onSaveConfig()
                }
                FeatureToggleRow("Cricket Island Pill", config.cricketEnabled) { v ->
                    onUpdateConfig { it.copy(cricketEnabled = v) }; onSaveConfig()
                }
                FeatureToggleRow("Football Island Pill", config.footballEnabled) { v ->
                    onUpdateConfig { it.copy(footballEnabled = v) }; onSaveConfig()
                }
            }
        }

        // Permission Manager Dashboard
        item {
            GlassPanel(modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Security, contentDescription = null, tint = palette.primaryGlow)
                        Spacer(Modifier.width(8.dp))
                        Text("Permission Manager", style = MaterialTheme.typography.titleMedium, color = Color.White)
                    }
                    TextButton(onClick = onRefreshPermissions) {
                        Text("Refresh")
                    }
                }
                Spacer(Modifier.height(8.dp))

                PermissionRow(
                    title = "Display Over Other Apps",
                    reason = "Renders the floating Dynamic Island capsule over apps.",
                    granted = permissions.overlayGranted,
                    onConfigure = { systemControlManager.openOverlayPermissionSettings() }
                )
                PermissionRow(
                    title = "Notification Listener",
                    reason = "Previews incoming alerts and connects active MediaSessions.",
                    granted = permissions.notificationListenerGranted,
                    onConfigure = { systemControlManager.openNotificationListenerSettings() }
                )
                PermissionRow(
                    title = "Post Notifications",
                    reason = "Keeps the foreground Dynamic Island service status notification visible.",
                    granted = permissions.postNotificationsGranted,
                    onConfigure = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            postNotifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            systemControlManager.openAppDetailsSettings()
                        }
                    }
                )
                PermissionRow(
                    title = "Microphone Access",
                    reason = "Optional live mic activity indicator when explicitly enabled.",
                    granted = permissions.recordAudioGranted,
                    onConfigure = { micLauncher.launch(Manifest.permission.RECORD_AUDIO) }
                )
                PermissionRow(
                    title = "Modify System Settings",
                    reason = "Lets Quick Panel adjust screen brightness directly.",
                    granted = permissions.writeSettingsGranted,
                    onConfigure = { systemControlManager.openWriteSettingsPermission() }
                )
                PermissionRow(
                    title = "Battery Optimization",
                    reason = "Prevents Android from pausing the overlay service in background.",
                    granted = permissions.ignoringBatteryOptimizations,
                    onConfigure = { systemControlManager.openBatteryOptimizationSettings() }
                )
            }
        }

        // Info, Reset & Logout
        item {
            GlassPanel(modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth()) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = { showPrivacyDialog = true },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Filled.PrivacyTip, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Privacy")
                    }
                    OutlinedButton(
                        onClick = { showAboutDialog = true },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Filled.Info, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("About")
                    }
                }
                Spacer(Modifier.height(10.dp))
                OutlinedButton(
                    onClick = onResetSettings,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("settings_reset_button")
                ) {
                    Icon(Icons.Filled.Refresh, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Reset Dynamic Island Settings")
                }
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = onLogout,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CoralError.copy(alpha = 0.18f),
                        contentColor = CoralError
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("logout_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Sign Out")
                }
            }
        }
    }

    if (showPrivacyDialog) {
        AlertDialog(
            onDismissRequest = { showPrivacyDialog = false },
            title = { Text("Privacy Policy") },
            text = {
                Text(
                    "NOW GLIDE only uses permissions for the features you enable. Notification text and media metadata stay on-device in volatile memory and are never uploaded. Microphone input is never recorded or transmitted. Only your account profile and Dynamic Island layout settings are synced to Firebase."
                )
            },
            confirmButton = {
                TextButton(onClick = { showPrivacyDialog = false }) { Text("Close") }
            }
        )
    }

    if (showAboutDialog) {
        AlertDialog(
            onDismissRequest = { showAboutDialog = false },
            title = { Text("About NOW GLIDE") },
            text = {
                Text(
                    "NOW GLIDE v1.0\nFuturistic Android Dynamic Island customization studio, live system telemetry overlay, Quick Panel, and sports scoreboard companion."
                )
            },
            confirmButton = {
                TextButton(onClick = { showAboutDialog = false }) { Text("OK") }
            }
        )
    }
}

@Composable
private fun FeatureToggleRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val palette = LocalNowGlidePalette.current
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyLarge, color = Color.White)
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = ObsidianBlack,
                checkedTrackColor = palette.primaryGlow
            )
        )
    }
}

@Composable
private fun PermissionRow(
    title: String,
    reason: String,
    granted: Boolean,
    onConfigure: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = if (granted) Icons.Filled.CheckCircle else Icons.Filled.WarningAmber,
                    contentDescription = null,
                    tint = if (granted) EmeraldSuccess else AmberWarning
                )
                Spacer(Modifier.width(6.dp))
                Text(title, style = MaterialTheme.typography.titleMedium, color = Color.White)
            }
            Text(reason, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
        }
        OutlinedButton(onClick = onConfigure) {
            Text(if (granted) "Granted" else "Allow")
        }
    }
}
