package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.DashboardCustomize
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SportsCricket
import androidx.compose.material.icons.filled.SportsSoccer
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.android.DynamicIslandStateHolder
import com.example.domain.model.IslandConfig
import com.example.domain.model.IslandMode
import com.example.domain.model.MembershipTier
import com.example.domain.model.PermissionStatusState
import com.example.domain.model.UserProfile
import com.example.ui.components.DynamicIslandPill
import com.example.ui.components.GlassPanel
import com.example.ui.components.NowGlide3DBrandHeader
import com.example.ui.theme.CrimsonRed
import com.example.ui.theme.DeepPurple
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.LocalNowGlidePalette
import com.example.ui.theme.MetallicGold
import com.example.ui.theme.TextSecondary

@Composable
fun HomeDashboardScreen(
    profile: UserProfile,
    config: IslandConfig,
    permissions: PermissionStatusState,
    onToggleOverlay: (Boolean) -> Unit,
    onOpenStudio: () -> Unit,
    onOpenQuickPanel: () -> Unit,
    onOpenCricket: () -> Unit,
    onOpenFootball: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenUpgrade: () -> Unit,
    onTriggerNotificationPreview: () -> Unit
) {
    val palette = LocalNowGlidePalette.current
    val activeMode by DynamicIslandStateHolder.activeMode.collectAsState()
    val expanded by DynamicIslandStateHolder.expanded.collectAsState()
    val battery by DynamicIslandStateHolder.battery.collectAsState()
    val notification by DynamicIslandStateHolder.latestNotification.collectAsState()
    val media by DynamicIslandStateHolder.media.collectAsState()
    val mic by DynamicIslandStateHolder.mic.collectAsState()
    val liveActivity by DynamicIslandStateHolder.liveActivity.collectAsState()
    val cricket by DynamicIslandStateHolder.pinnedCricket.collectAsState()
    val football by DynamicIslandStateHolder.pinnedFootball.collectAsState()
    val overlayRunning by DynamicIslandStateHolder.overlayRunning.collectAsState()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            Column(modifier = Modifier.widthIn(max = 760.dp)) {
                NowGlide3DBrandHeader(tier = profile.tier)
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Welcome back, ${profile.displayName}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
            }
        }

        // Dynamic Island Live Preview & Mode Switcher
        item {
            GlassPanel(
                highlightBorder = true,
                modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "LIVE DYNAMIC ISLAND",
                            style = MaterialTheme.typography.labelLarge,
                            color = palette.primaryGlow
                        )
                        Text(
                            text = "Tap the island to expand or collapse",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    }
                    Text(
                        text = if (overlayRunning) "OVERLAY ON" else "PREVIEW",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (overlayRunning) EmeraldSuccess else palette.goldAccent
                    )
                }

                Spacer(Modifier.height(14.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color.Black.copy(alpha = 0.45f))
                        .padding(vertical = 18.dp, horizontal = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    DynamicIslandPill(
                        config = config,
                        mode = activeMode,
                        expanded = expanded,
                        battery = battery,
                        notification = notification,
                        media = media,
                        mic = mic,
                        liveActivity = liveActivity,
                        cricketMatch = cricket,
                        footballMatch = football,
                        onPillClick = { DynamicIslandStateHolder.toggleExpanded() },
                        onMediaPlayPause = { DynamicIslandStateHolder.toggleMediaPlayPause() },
                        onMediaNext = { DynamicIslandStateHolder.skipMediaNext() },
                        onMediaPrevious = { DynamicIslandStateHolder.skipMediaPrevious() }
                    )
                }

                Spacer(Modifier.height(12.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val modes = listOf(
                        IslandMode.COMPACT,
                        IslandMode.CHARGING,
                        IslandMode.NOTIFICATION,
                        IslandMode.MEDIA,
                        IslandMode.MICROPHONE,
                        IslandMode.CRICKET,
                        IslandMode.FOOTBALL
                    )
                    modes.forEach { mode ->
                        FilterChip(
                            selected = activeMode == mode,
                            onClick = {
                                if (mode == IslandMode.NOTIFICATION && notification == null) {
                                    onTriggerNotificationPreview()
                                } else {
                                    DynamicIslandStateHolder.setMode(
                                        mode,
                                        expand = mode != IslandMode.COMPACT
                                    )
                                }
                            },
                            label = { Text(mode.label, style = MaterialTheme.typography.labelSmall) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = palette.primaryGlow.copy(alpha = 0.25f),
                                selectedLabelColor = Color.White
                            )
                        )
                    }
                }
            }
        }

        // System Overlay Master Control
        item {
            GlassPanel(modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(palette.primaryGlow.copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Filled.Layers,
                                contentDescription = "Overlay",
                                tint = palette.primaryGlow
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "System Dynamic Island Overlay",
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White
                            )
                            Text(
                                text = if (permissions.overlayGranted) {
                                    if (overlayRunning) "Active over all apps" else "Ready to launch overlay"
                                } else {
                                    "Requires Display Over Other Apps permission"
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary
                            )
                        }
                    }
                    Switch(
                        checked = overlayRunning,
                        onCheckedChange = { onToggleOverlay(it) },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.Black,
                            checkedTrackColor = palette.primaryGlow
                        ),
                        modifier = Modifier.testTag("overlay_master_switch")
                    )
                }
            }
        }

        // Dashboard Shortcuts Grid
        item {
            BoxWithConstraints(modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth()) {
                val columns = if (maxWidth >= 580.dp) 3 else 2
                val tiles = listOf(
                    DashboardTile(
                        title = "Customization Studio",
                        subtitle = "Width, glow & 6 themes",
                        icon = Icons.Filled.Tune,
                        accent = ElectricBlue,
                        tag = "tile_studio",
                        onClick = onOpenStudio
                    ),
                    DashboardTile(
                        title = "Quick Panel",
                        subtitle = "Torch, volume & toggles",
                        icon = Icons.Filled.Widgets,
                        accent = ElectricCyan,
                        tag = "tile_quick_panel",
                        onClick = onOpenQuickPanel
                    ),
                    DashboardTile(
                        title = "Notifications",
                        subtitle = if (permissions.notificationListenerGranted) "Listener active" else "Setup required",
                        icon = Icons.Filled.NotificationsActive,
                        accent = DeepPurple,
                        tag = "tile_notifications",
                        onClick = onOpenQuickPanel
                    ),
                    DashboardTile(
                        title = "Charging FX",
                        subtitle = "${battery.levelPercent}% • ${battery.plugSource}",
                        icon = Icons.Filled.BatteryChargingFull,
                        accent = EmeraldSuccess,
                        tag = "tile_charging",
                        onClick = {
                            DynamicIslandStateHolder.setMode(IslandMode.CHARGING, expand = true)
                        }
                    ),
                    DashboardTile(
                        title = "Cricket Live",
                        subtitle = "Pin match to island",
                        icon = Icons.Filled.SportsCricket,
                        accent = MetallicGold,
                        tag = "tile_cricket",
                        onClick = onOpenCricket
                    ),
                    DashboardTile(
                        title = "Football Live",
                        subtitle = "Live timer & goals",
                        icon = Icons.Filled.SportsSoccer,
                        accent = CrimsonRed,
                        tag = "tile_football",
                        onClick = onOpenFootball
                    ),
                    DashboardTile(
                        title = "Mic & Activities",
                        subtitle = if (permissions.recordAudioGranted) "Mic guard ready" else "Tap to configure",
                        icon = Icons.Filled.Mic,
                        accent = Color(0xFFFF9100),
                        tag = "tile_mic",
                        onClick = onOpenQuickPanel
                    ),
                    DashboardTile(
                        title = "App Settings",
                        subtitle = if (profile.tier == MembershipTier.FREE) "Upgrade & permissions" else "Permissions & theme",
                        icon = Icons.Filled.Settings,
                        accent = palette.goldAccent,
                        tag = "tile_settings",
                        onClick = if (profile.tier == MembershipTier.FREE) onOpenSettings else onOpenSettings
                    )
                )

                val rows = tiles.chunked(columns)
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    rows.forEach { rowTiles ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            rowTiles.forEach { tile ->
                                GlassPanel(
                                    onClick = tile.onClick,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag(tile.tag)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(tile.accent.copy(alpha = 0.2f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = tile.icon,
                                            contentDescription = tile.title,
                                            tint = tile.accent
                                        )
                                    }
                                    Spacer(Modifier.height(10.dp))
                                    Text(
                                        text = tile.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = Color.White,
                                        maxLines = 1
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = tile.subtitle,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = TextSecondary,
                                        maxLines = 1
                                    )
                                }
                            }
                            repeat(columns - rowTiles.size) {
                                Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }

        if (profile.tier == MembershipTier.FREE) {
            item {
                GlassPanel(
                    highlightBorder = true,
                    onClick = onOpenUpgrade,
                    modifier = Modifier
                        .widthIn(max = 760.dp)
                        .fillMaxWidth()
                        .testTag("upgrade_banner_card")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "UNLOCK ROYAL GOLD PREMIUM",
                                style = MaterialTheme.typography.labelLarge,
                                color = MetallicGold
                            )
                            Text(
                                text = "Access Hyper Glide 3D, Royal Gold & Cyber Purple themes, and advanced effects.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Icon(
                            Icons.Filled.DashboardCustomize,
                            contentDescription = "Upgrade",
                            tint = MetallicGold
                        )
                    }
                }
            }
        }
    }
}

private data class DashboardTile(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val accent: Color,
    val tag: String,
    val onClick: () -> Unit
)
