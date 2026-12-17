package com.universalsleeptimer.system

import android.content.Context
import android.os.PowerManager
import android.os.SystemClock
import com.universalsleeptimer.data.SleepTimerRepository
import com.universalsleeptimer.domain.logic.RebootDecision
import com.universalsleeptimer.domain.logic.TimerCalculator
import com.universalsleeptimer.domain.model.DetectedMediaSession
import com.universalsleeptimer.domain.model.PauseResult
import com.universalsleeptimer.domain.model.PersistedTimerState
import com.universalsleeptimer.domain.model.TimerMode
import com.universalsleeptimer.domain.model.TimerStatus
import com.universalsleeptimer.media.MediaSessionController
import com.universalsleeptimer.service.SleepTimerTileService
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

sealed class StartTimerResult {
    data class Started(val state: PersistedTimerState) : StartTimerResult()
    data class Error(val reason: String) : StartTimerResult()
}

/**
 * Central, concurrency-safe coordinator for starting, extending, cancelling, fading,
 * completing, and recovering sleep timers across UI and background BroadcastReceivers.
 */
class TimerCoordinator(
    private val context: Context,
    val repository: SleepTimerRepository,
    val mediaSessionController: MediaSessionController,
    val alarmScheduler: AlarmScheduler,
    val notificationHelper: NotificationHelper,
    val volumeFadeController: VolumeFadeController,
    val dndController: DndController = DndController(context)
) {

    private val mutex = Mutex()

    /**
     * Starts a new countdown timer for the selected target media session.
     * Cancels any previous active timer first so stale alarms can never fire.
     */
    suspend fun startCountdownTimer(
        durationMillis: Long,
        targetSession: DetectedMediaSession,
        mode: TimerMode = TimerMode.COUNTDOWN
    ): StartTimerResult = mutex.withLock {
        if (durationMillis < TimerCalculator.MIN_VALID_DURATION_MILLIS) {
            return StartTimerResult.Error("Please select a valid timer duration greater than 0 seconds.")
        }

        // Safely clean up any previous timer or interrupted fade state before starting replacement
        volumeFadeController.restoreFromPersistedStateIfSafe()
        alarmScheduler.cancelAllAlarms()
        notificationHelper.cancelCompletionNotification()

        val settings = repository.getAppSettingsSnapshot()
        val nowMillis = System.currentTimeMillis()
        val deadlineMillis = nowMillis + durationMillis
        val newTimerId = nowMillis

        val schedulePlan = alarmScheduler.scheduleTimerAlarms(
            timerId = newTimerId,
            deadlineEpochMillis = deadlineMillis,
            fadeEnabled = settings.volumeFadeEnabled && !volumeFadeController.isVolumeFixed,
            fadeDurationSeconds = settings.volumeFadeDurationSeconds
        )

        val newState = PersistedTimerState(
            timerId = newTimerId,
            status = TimerStatus.RUNNING,
            mode = mode,
            startTimestampMillis = nowMillis,
            deadlineEpochMillis = deadlineMillis,
            selectedDurationMillis = durationMillis,
            targetPackage = targetSession.packageName,
            targetAppName = targetSession.appName,
            targetTrackTitle = "",
            isExactAlarmScheduled = schedulePlan.useExactAlarm,
            fadeEnabledSnapshot = settings.volumeFadeEnabled && !volumeFadeController.isVolumeFixed,
            fadeDurationSecondsSnapshot = settings.volumeFadeDurationSeconds,
            isFading = false,
            preFadeVolume = -1,
            lastFadeSetVolume = -1,
            lastPauseResult = PauseResult.NONE,
            lastCompletionMessage = "",
            completedAtMillis = 0L
        )

        repository.saveTimerState(newState)
        notificationHelper.showActiveTimerNotification(newState)
        SleepTimerTileService.requestTileUpdate(context)
        return StartTimerResult.Started(newState)
    }

    /**
     * Starts an "End of track" sleep timer if the target session exposes valid track duration and position.
     */
    suspend fun startEndOfTrackTimer(
        targetSession: DetectedMediaSession
    ): StartTimerResult {
        val remainingMillis = TimerCalculator.calculateEndOfTrackRemainingMillis(
            durationMillis = targetSession.durationMillis,
            positionMillis = targetSession.positionMillis,
            lastPositionUpdateElapsedMillis = targetSession.lastPositionUpdateTimeElapsedMillis,
            currentElapsedRealtimeMillis = SystemClock.elapsedRealtime(),
            playbackSpeed = targetSession.playbackSpeed,
            isPlaying = targetSession.isPlaying
        ) ?: return StartTimerResult.Error(
            "End of track is unavailable because ${targetSession.appName} is not currently exposing valid track duration and playback position metadata."
        )

        return startCountdownTimer(
            durationMillis = remainingMillis,
            targetSession = targetSession,
            mode = TimerMode.END_OF_TRACK
        )
    }

    /**
     * Adds 5 minutes (+300,000ms) to the active timer's deadline, updates DataStore,
     * reschedules AlarmManager, and updates the ongoing notification.
     */
    suspend fun extendActiveTimerByFiveMinutes(
        incomingTimerId: Long = 0L
    ): PersistedTimerState? = mutex.withLock {
        val current = repository.getTimerStateSnapshot()
        if (!TimerCalculator.shouldExecuteCompletion(current, incomingTimerId)) {
            return null
        }

        // If the timer was already inside its final volume fade window, restore original volume safely
        volumeFadeController.restoreFromPersistedStateIfSafe()

        val nowMillis = System.currentTimeMillis()
        val newDeadline = TimerCalculator.computeExtendedDeadline(
            currentDeadlineEpochMillis = current.deadlineEpochMillis,
            nowEpochMillis = nowMillis,
            extensionMillis = TimerCalculator.FIVE_MINUTES_MILLIS
        )
        val newTotalDuration = (newDeadline - current.startTimestampMillis)
            .coerceAtLeast(current.selectedDurationMillis + TimerCalculator.FIVE_MINUTES_MILLIS)

        val schedulePlan = alarmScheduler.scheduleTimerAlarms(
            timerId = current.timerId,
            deadlineEpochMillis = newDeadline,
            fadeEnabled = current.fadeEnabledSnapshot,
            fadeDurationSeconds = current.fadeDurationSecondsSnapshot
        )

        val updatedState = repository.updateTimerState { state ->
            state.copy(
                deadlineEpochMillis = newDeadline,
                selectedDurationMillis = newTotalDuration,
                mode = TimerMode.COUNTDOWN,
                isExactAlarmScheduled = schedulePlan.useExactAlarm,
                isFading = false,
                preFadeVolume = -1,
                lastFadeSetVolume = -1
            )
        }

        notificationHelper.showActiveTimerNotification(updatedState)
        SleepTimerTileService.requestTileUpdate(context)
        return updatedState
    }

    /**
     * Cancels the active timer without pausing playback.
     * Cancels AlarmManager alarms, removes the ongoing notification, stops any fade-out,
     * and safely restores pre-fade volume if untouched.
     */
    suspend fun cancelActiveTimer(
        incomingTimerId: Long = 0L
    ): PersistedTimerState = mutex.withLock {
        val current = repository.getTimerStateSnapshot()
        if (incomingTimerId > 0L && current.timerId != incomingTimerId && current.isActive) {
            return current
        }

        alarmScheduler.cancelAllAlarms()
        notificationHelper.cancelActiveTimerNotification()
        volumeFadeController.restoreFromPersistedStateIfSafe()
        SleepTimerTileService.requestTileUpdate(context)

        return repository.updateTimerState { state ->
            state.copy(
                status = TimerStatus.CANCELLED,
                deadlineEpochMillis = 0L,
                isFading = false,
                preFadeVolume = -1,
                lastFadeSetVolume = -1,
                lastPauseResult = PauseResult.NONE,
                lastCompletionMessage = "Sleep timer cancelled. Music playback was left untouched.",
                completedAtMillis = System.currentTimeMillis()
            )
        }
    }

    /**
     * Handles the pre-expiration volume fade alarm when optional volume fade-out is enabled.
     */
    suspend fun handleVolumeFadeStart(
        incomingTimerId: Long,
        fadeDurationSeconds: Int
    ) {
        val state = repository.getTimerStateSnapshot()
        if (!TimerCalculator.shouldExecuteCompletion(state, incomingTimerId)) {
            return
        }
        if (!state.fadeEnabledSnapshot) {
            return
        }

        withBoundedWakeLock(timeoutMillis = (fadeDurationSeconds.coerceIn(2, 30) + 4) * 1000L) {
            volumeFadeController.executeFadeOutUntilDeadline(
                expectedTimerId = state.timerId,
                fadeDurationSeconds = fadeDurationSeconds
            )
        }
    }

    /**
     * Executes timer completion when the deadline expires:
     * 1. Protects against duplicate delivery or cancelled timer IDs.
     * 2. Requests pause strictly on the stored target media session package.
     * 3. Verifies the resulting PlaybackState where possible.
     * 4. Restores original volume safely if volume fade-out was active and not manually changed.
     * 5. Updates DataStore state and posts the completion notification.
     */
    suspend fun handleTimerExpiration(
        incomingTimerId: Long = 0L
    ): PersistedTimerState? {
        return withBoundedWakeLock(timeoutMillis = 10_000L) {
            mutex.withLock {
                val current = repository.getTimerStateSnapshot()
                if (!TimerCalculator.shouldExecuteCompletion(current, incomingTimerId)) {
                    return@withLock null
                }

                alarmScheduler.cancelAllAlarms()

                val pauseOutcome = mediaSessionController.pauseTargetSession(
                    targetPackage = current.targetPackage,
                    targetAppName = current.targetAppName
                )

                // If volume was faded out, wait briefly after pause so audio buffers flush before restoring volume
                if (current.isFading || current.preFadeVolume > 0) {
                    delay(450L)
                    volumeFadeController.restoreFromPersistedStateIfSafe()
                }

                // Optionally activate Do Not Disturb (Priority / Alarms Only) on completion
                val settings = repository.getAppSettingsSnapshot()
                val dndActivated = if (settings.enableDndOnExpire) {
                    dndController.enablePriorityDndIfPermitted()
                } else {
                    false
                }
                val finalMessage = if (dndActivated) {
                    "${pauseOutcome.message} Do Not Disturb enabled."
                } else {
                    pauseOutcome.message
                }

                val completedState = repository.updateTimerState { state ->
                    state.copy(
                        status = TimerStatus.COMPLETED,
                        deadlineEpochMillis = 0L,
                        isFading = false,
                        preFadeVolume = -1,
                        lastFadeSetVolume = -1,
                        lastPauseResult = pauseOutcome.result,
                        lastCompletionMessage = finalMessage,
                        completedAtMillis = System.currentTimeMillis()
                    )
                }

                val notificationTitle = when (pauseOutcome.result) {
                    PauseResult.PAUSED_VERIFIED -> "Sleep Timer Completed • Playback Paused"
                    PauseResult.ALREADY_PAUSED -> "Sleep Timer Completed • Already Paused"
                    PauseResult.PAUSE_REQUESTED_UNVERIFIED -> "Sleep Timer Completed • Pause Sent"
                    else -> "Sleep Timer Completed • Could Not Pause"
                }

                notificationHelper.showCompletionNotification(
                    title = notificationTitle,
                    message = finalMessage
                )
                SleepTimerTileService.requestTileUpdate(context)

                completedState
            }
        }
    }

    /**
     * Handles device reboot or app update recovery:
     * - Reschedules AlarmManager and ongoing notification if a pending timer's deadline is still in the future.
     * - Safely marks the timer as EXPIRED_AFTER_REBOOT if its deadline passed while the device was off,
     *   without assuming music is playing after a reboot or triggering duplicate completions.
     */
    suspend fun handleDeviceBootCompleted() = mutex.withLock {
        val current = repository.getTimerStateSnapshot()
        val nowMillis = System.currentTimeMillis()

        // Ensure any stale pre-fade volume state is cleared after reboot
        when (TimerCalculator.evaluateRebootRecovery(current, nowMillis)) {
            RebootDecision.NO_OP -> Unit

            RebootDecision.RESCHEDULE_ACTIVE_TIMER -> {
                val plan = alarmScheduler.scheduleTimerAlarms(
                    timerId = current.timerId,
                    deadlineEpochMillis = current.deadlineEpochMillis,
                    fadeEnabled = current.fadeEnabledSnapshot,
                    fadeDurationSeconds = current.fadeDurationSecondsSnapshot
                )
                val updated = repository.updateTimerState { state ->
                    state.copy(
                        isExactAlarmScheduled = plan.useExactAlarm,
                        isFading = false,
                        preFadeVolume = -1,
                        lastFadeSetVolume = -1
                    )
                }
                notificationHelper.showActiveTimerNotification(updated)
            }

            RebootDecision.MARK_EXPIRED_DURING_REBOOT -> {
                alarmScheduler.cancelAllAlarms()
                notificationHelper.cancelActiveTimerNotification()
                val targetName = current.targetAppName.ifBlank { "the selected music player" }
                val message = "Timer for $targetName expired while the device was powered off or rebooting."
                repository.updateTimerState { state ->
                    state.copy(
                        status = TimerStatus.EXPIRED_AFTER_REBOOT,
                        deadlineEpochMillis = 0L,
                        isFading = false,
                        preFadeVolume = -1,
                        lastFadeSetVolume = -1,
                        lastPauseResult = PauseResult.EXPIRED_DURING_REBOOT,
                        lastCompletionMessage = message,
                        completedAtMillis = nowMillis
                    )
                }
            }
        }
    }

    /**
     * Reconciles persisted timer state when the app resumes (e.g. if an inexact alarm is slightly late
     * and the deadline has already been reached while the user is looking at the screen).
     */
    suspend fun reconcileStateOnForeground() {
        val snapshot = repository.getTimerStateSnapshot()
        if (snapshot.status == TimerStatus.RUNNING && snapshot.deadlineEpochMillis > 0L) {
            val now = System.currentTimeMillis()
            if (now >= snapshot.deadlineEpochMillis) {
                handleTimerExpiration(snapshot.timerId)
            }
        }
    }

    private suspend fun <T> withBoundedWakeLock(
        timeoutMillis: Long,
        block: suspend () -> T
    ): T {
        val powerManager = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
        val wakeLock = powerManager?.newWakeLock(
            PowerManager.PARTIAL_WAKE_LOCK,
            "UniversalMusicSleepTimer::TimerExecutionWakeLock"
        )?.apply {
            setReferenceCounted(false)
        }
        return try {
            wakeLock?.acquire(timeoutMillis)
            block()
        } finally {
            try {
                if (wakeLock?.isHeld == true) {
                    wakeLock.release()
                }
            } catch (_: Exception) {
            }
        }
    }
}
