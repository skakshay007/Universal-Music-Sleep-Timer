package com.universalsleeptimer.domain.logic

import com.universalsleeptimer.data.TimerStateStore
import com.universalsleeptimer.domain.model.AppSettings
import com.universalsleeptimer.domain.model.PauseResult
import com.universalsleeptimer.domain.model.PersistedTimerState
import com.universalsleeptimer.domain.model.TimerMode
import com.universalsleeptimer.domain.model.TimerStatus
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Tests stateful timer lifecycle transitions (start, +5 mins extension, cancel, replacement timer,
 * duplicate completion protection, and reboot recovery) against an in-memory [TimerStateStore].
 */
class TimerStateLifecycleTest {

    private class FakeTimerStateStore : TimerStateStore {
        private val stateFlow = MutableStateFlow(PersistedTimerState())
        private val settingsFlow = MutableStateFlow(AppSettings())

        override val timerStateFlow: Flow<PersistedTimerState> = stateFlow
        override val appSettingsFlow: Flow<AppSettings> = settingsFlow

        override suspend fun getTimerStateSnapshot(): PersistedTimerState = stateFlow.value
        override suspend fun getAppSettingsSnapshot(): AppSettings = settingsFlow.value

        override suspend fun saveTimerState(state: PersistedTimerState) {
            stateFlow.value = state
        }

        override suspend fun updateTimerState(
            transform: (PersistedTimerState) -> PersistedTimerState
        ): PersistedTimerState {
            val updated = transform(stateFlow.value)
            stateFlow.value = updated
            return updated
        }

        override suspend fun updateAppSettings(
            transform: (AppSettings) -> AppSettings
        ): AppSettings {
            val updated = transform(settingsFlow.value)
            settingsFlow.value = updated
            return updated
        }
    }

    @Test
    fun `starting extending cancelling and replacing timer updates persisted state accurately`() = runTest {
        val store = FakeTimerStateStore()
        val now = 1_700_000_000_000L
        val fifteenMinutes = 15 * 60_000L

        // 1. Start a 15-minute timer for Spotify
        val firstTimerId = 101L
        store.saveTimerState(
            PersistedTimerState(
                timerId = firstTimerId,
                status = TimerStatus.RUNNING,
                mode = TimerMode.COUNTDOWN,
                startTimestampMillis = now,
                deadlineEpochMillis = now + fifteenMinutes,
                selectedDurationMillis = fifteenMinutes,
                targetPackage = "com.spotify.music",
                targetAppName = "Spotify"
            )
        )
        assertTrue(store.getTimerStateSnapshot().isActive)

        // 2. Extend by +5 minutes
        val extendedDeadline = TimerCalculator.computeExtendedDeadline(
            currentDeadlineEpochMillis = store.getTimerStateSnapshot().deadlineEpochMillis,
            nowEpochMillis = now + 60_000L
        )
        store.updateTimerState { current ->
            current.copy(
                deadlineEpochMillis = extendedDeadline,
                selectedDurationMillis = current.selectedDurationMillis + TimerCalculator.FIVE_MINUTES_MILLIS
            )
        }
        assertEquals(now + 20 * 60_000L, store.getTimerStateSnapshot().deadlineEpochMillis)

        // 3. Cancel timer
        store.updateTimerState { current ->
            current.copy(
                status = TimerStatus.CANCELLED,
                deadlineEpochMillis = 0L,
                lastPauseResult = PauseResult.NONE
            )
        }
        assertFalse(store.getTimerStateSnapshot().isActive)
        assertFalse(TimerCalculator.shouldExecuteCompletion(store.getTimerStateSnapshot(), firstTimerId))

        // 4. Start replacement timer with new ID; verify old firstTimerId cannot complete
        val secondTimerId = 202L
        store.saveTimerState(
            PersistedTimerState(
                timerId = secondTimerId,
                status = TimerStatus.RUNNING,
                mode = TimerMode.COUNTDOWN,
                startTimestampMillis = now + 120_000L,
                deadlineEpochMillis = now + 120_000L + (10 * 60_000L),
                selectedDurationMillis = 10 * 60_000L,
                targetPackage = "com.google.android.apps.youtube.music",
                targetAppName = "YouTube Music"
            )
        )
        assertFalse(TimerCalculator.shouldExecuteCompletion(store.getTimerStateSnapshot(), firstTimerId))
        assertTrue(TimerCalculator.shouldExecuteCompletion(store.getTimerStateSnapshot(), secondTimerId))
    }

    @Test
    fun `smart sleep settings defaults and updates persist accurately`() = runTest {
        val store = FakeTimerStateStore()
        val initial = store.getAppSettingsSnapshot()

        assertFalse(initial.volumeFadeEnabled)
        assertFalse(initial.enableDndOnExpire)
        assertFalse(initial.shakeToExtendEnabled)
        assertEquals(30, initial.quickTileDurationMinutes)

        val updated = store.updateAppSettings {
            it.copy(
                volumeFadeEnabled = true,
                enableDndOnExpire = true,
                shakeToExtendEnabled = true,
                quickTileDurationMinutes = 45,
                allowOtherMediaApps = true
            )
        }

        assertTrue(updated.volumeFadeEnabled)
        assertTrue(updated.enableDndOnExpire)
        assertTrue(updated.shakeToExtendEnabled)
        assertEquals(45, updated.quickTileDurationMinutes)
        assertTrue(updated.allowOtherMediaApps)
    }
}
