package com.example.domain.model

import android.graphics.Bitmap
import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class MembershipTier {
    FREE,
    PREMIUM;

    companion object {
        fun fromString(raw: String?): MembershipTier =
            entries.firstOrNull { it.name == raw } ?: FREE
    }
}

enum class UiThemeMode(val label: String) {
    AUTO_TIER("Auto (Match Plan)"),
    FREE_RED_GLASS("Free Red Glass"),
    PREMIUM_ROYAL_GOLD("Royal Black & Gold"),
    CORE_FUSION("Electric Blue & Purple");

    companion object {
        fun fromString(raw: String?): UiThemeMode =
            entries.firstOrNull { it.name == raw } ?: AUTO_TIER
    }
}

enum class IslandAnimationStyle(val label: String, val premiumOnly: Boolean) {
    SPRING("Elastic Spring", false),
    FLUID("Fluid Glide", false),
    PULSE("Neon Pulse", true),
    HYPER_GLIDE("Hyper Glide 3D", true);

    companion object {
        fun fromString(raw: String?): IslandAnimationStyle =
            entries.firstOrNull { it.name == raw } ?: SPRING
    }
}

enum class IslandMode(val label: String) {
    COMPACT("Compact"),
    EXPANDED("Expanded"),
    CHARGING("Charging"),
    NOTIFICATION("Notification"),
    MEDIA("Music Player"),
    MICROPHONE("Mic Indicator"),
    QUICK_PANEL("Quick Panel"),
    CRICKET("Cricket Live"),
    FOOTBALL("Football Live"),
    TIMER("Timer"),
    STOPWATCH("Stopwatch"),
    ALARM("Alarm"),
    DOWNLOAD("Download"),
    CLIPBOARD("Clipboard"),
    CALL("Incoming Call"),
    BATTERY_SAVER("Battery Saver")
}

data class IslandPresetTheme(
    val id: String,
    val name: String,
    val description: String,
    val backgroundColorHex: String,
    val accentColorHex: String,
    val transparencyPercent: Int,
    val borderGlowEnabled: Boolean,
    val borderGlowIntensity: Int,
    val animationStyle: IslandAnimationStyle,
    val premiumOnly: Boolean
)

object IslandPresets {
    val all = listOf(
        IslandPresetTheme(
            id = "iphone_inspired",
            name = "iPhone Inspired",
            description = "Pure glossy obsidian pill with crisp white & subtle cyan ring",
            backgroundColorHex = "#06070D",
            accentColorHex = "#2979FF",
            transparencyPercent = 96,
            borderGlowEnabled = true,
            borderGlowIntensity = 40,
            animationStyle = IslandAnimationStyle.SPRING,
            premiumOnly = false
        ),
        IslandPresetTheme(
            id = "red_edition",
            name = "Red Edition",
            description = "Crimson glass pulse tailored for Free Plan",
            backgroundColorHex = "#19070D",
            accentColorHex = "#FF2E55",
            transparencyPercent = 90,
            borderGlowEnabled = true,
            borderGlowIntensity = 68,
            animationStyle = IslandAnimationStyle.FLUID,
            premiumOnly = false
        ),
        IslandPresetTheme(
            id = "neon_blue",
            name = "Neon Blue",
            description = "Electric cyan-blue aura with high-velocity glow",
            backgroundColorHex = "#061124",
            accentColorHex = "#00E5FF",
            transparencyPercent = 88,
            borderGlowEnabled = true,
            borderGlowIntensity = 88,
            animationStyle = IslandAnimationStyle.PULSE,
            premiumOnly = true
        ),
        IslandPresetTheme(
            id = "royal_gold",
            name = "Royal Gold",
            description = "Obsidian black & brushed metallic 24K gold edge",
            backgroundColorHex = "#120E04",
            accentColorHex = "#FFD54F",
            transparencyPercent = 94,
            borderGlowEnabled = true,
            borderGlowIntensity = 95,
            animationStyle = IslandAnimationStyle.HYPER_GLIDE,
            premiumOnly = true
        ),
        IslandPresetTheme(
            id = "cyber_purple",
            name = "Cyber Purple",
            description = "Deep ultraviolet matrix glow with 3D motion",
            backgroundColorHex = "#120824",
            accentColorHex = "#9D6CFF",
            transparencyPercent = 86,
            borderGlowEnabled = true,
            borderGlowIntensity = 90,
            animationStyle = IslandAnimationStyle.HYPER_GLIDE,
            premiumOnly = true
        ),
        IslandPresetTheme(
            id = "transparent_glass",
            name = "Transparent Glass",
            description = "Frosted ultra-translucent glassmorphic capsule",
            backgroundColorHex = "#121829",
            accentColorHex = "#7C9CFF",
            transparencyPercent = 58,
            borderGlowEnabled = true,
            borderGlowIntensity = 55,
            animationStyle = IslandAnimationStyle.FLUID,
            premiumOnly = true
        )
    )
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "NOW GLIDE Pilot",
    val email: String = "",
    val membershipTier: String = MembershipTier.FREE.name,
    val activationToken: String? = null,
    val languageCode: String = "en",
    val uiThemeMode: String = UiThemeMode.AUTO_TIER.name,
    val onboardingCompleted: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val tier: MembershipTier get() = MembershipTier.fromString(membershipTier)
    val themeMode: UiThemeMode get() = UiThemeMode.fromString(uiThemeMode)
}

@Keep
@IgnoreExtraProperties
data class IslandConfig(
    @DocumentId val id: String = "",
    val userId: String = "",
    val presetId: String = "iphone_inspired",
    val name: String = "Default Island",
    val widthDp: Long = 184L,
    val heightDp: Long = 38L,
    val horizontalOffsetDp: Long = 0L,
    val verticalOffsetDp: Long = 12L,
    val cornerRadiusDp: Long = 22L,
    val backgroundColorHex: String = "#06070D",
    val accentColorHex: String = "#2979FF",
    val transparencyPercent: Long = 94L,
    val borderGlowEnabled: Boolean = true,
    val borderGlowIntensity: Long = 60L,
    val animationStyle: String = IslandAnimationStyle.SPRING.name,
    val animationSpeedMs: Long = 320L,
    val iconSizeDp: Long = 20L,
    val textSizeSp: Long = 13L,
    val islandEnabled: Boolean = false,
    val chargingEnabled: Boolean = true,
    val notificationsEnabled: Boolean = true,
    val mediaEnabled: Boolean = true,
    val micIndicatorEnabled: Boolean = true,
    val quickPanelEnabled: Boolean = true,
    val cricketEnabled: Boolean = true,
    val footballEnabled: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedAnimationStyle: IslandAnimationStyle
        get() = IslandAnimationStyle.fromString(animationStyle)
}

data class BatteryTelemetry(
    val levelPercent: Int = 82,
    val charging: Boolean = false,
    val full: Boolean = false,
    val plugSource: String = "Battery",
    val temperatureCelsius: Float = 31.2f,
    val voltageMv: Int = 4120,
    val powerSaveMode: Boolean = false,
    val justConnectedAtMs: Long = 0L
)

data class NotificationPreviewData(
    val id: String,
    val packageName: String,
    val appName: String,
    val title: String,
    val text: String,
    val timestampMs: Long,
    val appIconBitmap: Bitmap? = null
)

data class MediaPlaybackData(
    val title: String = "No active media",
    val artist: String = "Start any music app",
    val appName: String = "MediaSession",
    val playing: Boolean = false,
    val hasActiveSession: Boolean = false
)

data class MicStatusData(
    val active: Boolean = false,
    val sourceLabel: String = "Idle",
    val amplitudeLevel: Float = 0f,
    val monitoringEnabled: Boolean = false
)

data class QuickPanelTelemetry(
    val wifiConnected: Boolean = false,
    val wifiLabel: String = "Unknown",
    val bluetoothEnabled: Boolean = false,
    val flashlightOn: Boolean = false,
    val volumePercent: Int = 60,
    val brightnessPercent: Int = 70,
    val canWriteBrightness: Boolean = false
)

data class LiveActivityData(
    val timerRemainingSec: Int = 0,
    val timerRunning: Boolean = false,
    val stopwatchElapsedSec: Int = 0,
    val stopwatchRunning: Boolean = false,
    val alarmLabel: String? = null,
    val downloadProgress: Int? = null,
    val downloadTitle: String? = null,
    val clipboardPreview: String? = null,
    val callerName: String? = null
)

data class CricketMatch(
    val id: String,
    val seriesName: String,
    val teamA: String,
    val teamB: String,
    val scoreA: String,
    val scoreB: String,
    val currentInnings: String,
    val overs: String,
    val wickets: String,
    val runRate: String,
    val statusText: String,
    val live: Boolean,
    val demoData: Boolean
)

data class FootballEvent(
    val minute: String,
    val team: String,
    val detail: String
)

data class FootballMatch(
    val id: String,
    val leagueName: String,
    val homeTeam: String,
    val awayTeam: String,
    val homeScore: Int,
    val awayScore: Int,
    val matchTimer: String,
    val statusText: String,
    val events: List<FootballEvent>,
    val live: Boolean,
    val demoData: Boolean
)

data class SportsFeedState<T>(
    val items: List<T> = emptyList(),
    val loading: Boolean = false,
    val isLiveApiConfigured: Boolean = false,
    val sourceLabel: String = "Demo Mode",
    val errorMessage: String? = null
)

data class PermissionStatusState(
    val overlayGranted: Boolean = false,
    val notificationListenerGranted: Boolean = false,
    val postNotificationsGranted: Boolean = false,
    val recordAudioGranted: Boolean = false,
    val writeSettingsGranted: Boolean = false,
    val ignoringBatteryOptimizations: Boolean = false
)
