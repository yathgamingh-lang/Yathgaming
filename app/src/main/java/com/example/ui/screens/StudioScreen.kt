package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.android.DynamicIslandStateHolder
import com.example.domain.model.IslandAnimationStyle
import com.example.domain.model.IslandConfig
import com.example.domain.model.IslandPresetTheme
import com.example.domain.model.IslandPresets
import com.example.domain.model.MembershipTier
import com.example.ui.components.DynamicIslandPill
import com.example.ui.components.GlassPanel
import com.example.ui.components.parseHexColorSafe
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalNowGlidePalette
import com.example.ui.theme.MetallicGold
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.OrbitronFontFamily
import com.example.ui.theme.TextSecondary

@Composable
fun StudioScreen(
    config: IslandConfig,
    tier: MembershipTier,
    onUpdateConfig: ((IslandConfig) -> IslandConfig) -> Unit,
    onApplyPreset: (IslandPresetTheme) -> Unit,
    onApplyAnimationStyle: (IslandAnimationStyle) -> Unit,
    onSaveConfig: () -> Unit,
    onResetConfig: () -> Unit,
    onRequestUpgrade: () -> Unit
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

    val bgSwatches = listOf("#06070D", "#0B1226", "#19070D", "#120824", "#120E04", "#121829")
    val accentSwatches = listOf("#2979FF", "#00E5FF", "#7C4DFF", "#FFD54F", "#FF2E55", "#00E676")

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Sticky Live Preview Header
        GlassPanel(
            highlightBorder = true,
            cornerRadius = 0.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 760.dp)
                    .align(Alignment.CenterHorizontally)
                    .fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "CUSTOMIZATION STUDIO",
                        style = MaterialTheme.typography.titleLarge.copy(fontFamily = OrbitronFontFamily),
                        color = Color.White
                    )
                    Text(
                        text = config.name,
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.primaryGlow
                    )
                }
                Spacer(Modifier.height(10.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(Color.Black.copy(alpha = 0.55f))
                        .padding(vertical = 14.dp, horizontal = 8.dp),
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
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Preset Themes
            item {
                GlassPanel(modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Signature Themes (6)",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White
                        )
                        if (tier == MembershipTier.FREE) {
                            Text(
                                text = "Tap locked to unlock",
                                style = MaterialTheme.typography.labelSmall,
                                color = MetallicGold,
                                modifier = Modifier.clickable { onRequestUpgrade() }
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        IslandPresets.all.forEach { preset ->
                            val locked = preset.premiumOnly && tier != MembershipTier.PREMIUM
                            val selected = config.presetId == preset.id
                            val accent = parseHexColorSafe(preset.accentColorHex, palette.primaryGlow)
                            Box(
                                modifier = Modifier
                                    .width(152.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(parseHexColorSafe(preset.backgroundColorHex, ObsidianBlack))
                                    .border(
                                        width = if (selected) 2.dp else 1.dp,
                                        color = if (selected) accent else accent.copy(alpha = 0.4f),
                                        shape = RoundedCornerShape(18.dp)
                                    )
                                    .clickable {
                                        if (locked) onRequestUpgrade() else onApplyPreset(preset)
                                    }
                                    .padding(12.dp)
                            ) {
                                Column {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(14.dp)
                                                .clip(CircleShape)
                                                .background(accent)
                                        )
                                        if (locked) {
                                            Icon(
                                                Icons.Filled.Lock,
                                                contentDescription = "Premium theme",
                                                tint = MetallicGold,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                    Spacer(Modifier.height(8.dp))
                                    Text(
                                        text = preset.name,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = Color.White,
                                        maxLines = 1
                                    )
                                    Text(
                                        text = if (locked) "Premium" else "Unlocked",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (locked) MetallicGold else accent
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Dimensions & Position Sliders
            item {
                GlassPanel(modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth()) {
                    Text(
                        text = "Dimensions & Position",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White
                    )
                    Spacer(Modifier.height(8.dp))

                    StudioSlider(
                        label = "Width",
                        valueText = "${config.widthDp} dp",
                        value = config.widthDp.toFloat(),
                        range = 120f..340f,
                        onValueChange = { v -> onUpdateConfig { it.copy(widthDp = v.toLong(), presetId = "custom") } }
                    )
                    StudioSlider(
                        label = "Height",
                        valueText = "${config.heightDp} dp",
                        value = config.heightDp.toFloat(),
                        range = 28f..84f,
                        onValueChange = { v -> onUpdateConfig { it.copy(heightDp = v.toLong(), presetId = "custom") } }
                    )
                    StudioSlider(
                        label = "Horizontal Offset",
                        valueText = "${config.horizontalOffsetDp} dp",
                        value = config.horizontalOffsetDp.toFloat(),
                        range = -120f..120f,
                        onValueChange = { v -> onUpdateConfig { it.copy(horizontalOffsetDp = v.toLong()) } }
                    )
                    StudioSlider(
                        label = "Vertical Offset",
                        valueText = "${config.verticalOffsetDp} dp",
                        value = config.verticalOffsetDp.toFloat(),
                        range = 0f..120f,
                        onValueChange = { v -> onUpdateConfig { it.copy(verticalOffsetDp = v.toLong()) } }
                    )
                    StudioSlider(
                        label = "Corner Radius",
                        valueText = "${config.cornerRadiusDp} dp",
                        value = config.cornerRadiusDp.toFloat(),
                        range = 8f..42f,
                        onValueChange = { v -> onUpdateConfig { it.copy(cornerRadiusDp = v.toLong()) } }
                    )
                }
            }

            // Colors, Transparency & Glow
            item {
                GlassPanel(modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth()) {
                    Text(
                        text = "Surface, Colors & Glow",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White
                    )
                    Spacer(Modifier.height(10.dp))

                    Text("Background Tint", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        bgSwatches.forEach { hex ->
                            val selected = config.backgroundColorHex.equals(hex, ignoreCase = true)
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(parseHexColorSafe(hex, ObsidianBlack))
                                    .border(
                                        width = if (selected) 2.5.dp else 1.dp,
                                        color = if (selected) Color.White else Color.White.copy(alpha = 0.25f),
                                        shape = CircleShape
                                    )
                                    .clickable {
                                        onUpdateConfig { it.copy(backgroundColorHex = hex, presetId = "custom") }
                                    }
                            )
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    Text("Accent & Glow Color", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        accentSwatches.forEach { hex ->
                            val selected = config.accentColorHex.equals(hex, ignoreCase = true)
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(parseHexColorSafe(hex, palette.primaryGlow))
                                    .border(
                                        width = if (selected) 2.5.dp else 1.dp,
                                        color = if (selected) Color.White else Color.Transparent,
                                        shape = CircleShape
                                    )
                                    .clickable {
                                        onUpdateConfig { it.copy(accentColorHex = hex, presetId = "custom") }
                                    }
                            )
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    StudioSlider(
                        label = "Opacity",
                        valueText = "${config.transparencyPercent}%",
                        value = config.transparencyPercent.toFloat(),
                        range = 20f..100f,
                        onValueChange = { v -> onUpdateConfig { it.copy(transparencyPercent = v.toLong()) } }
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Border Glow", style = MaterialTheme.typography.bodyLarge, color = Color.White)
                        Switch(
                            checked = config.borderGlowEnabled,
                            onCheckedChange = { enabled ->
                                onUpdateConfig { it.copy(borderGlowEnabled = enabled) }
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = ObsidianBlack,
                                checkedTrackColor = palette.primaryGlow
                            )
                        )
                    }

                    if (config.borderGlowEnabled) {
                        StudioSlider(
                            label = "Glow Intensity",
                            valueText = "${config.borderGlowIntensity}%",
                            value = config.borderGlowIntensity.toFloat(),
                            range = 0f..100f,
                            onValueChange = { v -> onUpdateConfig { it.copy(borderGlowIntensity = v.toLong()) } }
                        )
                    }
                }
            }

            // Motion, Icon & Text Size
            item {
                GlassPanel(modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth()) {
                    Text(
                        text = "Motion & Typography",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        IslandAnimationStyle.entries.forEach { style ->
                            val locked = style.premiumOnly && tier != MembershipTier.PREMIUM
                            FilterChip(
                                selected = config.parsedAnimationStyle == style,
                                onClick = {
                                    if (locked) onRequestUpgrade() else onApplyAnimationStyle(style)
                                },
                                leadingIcon = if (locked) {
                                    {
                                        Icon(
                                            Icons.Filled.Lock,
                                            contentDescription = "Premium",
                                            tint = MetallicGold,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                } else null,
                                label = { Text(style.label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = palette.primaryGlow.copy(alpha = 0.25f),
                                    selectedLabelColor = Color.White
                                )
                            )
                        }
                    }

                    Spacer(Modifier.height(8.dp))
                    StudioSlider(
                        label = "Animation Speed",
                        valueText = "${config.animationSpeedMs} ms",
                        value = config.animationSpeedMs.toFloat(),
                        range = 150f..800f,
                        onValueChange = { v -> onUpdateConfig { it.copy(animationSpeedMs = v.toLong()) } }
                    )
                    StudioSlider(
                        label = "Icon Size",
                        valueText = "${config.iconSizeDp} dp",
                        value = config.iconSizeDp.toFloat(),
                        range = 14f..32f,
                        onValueChange = { v -> onUpdateConfig { it.copy(iconSizeDp = v.toLong()) } }
                    )
                    StudioSlider(
                        label = "Text Size",
                        valueText = "${config.textSizeSp} sp",
                        value = config.textSizeSp.toFloat(),
                        range = 10f..20f,
                        onValueChange = { v -> onUpdateConfig { it.copy(textSizeSp = v.toLong()) } }
                    )
                }
            }

            // Save & Reset Actions
            item {
                Row(
                    modifier = Modifier
                        .widthIn(max = 760.dp)
                        .fillMaxWidth()
                        .padding(bottom = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = onResetConfig,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .testTag("studio_reset_button")
                    ) {
                        Icon(Icons.Filled.Refresh, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Reset")
                    }
                    Button(
                        onClick = onSaveConfig,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.primaryGlow,
                            contentColor = ObsidianBlack
                        ),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .weight(1.4f)
                            .height(52.dp)
                            .testTag("studio_save_button")
                    ) {
                        Icon(Icons.Filled.Save, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Save Configuration")
                    }
                }
            }
        }
    }
}

@Composable
private fun StudioSlider(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    val palette = LocalNowGlidePalette.current
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
            Text(
                valueText,
                fontFamily = JetBrainsMonoFontFamily,
                style = MaterialTheme.typography.labelSmall,
                color = palette.primaryGlow
            )
        }
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onValueChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = palette.primaryGlow,
                activeTrackColor = palette.primaryGlow,
                inactiveTrackColor = Color.White.copy(alpha = 0.14f)
            )
        )
    }
}
