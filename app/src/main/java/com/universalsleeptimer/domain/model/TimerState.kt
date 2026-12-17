package com.universalsleeptimer.domain.model

enum class TimerStatus {
    IDLE,
    RUNNING,
    COMPLETED,
    CANCELLED,
    EXPIRED_AFTER_REBOOT
}

enum class TimerMode {
    COUNTDOWN,
    END_OF_TRACK
}

enum class PauseResult {
    NONE,
    PAUSED_VERIFIED,
    PAUSE_REQUESTED_UNVERIFIED,
    ALREADY_PAUSED,
    SESSION_UNAVAILABLE,
    PERMISSION_MISSING,
    PAUSE_FAILED,
    EXPIRED_DURING_REBOOT;

    val isSuccess: Boolean
        get() = this == PAUSED_VERIFIED || this == ALREADY_PAUSED
}

data class PersistedTimerState(
    val timerId: Long = 0L,
    val status: TimerStatus = TimerStatus.IDLE,
    val mode: TimerMode = TimerMode.COUNTDOWN,
    val startTimestampMillis: Long = 0L,
    val deadlineEpochMillis: Long = 0L,
    val selectedDurationMillis: Long = 0L,
    val targetPackage: String = "",
    val targetAppName: String = "",
    val targetTrackTitle: String = "",
    val isExactAlarmScheduled: Boolean = true,
    val fadeEnabledSnapshot: Boolean = false,
    val fadeDurationSecondsSnapshot: Int = 10,
    val isFading: Boolean = false,
    val preFadeVolume: Int = -1,
    val lastFadeSetVolume: Int = -1,
    val lastPauseResult: PauseResult = PauseResult.NONE,
    val lastCompletionMessage: String = "",
    val completedAtMillis: Long = 0L
) {
    val isActive: Boolean
        get() = status == TimerStatus.RUNNING && deadlineEpochMillis > 0L
}
