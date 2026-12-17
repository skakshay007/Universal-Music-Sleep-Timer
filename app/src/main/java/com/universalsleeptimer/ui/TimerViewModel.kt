package com.universalsleeptimer.ui

import android.app.Application
import android.os.SystemClock
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.universalsleeptimer.SleepTimerApplication
import com.universalsleeptimer.domain.logic.TimerCalculator
import com.universalsleeptimer.domain.model.AppSettings
import com.universalsleeptimer.domain.model.DetectedMediaSession
import com.universalsleeptimer.domain.model.PersistedTimerState
import com.universalsleeptimer.domain.model.TimerPreset
import com.universalsleeptimer.domain.model.TimerStatus
import com.universalsleeptimer.service.MusicNotificationListenerService
import com.universalsleeptimer.system.PermissionHelper
import com.universalsleeptimer.system.PermissionStatusSnapshot
import com.universalsleeptimer.system.StartTimerResult
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class TimerUiState(
    val persistedTimer: PersistedTimerState = PersistedTimerState(),
    val settings: AppSettings = AppSettings(),
    val permissions: PermissionStatusSnapshot = PermissionStatusSnapshot(),
    val eligibleSessions: List<DetectedMediaSession> = emptyList(),
    val selectedSession: DetectedMediaSession? = null,
    val remainingMillis: Long = 0L,
    val formattedCountdown: String = "00:00",
    val progressFraction: Float = 0f,
    val isVolumeFixed: Boolean = false,
    val isDndPolicyAccessGranted: Boolean = false,
    val isBottomSheetOpen: Boolean = false,
    val isCustomTimeDialogOpen: Boolean = false,
    val isSettingsScreenOpen: Boolean = false,
    val bannerMessage: String? = null,
    val isBannerError: Boolean = false
) {
    val isTimerRunning: Boolean
        get() = persistedTimer.status == TimerStatus.RUNNING && remainingMillis > 0L

    val endOfTrackPreviewMillis: Long?
        get() {
            val session = selectedSession ?: return null
            return TimerCalculator.calculateEndOfTrackRemainingMillis(
                durationMillis = session.durationMillis,
                positionMillis = session.positionMillis,
                lastPositionUpdateElapsedMillis = session.lastPositionUpdateTimeElapsedMillis,
                currentElapsedRealtimeMillis = SystemClock.elapsedRealtime(),
                playbackSpeed = session.playbackSpeed,
                isPlaying = session.isPlaying
            )
        }
}

class TimerViewModel(application: Application) : AndroidViewModel(application) {

    private val app: SleepTimerApplication = application as SleepTimerApplication
    private val coordinator = app.timerCoordinator
    private val repository = app.repository
    private val mediaSessionController = app.mediaSessionController
    private val volumeFadeController = app.volumeFadeController
    private val dndController = app.dndController

    private val _uiState = MutableStateFlow(
        TimerUiState(
            isVolumeFixed = volumeFadeController.isVolumeFixed,
            isDndPolicyAccessGranted = dndController.isNotificationPolicyAccessGranted()
        )
    )
    val uiState: StateFlow<TimerUiState> = _uiState.asStateFlow()

    private var userPreferredPackage: String? = null

    init {
        observePersistedTimerState()
        observeAppSettings()
        observeMediaSessionChanges()
        startForegroundCountdownTicker()
        refreshEnvironmentAndSessions()
    }

    private fun observePersistedTimerState() {
        viewModelScope.launch {
            repository.timerStateFlow.collectLatest { timerState ->
                if (timerState.targetPackage.isNotBlank() && userPreferredPackage == null) {
                    userPreferredPackage = timerState.targetPackage
                }
                val now = System.currentTimeMillis()
                val remaining = if (timerState.isActive) {
                    TimerCalculator.computeRemainingMillis(timerState.deadlineEpochMillis, now)
                } else {
                    0L
                }
                val progress = if (timerState.isActive) {
                    TimerCalculator.computeProgressFraction(
                        remainingMillis = remaining,
                        totalDurationMillis = timerState.selectedDurationMillis
                    )
                } else {
                    0f
                }

                _uiState.update { current ->
                    current.copy(
                        persistedTimer = timerState,
                        remainingMillis = remaining,
                        formattedCountdown = TimerCalculator.formatCountdown(remaining),
                        progressFraction = progress
                    )
                }
            }
        }
    }

    private fun observeAppSettings() {
        viewModelScope.launch {
            repository.appSettingsFlow.collectLatest { settings ->
                _uiState.update { current ->
                    current.copy(settings = settings)
                }
                refreshEligibleSessions(settings.allowOtherMediaApps)
            }
        }
    }

    private fun observeMediaSessionChanges() {
        viewModelScope.launch {
            MusicNotificationListenerService.sessionChangeTick.collectLatest {
                refreshEnvironmentAndSessions()
            }
        }
    }

    /**
     * Lightweight UI ticker that recomputes remaining time from the stored deadline while the screen is visible.
     * Background execution relies on AlarmManager, never on this UI coroutine.
     */
    private fun startForegroundCountdownTicker() {
        viewModelScope.launch {
            while (true) {
                val snapshot = _uiState.value.persistedTimer
                if (snapshot.isActive) {
                    val now = System.currentTimeMillis()
                    val remaining = TimerCalculator.computeRemainingMillis(
                        deadlineEpochMillis = snapshot.deadlineEpochMillis,
                        nowEpochMillis = now
                    )
                    val progress = TimerCalculator.computeProgressFraction(
                        remainingMillis = remaining,
                        totalDurationMillis = snapshot.selectedDurationMillis
                    )
                    _uiState.update { current ->
                        current.copy(
                            remainingMillis = remaining,
                            formattedCountdown = TimerCalculator.formatCountdown(remaining),
                            progressFraction = progress
                        )
                    }
                    if (remaining <= 0L) {
                        coordinator.reconcileStateOnForeground()
                        refreshEnvironmentAndSessions()
                    }
                    delay(250L)
                } else {
                    delay(1000L)
                }
            }
        }
    }

    fun refreshEnvironmentAndSessions() {
        val context = getApplication<Application>()
        val permissions = PermissionHelper.inspectPermissions(context)
        val allowOther = _uiState.value.settings.allowOtherMediaApps
        val sessions = mediaSessionController.getEligibleMediaSessions(allowOther)
        val selected = TimerCalculator.selectTargetSession(
            allSessions = sessions,
            preferredPackage = userPreferredPackage ?: _uiState.value.persistedTimer.targetPackage.takeIf { it.isNotBlank() },
            allowOtherMediaApps = allowOther
        )

        _uiState.update { current ->
            current.copy(
                permissions = permissions,
                eligibleSessions = sessions,
                selectedSession = selected,
                isVolumeFixed = volumeFadeController.isVolumeFixed,
                isDndPolicyAccessGranted = dndController.isNotificationPolicyAccessGranted()
            )
        }

        viewModelScope.launch {
            coordinator.reconcileStateOnForeground()
        }
    }

    private fun refreshEligibleSessions(allowOtherMediaApps: Boolean) {
        val sessions = mediaSessionController.getEligibleMediaSessions(allowOtherMediaApps)
        val selected = TimerCalculator.selectTargetSession(
            allSessions = sessions,
            preferredPackage = userPreferredPackage,
            allowOtherMediaApps = allowOtherMediaApps
        )
        _uiState.update { current ->
            current.copy(
                eligibleSessions = sessions,
                selectedSession = selected
            )
        }
    }

    fun selectMediaPlayerPackage(packageName: String) {
        userPreferredPackage = packageName
        refreshEligibleSessions(_uiState.value.settings.allowOtherMediaApps)
    }

    fun openSleepTimerBottomSheet() {
        refreshEnvironmentAndSessions()
        _uiState.update { it.copy(isBottomSheetOpen = true, bannerMessage = null) }
    }

    fun closeSleepTimerBottomSheet() {
        _uiState.update { it.copy(isBottomSheetOpen = false) }
    }

    fun openCustomTimeDialog() {
        _uiState.update {
            it.copy(
                isBottomSheetOpen = false,
                isCustomTimeDialogOpen = true
            )
        }
    }

    fun closeCustomTimeDialog() {
        _uiState.update { it.copy(isCustomTimeDialogOpen = false) }
    }

    fun openSettingsScreen() {
        refreshEnvironmentAndSessions()
        _uiState.update { it.copy(isSettingsScreenOpen = true) }
    }

    fun closeSettingsScreen() {
        _uiState.update { it.copy(isSettingsScreenOpen = false) }
    }

    fun dismissBanner() {
        _uiState.update { it.copy(bannerMessage = null, isBannerError = false) }
    }

    /**
     * Handles user selection of a preset from the "Sleep timer" bottom sheet.
     */
    fun onPresetSelected(preset: TimerPreset) {
        when (preset) {
            TimerPreset.CUSTOM_TIME -> {
                openCustomTimeDialog()
            }
            TimerPreset.END_OF_TRACK -> {
                startEndOfTrack()
            }
            else -> {
                val durationMillis = preset.durationMillis ?: return
                startCountdownWithDuration(durationMillis)
            }
        }
    }

    /**
     * Validates and starts a custom duration timer from the Custom Time dialog.
     */
    fun onCustomTimeConfirmed(hours: Int, minutes: Int) {
        val validDurationMillis = TimerCalculator.validateCustomDuration(hours, minutes)
        if (validDurationMillis == null) {
            _uiState.update {
                it.copy(
                    bannerMessage = "Invalid custom duration. Please choose between 1 minute and 24 hours.",
                    isBannerError = true
                )
            }
            return
        }
        _uiState.update { it.copy(isCustomTimeDialogOpen = false) }
        startCountdownWithDuration(validDurationMillis)
    }

    private fun startCountdownWithDuration(durationMillis: Long) {
        refreshEnvironmentAndSessions()
        val stateSnapshot = _uiState.value

        if (!stateSnapshot.permissions.isNotificationListenerEnabled) {
            _uiState.update {
                it.copy(
                    isBottomSheetOpen = false,
                    bannerMessage = "Notification Access is disabled. Enable Notification Access first so the app can detect and pause active music players.",
                    isBannerError = true
                )
            }
            return
        }

        val targetSession = stateSnapshot.selectedSession
        if (targetSession == null) {
            _uiState.update {
                it.copy(
                    isBottomSheetOpen = false,
                    bannerMessage = "No active music session detected. Start playing a supported music player first.",
                    isBannerError = true
                )
            }
            return
        }

        viewModelScope.launch {
            when (val result = coordinator.startCountdownTimer(durationMillis, targetSession)) {
                is StartTimerResult.Started -> {
                    _uiState.update {
                        it.copy(
                            isBottomSheetOpen = false,
                            bannerMessage = "Sleep timer started for ${targetSession.appName}.",
                            isBannerError = false
                        )
                    }
                }
                is StartTimerResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isBottomSheetOpen = false,
                            bannerMessage = result.reason,
                            isBannerError = true
                        )
                    }
                }
            }
        }
    }

    private fun startEndOfTrack() {
        refreshEnvironmentAndSessions()
        val stateSnapshot = _uiState.value

        if (!stateSnapshot.permissions.isNotificationListenerEnabled) {
            _uiState.update {
                it.copy(
                    isBottomSheetOpen = false,
                    bannerMessage = "Notification Access is required to inspect track duration and pause playback.",
                    isBannerError = true
                )
            }
            return
        }

        val targetSession = stateSnapshot.selectedSession
        if (targetSession == null) {
            _uiState.update {
                it.copy(
                    isBottomSheetOpen = false,
                    bannerMessage = "No active Spotify or YouTube Music session detected.",
                    isBannerError = true
                )
            }
            return
        }

        viewModelScope.launch {
            when (val result = coordinator.startEndOfTrackTimer(targetSession)) {
                is StartTimerResult.Started -> {
                    _uiState.update {
                        it.copy(
                            isBottomSheetOpen = false,
                            bannerMessage = "End of track timer started for ${targetSession.appName}.",
                            isBannerError = false
                        )
                    }
                }
                is StartTimerResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isBottomSheetOpen = false,
                            bannerMessage = result.reason,
                            isBannerError = true
                        )
                    }
                }
            }
        }
    }

    fun addFiveMinutes() {
        viewModelScope.launch {
            val updated = coordinator.extendActiveTimerByFiveMinutes()
            if (updated != null) {
                _uiState.update {
                    it.copy(
                        bannerMessage = "Added +5 minutes to active timer.",
                        isBannerError = false
                    )
                }
            }
        }
    }

    fun cancelTimer() {
        viewModelScope.launch {
            coordinator.cancelActiveTimer()
            _uiState.update {
                it.copy(
                    bannerMessage = "Timer cancelled. Music playback was not paused.",
                    isBannerError = false
                )
            }
        }
    }

    fun setVolumeFadeEnabled(enabled: Boolean) {
        if (volumeFadeController.isVolumeFixed && enabled) {
            _uiState.update {
                it.copy(
                    bannerMessage = "Volume fade-out is unavailable because this device uses fixed volume output.",
                    isBannerError = true
                )
            }
            return
        }
        viewModelScope.launch {
            repository.updateAppSettings { it.copy(volumeFadeEnabled = enabled) }
        }
    }

    fun setVolumeFadeDurationSeconds(seconds: Int) {
        viewModelScope.launch {
            repository.updateAppSettings {
                it.copy(volumeFadeDurationSeconds = seconds.coerceIn(5, 60))
            }
        }
    }

    fun setAllowOtherMediaApps(allow: Boolean) {
        viewModelScope.launch {
            repository.updateAppSettings { it.copy(allowOtherMediaApps = allow) }
            refreshEnvironmentAndSessions()
        }
    }

    fun setEnableDndOnExpire(enabled: Boolean) {
        viewModelScope.launch {
            repository.updateAppSettings { it.copy(enableDndOnExpire = enabled) }
        }
    }

    fun setShakeToExtendEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.updateAppSettings { it.copy(shakeToExtendEnabled = enabled) }
        }
    }

    fun setQuickTileDurationMinutes(minutes: Int) {
        viewModelScope.launch {
            repository.updateAppSettings {
                it.copy(quickTileDurationMinutes = minutes.coerceIn(5, 120))
            }
            com.universalsleeptimer.service.SleepTimerTileService.requestTileUpdate(getApplication())
        }
    }

    fun addFiveMinutesFromShake() {
        viewModelScope.launch {
            val updated = coordinator.extendActiveTimerByFiveMinutes()
            if (updated != null) {
                _uiState.update {
                    it.copy(
                        bannerMessage = "Shake detected • Added +5 minutes to timer.",
                        isBannerError = false
                    )
                }
            }
        }
    }
}
