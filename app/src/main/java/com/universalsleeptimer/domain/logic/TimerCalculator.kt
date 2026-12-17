package com.universalsleeptimer.domain.logic

import com.universalsleeptimer.domain.model.DetectedMediaSession
import com.universalsleeptimer.domain.model.PersistedTimerState
import com.universalsleeptimer.domain.model.SupportedMediaPlayer
import com.universalsleeptimer.domain.model.TimerStatus
import java.util.Locale
import kotlin.math.ceil

enum class RebootDecision {
    NO_OP,
    RESCHEDULE_ACTIVE_TIMER,
    MARK_EXPIRED_DURING_REBOOT
}

data class AlarmSchedulePlan(
    val timerId: Long,
    val deadlineEpochMillis: Long,
    val useExactAlarm: Boolean,
    val scheduleFadeAlarm: Boolean,
    val fadeTriggerEpochMillis: Long
)

/**
 * Pure domain calculations for countdown math, deadline extensions, target session filtering,
 * duplicate completion protection, reboot recovery, and safe volume restoration.
 */
object TimerCalculator {

    const val FIVE_MINUTES_MILLIS = 5 * 60_000L
    const val MAX_CUSTOM_DURATION_MILLIS = 24 * 60 * 60_000L
    const val MIN_VALID_DURATION_MILLIS = 1_000L

    /**
     * Calculates remaining milliseconds from the persisted deadline.
     * Never relies on decrementing an in-memory counter.
     */
    fun computeRemainingMillis(deadlineEpochMillis: Long, nowEpochMillis: Long): Long {
        if (deadlineEpochMillis <= 0L) return 0L
        return (deadlineEpochMillis - nowEpochMillis).coerceAtLeast(0L)
    }

    /**
     * Calculates smooth progress fraction in [0f, 1f] for the circular countdown indicator.
     */
    fun computeProgressFraction(
        remainingMillis: Long,
        totalDurationMillis: Long
    ): Float {
        if (totalDurationMillis <= 0L || remainingMillis <= 0L) return 0f
        return (remainingMillis.toFloat() / totalDurationMillis.toFloat()).coerceIn(0f, 1f)
    }

    /**
     * Formats remaining milliseconds as MM:SS (or HH:MM:SS when >= 1 hour).
     * Uses ceiling seconds while remainingMillis > 0 so 29,999ms displays as 00:30 instead of jumping to 00:00 early.
     */
    fun formatCountdown(remainingMillis: Long): String {
        if (remainingMillis <= 0L) return "00:00"
        val totalSeconds = ceil(remainingMillis / 1000.0).toLong().coerceAtLeast(0L)
        val hours = totalSeconds / 3600
        val minutes = (totalSeconds % 3600) / 60
        val seconds = totalSeconds % 60
        return if (hours > 0) {
            String.format(Locale.US, "%02d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format(Locale.US, "%02d:%02d", minutes, seconds)
        }
    }

    /**
     * Extends an active timer's deadline by [extensionMillis] (default +5 minutes).
     * Adds strictly to the existing deadline (or now + extension if deadline just passed),
     * preserving the user's remaining countdown.
     */
    fun computeExtendedDeadline(
        currentDeadlineEpochMillis: Long,
        nowEpochMillis: Long,
        extensionMillis: Long = FIVE_MINUTES_MILLIS
    ): Long {
        val base = maxOf(currentDeadlineEpochMillis, nowEpochMillis)
        return base + extensionMillis
    }

    /**
     * Validates custom hours and minutes input.
     * Returns duration in milliseconds, or null if invalid (<= 0, negative, or > 24 hours).
     */
    fun validateCustomDuration(hours: Int, minutes: Int): Long? {
        if (hours < 0 || minutes < 0) return null
        if (minutes > 59 && hours > 0) return null
        val totalMinutes = (hours * 60L) + minutes
        if (totalMinutes <= 0L) return null
        val durationMillis = totalMinutes * 60_000L
        if (durationMillis > MAX_CUSTOM_DURATION_MILLIS) return null
        return durationMillis
    }

    /**
     * Calculates remaining track duration in milliseconds from MediaSession metadata and PlaybackState.
     * Accounts for time elapsed since PlaybackState.lastPositionUpdateTime and current playbackSpeed.
     */
    fun calculateEndOfTrackRemainingMillis(
        durationMillis: Long,
        positionMillis: Long,
        lastPositionUpdateElapsedMillis: Long,
        currentElapsedRealtimeMillis: Long,
        playbackSpeed: Float,
        isPlaying: Boolean
    ): Long? {
        if (!isPlaying) return null
        if (durationMillis <= MIN_VALID_DURATION_MILLIS) return null
        if (positionMillis < 0L || positionMillis >= durationMillis) return null

        val effectiveSpeed = if (playbackSpeed > 0f) playbackSpeed else 1.0f
        val deltaElapsed = if (
            lastPositionUpdateElapsedMillis > 0L &&
            currentElapsedRealtimeMillis > lastPositionUpdateElapsedMillis
        ) {
            currentElapsedRealtimeMillis - lastPositionUpdateElapsedMillis
        } else {
            0L
        }

        val estimatedCurrentPosition = positionMillis + (deltaElapsed * effectiveSpeed).toLong()
        if (estimatedCurrentPosition >= durationMillis) return null

        val remainingTrackMillis = ((durationMillis - estimatedCurrentPosition) / effectiveSpeed).toLong()
        return remainingTrackMillis.takeIf { it >= MIN_VALID_DURATION_MILLIS }
    }

    /**
     * Filters and selects the target media session.
     * Ignores unrelated media apps unless allowOtherMediaApps is enabled.
     * Prioritizes:
     * 1. User's explicitly selected package if it is eligible and active
     * 2. Currently playing supported media session (Spotify / YouTube Music)
     * 3. Any paused/active supported media session
     */
    fun filterEligibleSessions(
        allSessions: List<DetectedMediaSession>,
        allowOtherMediaApps: Boolean = false
    ): List<DetectedMediaSession> {
        return allSessions.filter { session ->
            SupportedMediaPlayer.isSupportedPackage(session.packageName, allowOtherMediaApps)
        }
    }

    fun selectTargetSession(
        allSessions: List<DetectedMediaSession>,
        preferredPackage: String? = null,
        allowOtherMediaApps: Boolean = false
    ): DetectedMediaSession? {
        val eligible = filterEligibleSessions(allSessions, allowOtherMediaApps)
        if (eligible.isEmpty()) return null

        if (!preferredPackage.isNullOrBlank()) {
            eligible.firstOrNull { it.packageName == preferredPackage && it.isPlaying }?.let { return it }
            eligible.firstOrNull { it.packageName == preferredPackage }?.let { return it }
        }

        // Prefer actively playing official Spotify/YouTube Music session first
        eligible.firstOrNull { it.isPlaying && SupportedMediaPlayer.fromPackage(it.packageName) != null }
            ?.let { return it }

        // Then any playing eligible session
        eligible.firstOrNull { it.isPlaying }?.let { return it }

        // Finally fall back to the first eligible session
        return eligible.first()
    }

    /**
     * Determines alarm scheduling parameters including exact-alarm availability and optional volume fade pre-alarm.
     */
    fun buildAlarmSchedulePlan(
        timerId: Long,
        nowEpochMillis: Long,
        deadlineEpochMillis: Long,
        canScheduleExactAlarms: Boolean,
        fadeEnabled: Boolean,
        fadeDurationSeconds: Int
    ): AlarmSchedulePlan {
        val fadeMillis = (fadeDurationSeconds.coerceIn(1, 60)) * 1_000L
        val remainingMillis = (deadlineEpochMillis - nowEpochMillis).coerceAtLeast(0L)
        val shouldScheduleFade = fadeEnabled && remainingMillis > (fadeMillis + 2_000L)
        val fadeTriggerEpochMillis = if (shouldScheduleFade) {
            deadlineEpochMillis - fadeMillis
        } else {
            0L
        }

        return AlarmSchedulePlan(
            timerId = timerId,
            deadlineEpochMillis = deadlineEpochMillis,
            useExactAlarm = canScheduleExactAlarms,
            scheduleFadeAlarm = shouldScheduleFade,
            fadeTriggerEpochMillis = fadeTriggerEpochMillis
        )
    }

    /**
     * Protects against duplicate timer completion events or stale alarms from cancelled/replaced timers.
     */
    fun shouldExecuteCompletion(
        persistedState: PersistedTimerState,
        incomingTimerId: Long
    ): Boolean {
        if (persistedState.status != TimerStatus.RUNNING) return false
        if (persistedState.timerId <= 0L) return false
        if (incomingTimerId > 0L && persistedState.timerId != incomingTimerId) return false
        return true
    }

    /**
     * Evaluates how a persisted timer should be handled when the device finishes booting.
     * Never assumes music is still playing after a reboot if the deadline already passed.
     */
    fun evaluateRebootRecovery(
        persistedState: PersistedTimerState,
        nowEpochMillis: Long
    ): RebootDecision {
        if (persistedState.status != TimerStatus.RUNNING || persistedState.deadlineEpochMillis <= 0L) {
            return RebootDecision.NO_OP
        }
        return if (persistedState.deadlineEpochMillis > nowEpochMillis) {
            RebootDecision.RESCHEDULE_ACTIVE_TIMER
        } else {
            RebootDecision.MARK_EXPIRED_DURING_REBOOT
        }
    }

    /**
     * Determines whether the original media volume can be safely restored after a fade-out.
     * Restores ONLY if:
     * - Volume is not fixed on the device
     * - Original pre-fade volume is valid (> 0)
     * - Current device volume matches [lastFadeSetVolume] (proving the user did not manually adjust volume)
     * - Current device volume is lower than [preFadeVolume]
     */
    fun shouldRestoreVolume(
        preFadeVolume: Int,
        lastFadeSetVolume: Int,
        currentDeviceVolume: Int,
        isVolumeFixed: Boolean
    ): Boolean {
        if (isVolumeFixed) return false
        if (preFadeVolume <= 0 || lastFadeSetVolume < 0) return false
        if (currentDeviceVolume >= preFadeVolume) return false
        return currentDeviceVolume == lastFadeSetVolume
    }
}
