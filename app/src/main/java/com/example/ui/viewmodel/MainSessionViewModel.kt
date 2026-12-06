package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.android.DynamicIslandStateHolder
import com.example.android.SystemControlManager
import com.example.data.firebase.LocalPreferencesStore
import com.example.data.firebase.NowGlideRepository
import com.example.data.sports.SportsRepository
import com.example.domain.model.CricketMatch
import com.example.domain.model.FootballMatch
import com.example.domain.model.IslandAnimationStyle
import com.example.domain.model.IslandConfig
import com.example.domain.model.IslandMode
import com.example.domain.model.IslandPresetTheme
import com.example.domain.model.MembershipTier
import com.example.domain.model.NotificationPreviewData
import com.example.domain.model.PermissionStatusState
import com.example.domain.model.SportsFeedState
import com.example.domain.model.UiThemeMode
import com.example.domain.model.UserProfile
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

class MainSessionViewModel(
    private val repository: NowGlideRepository,
    private val localStore: LocalPreferencesStore,
    private val sportsRepository: SportsRepository,
    private val systemControlManager: SystemControlManager,
    private val currentUserId: String,
    initialDisplayName: String,
    initialEmail: String
) : ViewModel() {

    val userProfileState: StateFlow<UiState<UserProfile?>> =
        repository.observeUserProfile(currentUserId)
            .map<UserProfile?, UiState<UserProfile?>> { profile ->
                if (profile != null) {
                    DynamicIslandStateHolder.updateMembershipTier(profile.tier)
                    viewModelScope.launch { localStore.saveLanguage(profile.languageCode) }
                }
                UiState.Success(profile)
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing user profile", rootError)
                emit(UiState.Error(rootError.message ?: "Failed to load profile"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading
            )

    private val _draftConfig = MutableStateFlow(IslandConfig(userId = currentUserId))
    val draftConfig: StateFlow<IslandConfig> = _draftConfig.asStateFlow()

    private val _savedConfigLoaded = MutableStateFlow(false)

    private val _permissions = MutableStateFlow(systemControlManager.readPermissionStatus())
    val permissions: StateFlow<PermissionStatusState> = _permissions.asStateFlow()

    private val _cricketFeed = MutableStateFlow(SportsFeedState<CricketMatch>(loading = true))
    val cricketFeed: StateFlow<SportsFeedState<CricketMatch>> = _cricketFeed.asStateFlow()

    private val _footballFeed = MutableStateFlow(SportsFeedState<FootballMatch>(loading = true))
    val footballFeed: StateFlow<SportsFeedState<FootballMatch>> = _footballFeed.asStateFlow()

    private val _actionStatus = MutableStateFlow<String?>(null)
    val actionStatus: StateFlow<String?> = _actionStatus.asStateFlow()

    private val _activationLoading = MutableStateFlow(false)
    val activationLoading: StateFlow<Boolean> = _activationLoading.asStateFlow()

    private val _activationError = MutableStateFlow<String?>(null)
    val activationError: StateFlow<String?> = _activationError.asStateFlow()

    private var timerJob: Job? = null
    private var stopwatchJob: Job? = null

    init {
        viewModelScope.launch {
            repository.ensureUserProfile(currentUserId, initialDisplayName, initialEmail)
        }
        viewModelScope.launch {
            repository.observeActiveIslandConfig(currentUserId)
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    Log.w(TAG, "Error observing island config", firestoreError ?: error)
                }
                .collect { remote ->
                    if (remote != null) {
                        _draftConfig.value = remote
                        DynamicIslandStateHolder.updateConfig(remote)
                        localStore.saveConfig(remote)
                        _savedConfigLoaded.value = true
                    } else if (!_savedConfigLoaded.value) {
                        val starter = IslandConfig(userId = currentUserId)
                        _draftConfig.value = starter
                        DynamicIslandStateHolder.updateConfig(starter)
                        _savedConfigLoaded.value = true
                    }
                }
        }
        refreshSportsFeeds()
        refreshPermissionsAndTelemetry()
    }

    fun refreshPermissionsAndTelemetry() {
        _permissions.value = systemControlManager.readPermissionStatus()
        systemControlManager.refreshTelemetry()
    }

    fun refreshSportsFeeds() {
        viewModelScope.launch {
            _cricketFeed.update { it.copy(loading = true) }
            _cricketFeed.value = sportsRepository.fetchCricketMatches()
        }
        viewModelScope.launch {
            _footballFeed.update { it.copy(loading = true) }
            _footballFeed.value = sportsRepository.fetchFootballMatches()
        }
    }

    fun selectFreePlan(onSuccess: () -> Unit) {
        viewModelScope.launch {
            val result = repository.selectFreePlan(currentUserId)
            result.onSuccess {
                onSuccess()
            }.onFailure { err ->
                _actionStatus.value = err.localizedMessage ?: "Failed to save Free plan"
            }
        }
    }

    fun activatePremium(code: String, onSuccess: () -> Unit) {
        viewModelScope.launch {
            _activationLoading.value = true
            _activationError.value = null
            val result = repository.activatePremiumWithCode(currentUserId, code)
            _activationLoading.value = false
            result.onSuccess {
                _actionStatus.value = "Premium Membership unlocked!"
                onSuccess()
            }.onFailure { err ->
                _activationError.value = err.localizedMessage ?: "Invalid activation code"
            }
        }
    }

    fun clearActivationError() {
        _activationError.value = null
    }

    fun clearActionStatus() {
        _actionStatus.value = null
    }

    fun updateDraftConfig(transform: (IslandConfig) -> IslandConfig) {
        val updated = transform(_draftConfig.value).copy(userId = currentUserId)
        _draftConfig.value = updated
        DynamicIslandStateHolder.updateConfig(updated)
        viewModelScope.launch { localStore.saveConfig(updated) }
    }

    fun applyPresetTheme(preset: IslandPresetTheme, currentTier: MembershipTier): Boolean {
        if (preset.premiumOnly && currentTier != MembershipTier.PREMIUM) {
            _actionStatus.value = "${preset.name} requires Premium Membership."
            return false
        }
        updateDraftConfig {
            it.copy(
                presetId = preset.id,
                name = preset.name,
                backgroundColorHex = preset.backgroundColorHex,
                accentColorHex = preset.accentColorHex,
                transparencyPercent = preset.transparencyPercent.toLong(),
                borderGlowEnabled = preset.borderGlowEnabled,
                borderGlowIntensity = preset.borderGlowIntensity.toLong(),
                animationStyle = preset.animationStyle.name
            )
        }
        _actionStatus.value = "Applied ${preset.name} preset"
        return true
    }

    fun applyAnimationStyle(style: IslandAnimationStyle, currentTier: MembershipTier): Boolean {
        if (style.premiumOnly && currentTier != MembershipTier.PREMIUM) {
            _actionStatus.value = "${style.label} animation requires Premium Membership."
            return false
        }
        updateDraftConfig { it.copy(animationStyle = style.name) }
        return true
    }

    fun saveStudioConfig() {
        viewModelScope.launch {
            val result = repository.saveActiveIslandConfig(currentUserId, _draftConfig.value)
            result.onSuccess {
                localStore.saveConfig(_draftConfig.value)
                _actionStatus.value = "Dynamic Island configuration saved to cloud"
            }.onFailure { err ->
                _actionStatus.value = err.localizedMessage ?: "Failed to save configuration"
            }
        }
    }

    fun resetStudioConfig() {
        viewModelScope.launch {
            val defaults = IslandConfig(userId = currentUserId)
            _draftConfig.value = defaults
            DynamicIslandStateHolder.updateConfig(defaults)
            localStore.saveConfig(defaults)
            val result = repository.resetActiveIslandConfig(currentUserId)
            result.onSuccess {
                _actionStatus.value = "Dynamic Island settings reset to defaults"
            }.onFailure { err ->
                _actionStatus.value = err.localizedMessage ?: "Reset saved locally; cloud sync failed"
            }
        }
    }

    fun setOverlayEnabled(enabled: Boolean): Boolean {
        if (enabled && !_permissions.value.overlayGranted) {
            systemControlManager.openOverlayPermissionSettings()
            _actionStatus.value = "Grant Display Over Other Apps permission to enable the overlay."
            return false
        }
        updateDraftConfig { it.copy(islandEnabled = enabled) }
        viewModelScope.launch {
            repository.saveActiveIslandConfig(currentUserId, _draftConfig.value)
        }
        if (enabled) {
            val started = systemControlManager.startOverlayService()
            if (!started) {
                _actionStatus.value = "Unable to start overlay service. Check overlay permission."
                return false
            }
            _actionStatus.value = "Dynamic Island overlay active"
        } else {
            systemControlManager.stopOverlayService()
            _actionStatus.value = "Dynamic Island overlay stopped"
        }
        return true
    }

    fun updateThemeMode(mode: UiThemeMode) {
        viewModelScope.launch {
            repository.updateUserPreferences(currentUserId, uiThemeMode = mode)
                .onSuccess { _actionStatus.value = "Theme updated to ${mode.label}" }
                .onFailure { _actionStatus.value = it.localizedMessage ?: "Failed to update theme" }
        }
    }

    fun updateLanguage(languageCode: String) {
        viewModelScope.launch {
            localStore.saveLanguage(languageCode)
            repository.updateUserPreferences(currentUserId, languageCode = languageCode)
                .onSuccess { _actionStatus.value = "Language set to ${languageCode.uppercase()}" }
                .onFailure { _actionStatus.value = it.localizedMessage ?: "Failed to update language" }
        }
    }

    fun triggerSampleNotificationPreview() {
        DynamicIslandStateHolder.postNotification(
            NotificationPreviewData(
                id = "preview_${System.currentTimeMillis()}",
                packageName = "com.example",
                appName = "NOW GLIDE",
                title = "Dynamic Island Ready",
                text = "Live notifications from other apps appear here when Listener is enabled.",
                timestampMs = System.currentTimeMillis()
            )
        )
    }

    fun startTimer(seconds: Int) {
        timerJob?.cancel()
        DynamicIslandStateHolder.updateLiveActivity {
            it.copy(timerRemainingSec = seconds, timerRunning = true)
        }
        DynamicIslandStateHolder.setMode(IslandMode.TIMER, expand = true)
        timerJob = viewModelScope.launch {
            while (isActive) {
                delay(1000L)
                val cur = DynamicIslandStateHolder.liveActivity.value.timerRemainingSec
                if (cur <= 1) {
                    DynamicIslandStateHolder.updateLiveActivity {
                        it.copy(timerRemainingSec = 0, timerRunning = false, alarmLabel = "Timer Complete")
                    }
                    DynamicIslandStateHolder.setMode(IslandMode.ALARM, expand = true)
                    break
                } else {
                    DynamicIslandStateHolder.updateLiveActivity {
                        it.copy(timerRemainingSec = cur - 1)
                    }
                }
            }
        }
    }

    fun stopTimer() {
        timerJob?.cancel()
        timerJob = null
        DynamicIslandStateHolder.updateLiveActivity { it.copy(timerRunning = false) }
    }

    fun toggleStopwatch() {
        val running = DynamicIslandStateHolder.liveActivity.value.stopwatchRunning
        if (running) {
            stopwatchJob?.cancel()
            stopwatchJob = null
            DynamicIslandStateHolder.updateLiveActivity { it.copy(stopwatchRunning = false) }
        } else {
            DynamicIslandStateHolder.updateLiveActivity { it.copy(stopwatchRunning = true) }
            DynamicIslandStateHolder.setMode(IslandMode.STOPWATCH, expand = true)
            stopwatchJob = viewModelScope.launch {
                while (isActive) {
                    delay(1000L)
                    DynamicIslandStateHolder.updateLiveActivity {
                        it.copy(stopwatchElapsedSec = it.stopwatchElapsedSec + 1)
                    }
                }
            }
        }
    }

    fun resetStopwatch() {
        stopwatchJob?.cancel()
        stopwatchJob = null
        DynamicIslandStateHolder.updateLiveActivity {
            it.copy(stopwatchElapsedSec = 0, stopwatchRunning = false)
        }
    }

    fun startMicVisualizer(): Boolean {
        val ok = systemControlManager.startMicVisualizer(viewModelScope)
        if (ok) {
            DynamicIslandStateHolder.setMode(IslandMode.MICROPHONE, expand = true)
        } else {
            _actionStatus.value = "Microphone permission required for Mic Visualizer."
        }
        return ok
    }

    fun stopMicVisualizer() {
        systemControlManager.stopMicVisualizer()
    }

    fun previewClipboardInIsland() {
        val clip = systemControlManager.readClipboardPreview()
        if (clip.isNullOrBlank()) {
            _actionStatus.value = "Clipboard is empty"
        } else {
            DynamicIslandStateHolder.updateLiveActivity { it.copy(clipboardPreview = clip) }
            DynamicIslandStateHolder.setMode(IslandMode.CLIPBOARD, expand = true)
        }
    }

    fun pinCricket(match: CricketMatch) {
        DynamicIslandStateHolder.pinCricketMatch(match)
        _actionStatus.value = "Pinned ${match.teamA} vs ${match.teamB} to Dynamic Island"
    }

    fun pinFootball(match: FootballMatch) {
        DynamicIslandStateHolder.pinFootballMatch(match)
        _actionStatus.value = "Pinned ${match.homeTeam} vs ${match.awayTeam} to Dynamic Island"
    }

    override fun onCleared() {
        super.onCleared()
        timerJob?.cancel()
        stopwatchJob?.cancel()
        systemControlManager.release()
    }

    companion object {
        private const val TAG = "MainSessionVM"
    }
}
