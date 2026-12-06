package com.example.android

import com.example.domain.model.BatteryTelemetry
import com.example.domain.model.CricketMatch
import com.example.domain.model.FootballMatch
import com.example.domain.model.IslandConfig
import com.example.domain.model.IslandMode
import com.example.domain.model.LiveActivityData
import com.example.domain.model.MediaPlaybackData
import com.example.domain.model.MembershipTier
import com.example.domain.model.MicStatusData
import com.example.domain.model.NotificationPreviewData
import com.example.domain.model.QuickPanelTelemetry
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

object DynamicIslandStateHolder {
    private val _config = MutableStateFlow(IslandConfig())
    val config: StateFlow<IslandConfig> = _config.asStateFlow()

    private val _membershipTier = MutableStateFlow(MembershipTier.FREE)
    val membershipTier: StateFlow<MembershipTier> = _membershipTier.asStateFlow()

    private val _activeMode = MutableStateFlow(IslandMode.COMPACT)
    val activeMode: StateFlow<IslandMode> = _activeMode.asStateFlow()

    private val _expanded = MutableStateFlow(false)
    val expanded: StateFlow<Boolean> = _expanded.asStateFlow()

    private val _battery = MutableStateFlow(BatteryTelemetry())
    val battery: StateFlow<BatteryTelemetry> = _battery.asStateFlow()

    private val _latestNotification = MutableStateFlow<NotificationPreviewData?>(null)
    val latestNotification: StateFlow<NotificationPreviewData?> = _latestNotification.asStateFlow()

    private val _media = MutableStateFlow(MediaPlaybackData())
    val media: StateFlow<MediaPlaybackData> = _media.asStateFlow()

    private val _mic = MutableStateFlow(MicStatusData())
    val mic: StateFlow<MicStatusData> = _mic.asStateFlow()

    private val _quickPanel = MutableStateFlow(QuickPanelTelemetry())
    val quickPanel: StateFlow<QuickPanelTelemetry> = _quickPanel.asStateFlow()

    private val _liveActivity = MutableStateFlow(LiveActivityData())
    val liveActivity: StateFlow<LiveActivityData> = _liveActivity.asStateFlow()

    private val _pinnedCricket = MutableStateFlow<CricketMatch?>(null)
    val pinnedCricket: StateFlow<CricketMatch?> = _pinnedCricket.asStateFlow()

    private val _pinnedFootball = MutableStateFlow<FootballMatch?>(null)
    val pinnedFootball: StateFlow<FootballMatch?> = _pinnedFootball.asStateFlow()

    private val _overlayRunning = MutableStateFlow(false)
    val overlayRunning: StateFlow<Boolean> = _overlayRunning.asStateFlow()

    // Real MediaController transport action hooks registered by NowGlideNotificationListenerService
    var mediaTransportPlayPause: (() -> Unit)? = null
    var mediaTransportNext: (() -> Unit)? = null
    var mediaTransportPrevious: (() -> Unit)? = null

    fun updateConfig(newConfig: IslandConfig) {
        _config.value = newConfig
    }

    fun updateMembershipTier(tier: MembershipTier) {
        _membershipTier.value = tier
    }

    fun setMode(mode: IslandMode, expand: Boolean = mode != IslandMode.COMPACT) {
        _activeMode.value = mode
        _expanded.value = expand
    }

    fun toggleExpanded() {
        val next = !_expanded.value
        _expanded.value = next
        if (!next && _activeMode.value == IslandMode.EXPANDED) {
            _activeMode.value = IslandMode.COMPACT
        } else if (next && _activeMode.value == IslandMode.COMPACT) {
            _activeMode.value = IslandMode.EXPANDED
        }
    }

    fun updateBattery(telemetry: BatteryTelemetry) {
        val prevCharging = _battery.value.charging
        _battery.value = telemetry
        if (!prevCharging && telemetry.charging && _config.value.chargingEnabled) {
            _activeMode.value = IslandMode.CHARGING
            _expanded.value = true
        } else if (telemetry.powerSaveMode && _activeMode.value == IslandMode.COMPACT) {
            _activeMode.value = IslandMode.BATTERY_SAVER
        }
    }

    fun postNotification(preview: NotificationPreviewData) {
        _latestNotification.value = preview
        if (_config.value.notificationsEnabled) {
            _activeMode.value = IslandMode.NOTIFICATION
            _expanded.value = true
        }
    }

    fun clearNotification() {
        _latestNotification.value = null
        if (_activeMode.value == IslandMode.NOTIFICATION) {
            _activeMode.value = IslandMode.COMPACT
            _expanded.value = false
        }
    }

    fun updateMedia(data: MediaPlaybackData) {
        _media.value = data
        if (data.playing && _config.value.mediaEnabled && _activeMode.value == IslandMode.COMPACT) {
            _activeMode.value = IslandMode.MEDIA
        }
    }

    fun toggleMediaPlayPause() {
        val transport = mediaTransportPlayPause
        if (transport != null && _media.value.hasActiveSession) {
            transport()
        } else {
            _media.update { it.copy(playing = !it.playing) }
        }
    }

    fun skipMediaNext() {
        val transport = mediaTransportNext
        if (transport != null && _media.value.hasActiveSession) {
            transport()
        }
    }

    fun skipMediaPrevious() {
        val transport = mediaTransportPrevious
        if (transport != null && _media.value.hasActiveSession) {
            transport()
        }
    }

    fun updateMic(data: MicStatusData) {
        _mic.value = data
        if (data.active && _config.value.micIndicatorEnabled) {
            _activeMode.value = IslandMode.MICROPHONE
        } else if (!data.active && _activeMode.value == IslandMode.MICROPHONE) {
            _activeMode.value = IslandMode.COMPACT
            _expanded.value = false
        }
    }

    fun updateQuickPanel(transform: (QuickPanelTelemetry) -> QuickPanelTelemetry) {
        _quickPanel.update(transform)
    }

    fun updateLiveActivity(transform: (LiveActivityData) -> LiveActivityData) {
        _liveActivity.update(transform)
    }

    fun pinCricketMatch(match: CricketMatch?) {
        _pinnedCricket.value = match
        if (match != null && _config.value.cricketEnabled) {
            _activeMode.value = IslandMode.CRICKET
            _expanded.value = true
        }
    }

    fun pinFootballMatch(match: FootballMatch?) {
        _pinnedFootball.value = match
        if (match != null && _config.value.footballEnabled) {
            _activeMode.value = IslandMode.FOOTBALL
            _expanded.value = true
        }
    }

    fun setOverlayRunning(running: Boolean) {
        _overlayRunning.value = running
    }
}
