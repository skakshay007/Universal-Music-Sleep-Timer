package com.universalsleeptimer.system

import android.content.Context
import android.media.AudioManager
import com.universalsleeptimer.data.TimerStateStore
import com.universalsleeptimer.domain.logic.TimerCalculator
import com.universalsleeptimer.domain.model.TimerStatus
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

/**
 * Safely manages gradual volume fade-out on AudioManager.STREAM_MUSIC before timer expiration,
 * and restores the original volume only when the user has not manually adjusted it.
 */
class VolumeFadeController(
    context: Context,
    private val repository: TimerStateStore
) {

    private val audioManager: AudioManager? =
        context.applicationContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager

    val isVolumeFixed: Boolean
        get() = audioManager?.isVolumeFixed ?: true

    fun getCurrentMusicVolume(): Int {
        return audioManager?.getStreamVolume(AudioManager.STREAM_MUSIC) ?: 0
    }

    fun getMaxMusicVolume(): Int {
        return audioManager?.getStreamMaxVolume(AudioManager.STREAM_MUSIC) ?: 15
    }

    /**
     * Performs a gradual volume fade-out up to the timer deadline.
     * Persists [preFadeVolume] and [lastFadeSetVolume] at every step so process restarts
     * or cancellations can safely restore the original volume without overwriting manual user changes.
     */
    suspend fun executeFadeOutUntilDeadline(
        expectedTimerId: Long,
        fadeDurationSeconds: Int
    ) {
        val manager = audioManager ?: return
        if (manager.isVolumeFixed) return

        val stateSnapshot = repository.getTimerStateSnapshot()
        if (stateSnapshot.status != TimerStatus.RUNNING || stateSnapshot.timerId != expectedTimerId) {
            return
        }

        val initialVolume = manager.getStreamVolume(AudioManager.STREAM_MUSIC)
        if (initialVolume <= 0) return

        // Persist the starting volume before making any change
        repository.updateTimerState { current ->
            if (current.timerId == expectedTimerId && current.status == TimerStatus.RUNNING) {
                current.copy(
                    isFading = true,
                    preFadeVolume = if (current.preFadeVolume > 0) current.preFadeVolume else initialVolume,
                    lastFadeSetVolume = initialVolume
                )
            } else {
                current
            }
        }

        val clampedDurationSec = fadeDurationSeconds.coerceIn(2, 30)
        val steps = clampedDurationSec.coerceIn(4, 15)
        val stepIntervalMillis = ((clampedDurationSec * 1000L) / steps).coerceIn(250L, 1000L)

        var lastAppliedVolume = initialVolume

        for (step in 1..steps) {
            val latestState = repository.getTimerStateSnapshot()
            if (latestState.status != TimerStatus.RUNNING || latestState.timerId != expectedTimerId) {
                // Timer was cancelled or replaced mid-fade; restore safely
                restoreVolumeIfSafe(
                    preFadeVolume = latestState.preFadeVolume.takeIf { it > 0 } ?: initialVolume,
                    lastFadeSetVolume = lastAppliedVolume
                )
                return
            }

            // If deadline was extended (+5 Mins) so remaining time is now well beyond the fade window,
            // restore volume and exit the current fade cycle.
            val remainingMillis = latestState.deadlineEpochMillis - System.currentTimeMillis()
            if (remainingMillis > (clampedDurationSec * 1000L) + 3_000L) {
                restoreVolumeIfSafe(
                    preFadeVolume = latestState.preFadeVolume.takeIf { it > 0 } ?: initialVolume,
                    lastFadeSetVolume = lastAppliedVolume
                )
                repository.updateTimerState { current ->
                    current.copy(
                        isFading = false,
                        preFadeVolume = -1,
                        lastFadeSetVolume = -1
                    )
                }
                return
            }

            val currentDeviceVolume = manager.getStreamVolume(AudioManager.STREAM_MUSIC)
            if (currentDeviceVolume != lastAppliedVolume) {
                // User or another app manually adjusted the volume during the fade; respect manual input!
                repository.updateTimerState { current ->
                    current.copy(
                        isFading = false,
                        preFadeVolume = -1,
                        lastFadeSetVolume = -1
                    )
                }
                return
            }

            val fractionRemaining = ((steps - step).toFloat() / steps.toFloat()).coerceIn(0f, 1f)
            // Step down to 1 (minimum audible level before pause) or 0 on the final step right before pause
            val targetVolume = (initialVolume * fractionRemaining).roundToInt().coerceAtLeast(
                if (step == steps) 0 else 1
            )

            if (targetVolume < currentDeviceVolume) {
                setMusicStreamVolumeSafely(manager, targetVolume)
                lastAppliedVolume = manager.getStreamVolume(AudioManager.STREAM_MUSIC)
                repository.updateTimerState { current ->
                    if (current.timerId == expectedTimerId) {
                        current.copy(lastFadeSetVolume = lastAppliedVolume)
                    } else {
                        current
                    }
                }
            }

            if (step < steps) {
                delay(stepIntervalMillis)
            }
        }
    }

    /**
     * Restores the original pre-fade volume ONLY if the device volume still equals [lastFadeSetVolume].
     * Returns true if volume was restored.
     */
    suspend fun restoreFromPersistedStateIfSafe(): Boolean {
        val state = repository.getTimerStateSnapshot()
        val restored = restoreVolumeIfSafe(
            preFadeVolume = state.preFadeVolume,
            lastFadeSetVolume = state.lastFadeSetVolume
        )
        if (state.isFading || state.preFadeVolume >= 0 || state.lastFadeSetVolume >= 0) {
            repository.updateTimerState { current ->
                current.copy(
                    isFading = false,
                    preFadeVolume = -1,
                    lastFadeSetVolume = -1
                )
            }
        }
        return restored
    }

    fun restoreVolumeIfSafe(
        preFadeVolume: Int,
        lastFadeSetVolume: Int
    ): Boolean {
        val manager = audioManager ?: return false
        val currentDeviceVolume = manager.getStreamVolume(AudioManager.STREAM_MUSIC)
        val shouldRestore = TimerCalculator.shouldRestoreVolume(
            preFadeVolume = preFadeVolume,
            lastFadeSetVolume = lastFadeSetVolume,
            currentDeviceVolume = currentDeviceVolume,
            isVolumeFixed = manager.isVolumeFixed
        )
        if (!shouldRestore) {
            return false
        }
        return setMusicStreamVolumeSafely(manager, preFadeVolume)
    }

    private fun setMusicStreamVolumeSafely(manager: AudioManager, targetVolume: Int): Boolean {
        return try {
            val maxVol = manager.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
            val clamped = targetVolume.coerceIn(0, maxVol)
            manager.setStreamVolume(AudioManager.STREAM_MUSIC, clamped, 0)
            true
        } catch (_: SecurityException) {
            // Do Not Disturb policy or system restriction prevented volume change
            false
        } catch (_: Exception) {
            false
        }
    }
}
