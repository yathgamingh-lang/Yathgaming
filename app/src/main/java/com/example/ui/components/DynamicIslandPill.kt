package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.BatterySaver
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Downloading
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.SportsCricket
import androidx.compose.material.icons.filled.SportsSoccer
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.model.BatteryTelemetry
import com.example.domain.model.CricketMatch
import com.example.domain.model.FootballMatch
import com.example.domain.model.IslandAnimationStyle
import com.example.domain.model.IslandConfig
import com.example.domain.model.IslandMode
import com.example.domain.model.LiveActivityData
import com.example.domain.model.MediaPlaybackData
import com.example.domain.model.MicStatusData
import com.example.domain.model.NotificationPreviewData
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.PlusJakartaFontFamily
import com.example.ui.theme.SpaceGroteskFontFamily

fun parseHexColorSafe(hex: String, fallback: Color): Color {
    return runCatching {
        val clean = hex.removePrefix("#")
        val parsed = clean.toLong(16)
        when (clean.length) {
            6 -> Color(parsed or 0xFF000000L)
            8 -> Color(parsed)
            else -> fallback
        }
    }.getOrDefault(fallback)
}

@Composable
fun DynamicIslandPill(
    config: IslandConfig,
    mode: IslandMode,
    expanded: Boolean,
    battery: BatteryTelemetry,
    notification: NotificationPreviewData?,
    media: MediaPlaybackData,
    mic: MicStatusData,
    liveActivity: LiveActivityData,
    cricketMatch: CricketMatch?,
    footballMatch: FootballMatch?,
    onPillClick: () -> Unit,
    onMediaPlayPause: () -> Unit,
    onMediaNext: () -> Unit,
    onMediaPrevious: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bgColor = parseHexColorSafe(config.backgroundColorHex, Color(0xFF06070D))
        .copy(alpha = (config.transparencyPercent.coerceIn(10L, 100L) / 100f))
    val accentColor = parseHexColorSafe(config.accentColorHex, Color(0xFF2979FF))

    val animDuration = config.animationSpeedMs.toInt().coerceIn(150, 800)
    val dampingRatio = when (config.parsedAnimationStyle) {
        IslandAnimationStyle.SPRING -> Spring.DampingRatioMediumBouncy
        IslandAnimationStyle.FLUID -> Spring.DampingRatioNoBouncy
        IslandAnimationStyle.PULSE -> Spring.DampingRatioLowBouncy
        IslandAnimationStyle.HYPER_GLIDE -> 0.55f
    }

    val targetWidth = if (expanded) {
        maxOf(config.widthDp.toInt(), 316).dp
    } else {
        config.widthDp.toInt().coerceIn(120, 340).dp
    }
    val targetHeight = if (expanded) {
        when (mode) {
            IslandMode.MEDIA, IslandMode.CRICKET, IslandMode.FOOTBALL, IslandMode.NOTIFICATION -> 114.dp
            IslandMode.CHARGING, IslandMode.CALL, IslandMode.QUICK_PANEL -> 96.dp
            else -> 88.dp
        }
    } else {
        config.heightDp.toInt().coerceIn(28, 84).dp
    }

    val animatedWidth by animateDpAsState(
        targetValue = targetWidth,
        animationSpec = spring(dampingRatio = dampingRatio, stiffness = Spring.StiffnessMediumLow),
        label = "islandWidth"
    )
    val animatedHeight by animateDpAsState(
        targetValue = targetHeight,
        animationSpec = spring(dampingRatio = dampingRatio, stiffness = Spring.StiffnessMediumLow),
        label = "islandHeight"
    )
    val cornerRadius = if (expanded) {
        (config.cornerRadiusDp + 6L).coerceAtMost(36L).toInt().dp
    } else {
        config.cornerRadiusDp.toInt().dp
    }

    val infiniteTransition = rememberInfiniteTransition(label = "islandGlow")
    val pulsePhase by infiniteTransition.animateFloat(
        initialValue = 0.45f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = animDuration * 3, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulsePhase"
    )

    val glowAlpha = if (config.borderGlowEnabled) {
        ((config.borderGlowIntensity / 100f) * pulsePhase).coerceIn(0.1f, 0.95f)
    } else {
        0.18f
    }

    val shape = RoundedCornerShape(cornerRadius)
    val iconSize = config.iconSizeDp.toInt().coerceIn(14, 32).dp
    val textSize = config.textSizeSp.toInt().coerceIn(10, 20).sp

    Box(
        modifier = modifier
            .width(animatedWidth)
            .height(animatedHeight)
            .shadow(
                elevation = if (config.borderGlowEnabled) 18.dp else 8.dp,
                shape = shape,
                ambientColor = accentColor,
                spotColor = accentColor
            )
            .clip(shape)
            .background(bgColor)
            .border(
                width = if (config.borderGlowEnabled) 1.5.dp else 1.dp,
                brush = Brush.linearGradient(
                    colors = listOf(
                        accentColor.copy(alpha = glowAlpha),
                        Color.White.copy(alpha = 0.18f),
                        accentColor.copy(alpha = glowAlpha * 0.7f)
                    )
                ),
                shape = shape
            )
            .clickable { onPillClick() }
            .padding(horizontal = 14.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        AnimatedContent(
            targetState = Pair(mode, expanded),
            transitionSpec = {
                fadeIn(tween(animDuration / 2)) togetherWith fadeOut(tween(animDuration / 2))
            },
            label = "islandContent"
        ) { (currentMode, isExpanded) ->
            if (!isExpanded) {
                CompactIslandContent(
                    mode = currentMode,
                    accentColor = accentColor,
                    iconSize = iconSize,
                    textSize = textSize,
                    battery = battery,
                    notification = notification,
                    media = media,
                    mic = mic,
                    liveActivity = liveActivity,
                    cricketMatch = cricketMatch,
                    footballMatch = footballMatch
                )
            } else {
                ExpandedIslandContent(
                    mode = currentMode,
                    accentColor = accentColor,
                    iconSize = iconSize,
                    textSize = textSize,
                    battery = battery,
                    notification = notification,
                    media = media,
                    mic = mic,
                    liveActivity = liveActivity,
                    cricketMatch = cricketMatch,
                    footballMatch = footballMatch,
                    onMediaPlayPause = onMediaPlayPause,
                    onMediaNext = onMediaNext,
                    onMediaPrevious = onMediaPrevious
                )
            }
        }
    }
}

@Composable
private fun CompactIslandContent(
    mode: IslandMode,
    accentColor: Color,
    iconSize: androidx.compose.ui.unit.Dp,
    textSize: androidx.compose.ui.unit.TextUnit,
    battery: BatteryTelemetry,
    notification: NotificationPreviewData?,
    media: MediaPlaybackData,
    mic: MicStatusData,
    liveActivity: LiveActivityData,
    cricketMatch: CricketMatch?,
    footballMatch: FootballMatch?
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        when (mode) {
            IslandMode.CHARGING -> {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.BatteryChargingFull,
                        contentDescription = "Charging",
                        tint = EmeraldSuccess,
                        modifier = Modifier.size(iconSize)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (battery.full) "Charged" else battery.plugSource,
                        color = Color.White,
                        fontFamily = SpaceGroteskFontFamily,
                        fontSize = textSize,
                        maxLines = 1
                    )
                }
                Text(
                    text = "${battery.levelPercent}%",
                    color = EmeraldSuccess,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = textSize
                )
            }
            IslandMode.MEDIA -> {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Filled.MusicNote,
                        contentDescription = "Music",
                        tint = accentColor,
                        modifier = Modifier.size(iconSize)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = media.title,
                        color = Color.White,
                        fontFamily = SpaceGroteskFontFamily,
                        fontSize = textSize,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                AudioVisualizerBars(active = media.playing, color = accentColor, barCount = 4)
            }
            IslandMode.MICROPHONE -> {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFFF9100))
                    )
                    Spacer(Modifier.width(6.dp))
                    Icon(
                        imageVector = Icons.Filled.Mic,
                        contentDescription = "Mic Active",
                        tint = Color(0xFFFF9100),
                        modifier = Modifier.size(iconSize)
                    )
                }
                Text(
                    text = "MIC ON",
                    color = Color(0xFFFF9100),
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = textSize
                )
            }
            IslandMode.CRICKET -> {
                Icon(
                    imageVector = Icons.Filled.SportsCricket,
                    contentDescription = "Cricket",
                    tint = accentColor,
                    modifier = Modifier.size(iconSize)
                )
                Text(
                    text = cricketMatch?.let { "${it.teamA} ${it.scoreA}" } ?: "Cricket Live",
                    color = Color.White,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = textSize,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IslandMode.FOOTBALL -> {
                Icon(
                    imageVector = Icons.Filled.SportsSoccer,
                    contentDescription = "Football",
                    tint = accentColor,
                    modifier = Modifier.size(iconSize)
                )
                Text(
                    text = footballMatch?.let {
                        "${it.homeTeam.take(3).uppercase()} ${it.homeScore}-${it.awayScore} ${it.awayTeam.take(3).uppercase()}"
                    } ?: "Football Live",
                    color = Color.White,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = textSize,
                    maxLines = 1
                )
            }
            IslandMode.TIMER -> {
                Icon(
                    imageVector = Icons.Filled.Timer,
                    contentDescription = "Timer",
                    tint = accentColor,
                    modifier = Modifier.size(iconSize)
                )
                Text(
                    text = formatSeconds(liveActivity.timerRemainingSec),
                    color = accentColor,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = textSize
                )
            }
            IslandMode.STOPWATCH -> {
                Icon(
                    imageVector = Icons.Filled.Timer,
                    contentDescription = "Stopwatch",
                    tint = EmeraldSuccess,
                    modifier = Modifier.size(iconSize)
                )
                Text(
                    text = formatSeconds(liveActivity.stopwatchElapsedSec),
                    color = Color.White,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = textSize
                )
            }
            IslandMode.NOTIFICATION -> {
                Icon(
                    imageVector = Icons.Filled.NotificationsActive,
                    contentDescription = "Notification",
                    tint = accentColor,
                    modifier = Modifier.size(iconSize)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = notification?.appName ?: "Notification",
                    color = Color.White,
                    fontFamily = SpaceGroteskFontFamily,
                    fontSize = textSize,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IslandMode.BATTERY_SAVER -> {
                Icon(
                    imageVector = Icons.Filled.BatterySaver,
                    contentDescription = "Battery Saver",
                    tint = Color(0xFFFFAB40),
                    modifier = Modifier.size(iconSize)
                )
                Text(
                    text = "${battery.levelPercent}% Saver",
                    color = Color(0xFFFFAB40),
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = textSize
                )
            }
            else -> {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(accentColor)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "NOW GLIDE",
                        color = Color.White,
                        fontFamily = SpaceGroteskFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = textSize,
                        maxLines = 1
                    )
                }
                Text(
                    text = "${battery.levelPercent}%",
                    color = accentColor,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = textSize
                )
            }
        }
    }
}

@Composable
private fun ExpandedIslandContent(
    mode: IslandMode,
    accentColor: Color,
    iconSize: androidx.compose.ui.unit.Dp,
    textSize: androidx.compose.ui.unit.TextUnit,
    battery: BatteryTelemetry,
    notification: NotificationPreviewData?,
    media: MediaPlaybackData,
    mic: MicStatusData,
    liveActivity: LiveActivityData,
    cricketMatch: CricketMatch?,
    footballMatch: FootballMatch?,
    onMediaPlayPause: () -> Unit,
    onMediaNext: () -> Unit,
    onMediaPrevious: () -> Unit
) {
    when (mode) {
        IslandMode.CHARGING -> {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.BatteryChargingFull,
                            contentDescription = "Charging",
                            tint = EmeraldSuccess,
                            modifier = Modifier.size(iconSize + 4.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text(
                                text = if (battery.full) "Charging Complete" else "${battery.plugSource} Charging",
                                color = Color.White,
                                fontFamily = SpaceGroteskFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = textSize
                            )
                            Text(
                                text = "${battery.temperatureCelsius}°C • ${battery.voltageMv}mV",
                                color = Color(0xFFA7B1CC),
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = (textSize.value - 2).sp
                            )
                        }
                    }
                    Text(
                        text = "${battery.levelPercent}%",
                        color = EmeraldSuccess,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = (textSize.value + 5).sp
                    )
                }
                LinearProgressIndicator(
                    progress = { battery.levelPercent / 100f },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = EmeraldSuccess,
                    trackColor = Color.White.copy(alpha = 0.12f)
                )
            }
        }
        IslandMode.MEDIA -> {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(accentColor.copy(alpha = 0.22f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.MusicNote,
                                contentDescription = "Track",
                                tint = accentColor,
                                modifier = Modifier.size(iconSize)
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = media.title,
                                color = Color.White,
                                fontFamily = SpaceGroteskFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = textSize,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${media.artist} • ${media.appName}",
                                color = Color(0xFFA7B1CC),
                                fontFamily = PlusJakartaFontFamily,
                                fontSize = (textSize.value - 2).sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    AudioVisualizerBars(active = media.playing, color = accentColor, barCount = 5)
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onMediaPrevious, modifier = Modifier.size(36.dp)) {
                        Icon(
                            Icons.Filled.SkipPrevious,
                            contentDescription = "Previous track",
                            tint = Color.White
                        )
                    }
                    IconButton(onClick = onMediaPlayPause, modifier = Modifier.size(40.dp)) {
                        Icon(
                            if (media.playing) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            contentDescription = "Play or Pause",
                            tint = accentColor
                        )
                    }
                    IconButton(onClick = onMediaNext, modifier = Modifier.size(36.dp)) {
                        Icon(
                            Icons.Filled.SkipNext,
                            contentDescription = "Next track",
                            tint = Color.White
                        )
                    }
                }
            }
        }
        IslandMode.NOTIFICATION -> {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val bmp = notification?.appIconBitmap
                if (bmp != null) {
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = notification.appName,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(accentColor.copy(alpha = 0.25f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Filled.NotificationsActive,
                            contentDescription = "Notification",
                            tint = accentColor
                        )
                    }
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = notification?.appName ?: "Notification Preview",
                        color = accentColor,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = (textSize.value - 2).sp
                    )
                    Text(
                        text = notification?.title ?: "Ready for incoming alerts",
                        color = Color.White,
                        fontFamily = SpaceGroteskFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = textSize,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = notification?.text ?: "Enable Notification Listener in Permissions",
                        color = Color(0xFFA7B1CC),
                        fontFamily = PlusJakartaFontFamily,
                        fontSize = (textSize.value - 1).sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
        IslandMode.MICROPHONE -> {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(Color(0x33FF9100)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Filled.Mic,
                            contentDescription = "Microphone active",
                            tint = Color(0xFFFF9100)
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(
                            text = if (mic.active) "Microphone Active" else "Mic Guard Standby",
                            color = Color.White,
                            fontFamily = SpaceGroteskFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = textSize
                        )
                        Text(
                            text = mic.sourceLabel,
                            color = Color(0xFFA7B1CC),
                            fontFamily = PlusJakartaFontFamily,
                            fontSize = (textSize.value - 2).sp
                        )
                    }
                }
                AudioVisualizerBars(
                    active = mic.active,
                    color = Color(0xFFFF9100),
                    barCount = 5,
                    level = mic.amplitudeLevel
                )
            }
        }
        IslandMode.CRICKET -> {
            val match = cricketMatch
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Filled.SportsCricket,
                            contentDescription = "Cricket",
                            tint = accentColor,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = match?.let {
                                if (it.demoData) "DEMO • ${it.seriesName}" else "LIVE • ${it.seriesName}"
                            } ?: "No Cricket Match Pinned",
                            color = accentColor,
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 10.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                if (match != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "${match.teamA}: ${match.scoreA}",
                            color = Color.White,
                            fontFamily = SpaceGroteskFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = textSize
                        )
                        Text(
                            text = "RR ${match.runRate} (${match.overs})",
                            color = EmeraldSuccess,
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = (textSize.value - 1).sp
                        )
                    }
                    Text(
                        text = "${match.teamB}: ${match.scoreB} • ${match.statusText}",
                        color = Color(0xFFA7B1CC),
                        fontFamily = PlusJakartaFontFamily,
                        fontSize = (textSize.value - 2).sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                } else {
                    Text(
                        text = "Open Sports Hub to pin a Cricket scoreboard",
                        color = Color(0xFFA7B1CC),
                        fontFamily = PlusJakartaFontFamily,
                        fontSize = textSize
                    )
                }
            }
        }
        IslandMode.FOOTBALL -> {
            val match = footballMatch
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = match?.let {
                            if (it.demoData) "DEMO • ${it.leagueName}" else "LIVE • ${it.leagueName}"
                        } ?: "Football Scoreboard",
                        color = accentColor,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 10.sp
                    )
                    if (match != null) {
                        Text(
                            text = match.matchTimer,
                            color = EmeraldSuccess,
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp
                        )
                    }
                }
                if (match != null) {
                    Text(
                        text = "${match.homeTeam}  ${match.homeScore} - ${match.awayScore}  ${match.awayTeam}",
                        color = Color.White,
                        fontFamily = SpaceGroteskFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = (textSize.value + 1).sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = match.events.lastOrNull()?.let { "${it.minute} ${it.detail}" } ?: match.statusText,
                        color = Color(0xFFA7B1CC),
                        fontFamily = PlusJakartaFontFamily,
                        fontSize = (textSize.value - 2).sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                } else {
                    Text(
                        text = "Open Sports Hub to pin a Football match",
                        color = Color(0xFFA7B1CC),
                        fontFamily = PlusJakartaFontFamily,
                        fontSize = textSize
                    )
                }
            }
        }
        IslandMode.DOWNLOAD -> {
            val progress = (liveActivity.downloadProgress ?: 64).coerceIn(0, 100)
            Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Downloading, contentDescription = "Download", tint = accentColor)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = liveActivity.downloadTitle ?: "Theme Pack Sync",
                            color = Color.White,
                            fontFamily = SpaceGroteskFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = textSize
                        )
                    }
                    Text(
                        text = "$progress%",
                        color = accentColor,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold
                    )
                }
                LinearProgressIndicator(
                    progress = { progress / 100f },
                    modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(4.dp)),
                    color = accentColor,
                    trackColor = Color.White.copy(alpha = 0.14f)
                )
            }
        }
        IslandMode.CLIPBOARD -> {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.ContentPaste, contentDescription = "Clipboard", tint = accentColor)
                Spacer(Modifier.width(10.dp))
                Column {
                    Text("Clipboard Preview", color = accentColor, fontFamily = JetBrainsMonoFontFamily, fontSize = 11.sp)
                    Text(
                        text = liveActivity.clipboardPreview ?: "Tap Clipboard Preview in Quick Panel",
                        color = Color.White,
                        fontFamily = PlusJakartaFontFamily,
                        fontSize = textSize,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
        IslandMode.CALL -> {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier.size(38.dp).clip(CircleShape).background(EmeraldSuccess.copy(alpha = 0.22f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Filled.Call, contentDescription = "Call", tint = EmeraldSuccess)
                    }
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text("Incoming Call Indicator", color = EmeraldSuccess, fontFamily = JetBrainsMonoFontFamily, fontSize = 11.sp)
                        Text(liveActivity.callerName ?: "Priority Contact", color = Color.White, fontFamily = SpaceGroteskFontFamily, fontWeight = FontWeight.Bold, fontSize = textSize)
                    }
                }
                Text("Preview", color = Color(0xFFA7B1CC), fontFamily = JetBrainsMonoFontFamily, fontSize = 11.sp)
            }
        }
        IslandMode.ALARM -> {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Alarm, contentDescription = "Alarm", tint = Color(0xFFFFAB40))
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text("Upcoming Alarm", color = Color(0xFFFFAB40), fontFamily = JetBrainsMonoFontFamily, fontSize = 11.sp)
                        Text(liveActivity.alarmLabel ?: "07:00 AM • Morning Glide", color = Color.White, fontFamily = SpaceGroteskFontFamily, fontWeight = FontWeight.Bold, fontSize = textSize)
                    }
                }
            }
        }
        IslandMode.TIMER, IslandMode.STOPWATCH -> {
            val isTimer = mode == IslandMode.TIMER
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Timer, contentDescription = mode.label, tint = accentColor)
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(mode.label, color = accentColor, fontFamily = JetBrainsMonoFontFamily, fontSize = 11.sp)
                        Text(
                            text = if (isTimer) {
                                if (liveActivity.timerRunning) "Countdown Active" else "Timer Paused"
                            } else {
                                if (liveActivity.stopwatchRunning) "Stopwatch Running" else "Stopwatch Ready"
                            },
                            color = Color.White,
                            fontFamily = SpaceGroteskFontFamily,
                            fontSize = textSize
                        )
                    }
                }
                Text(
                    text = formatSeconds(if (isTimer) liveActivity.timerRemainingSec else liveActivity.stopwatchElapsedSec),
                    color = Color.White,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp
                )
            }
        }
        else -> {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(accentColor.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Tune,
                            contentDescription = "NOW GLIDE",
                            tint = accentColor
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "NOW GLIDE Active",
                            color = Color.White,
                            fontFamily = SpaceGroteskFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = textSize
                        )
                        Text(
                            text = "Battery ${battery.levelPercent}% • Tap to collapse",
                            color = Color(0xFFA7B1CC),
                            fontFamily = PlusJakartaFontFamily,
                            fontSize = (textSize.value - 2).sp
                        )
                    }
                }
                Text(
                    text = battery.plugSource,
                    color = accentColor,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 11.sp
                )
            }
        }
    }
}

@Composable
private fun AudioVisualizerBars(
    active: Boolean,
    color: Color,
    barCount: Int,
    level: Float = 0.8f
) {
    val transition = rememberInfiniteTransition(label = "audioViz")
    val animValue by transition.animateFloat(
        initialValue = 0.25f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(420, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "vizBar"
    )
    Row(
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        for (i in 0 until barCount) {
            val factor = if (!active) 0.22f else (((animValue + i * 0.19f) % 1.0f) * level).coerceIn(0.25f, 1f)
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height((16 * factor).dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(color)
            )
        }
    }
}

private fun formatSeconds(totalSeconds: Int): String {
    val safe = totalSeconds.coerceAtLeast(0)
    val mins = safe / 60
    val secs = safe % 60
    return "%02d:%02d".format(mins, secs)
}
