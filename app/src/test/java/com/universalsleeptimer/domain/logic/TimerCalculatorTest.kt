package com.universalsleeptimer.domain.logic

import android.media.session.PlaybackState
import com.universalsleeptimer.domain.model.DetectedMediaSession
import com.universalsleeptimer.domain.model.PersistedTimerState
import com.universalsleeptimer.domain.model.SupportedMediaPlayer
import com.universalsleeptimer.domain.model.TimerPreset
import com.universalsleeptimer.domain.model.TimerStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TimerCalculatorTest {

    // 1. Countdown Calculations & Formatting
    @Test
    fun `computeRemainingMillis calculates exact difference from stored deadline and clamps at zero`() {
        val deadline = 1_700_000_060_000L
        assertEquals(60_000L, TimerCalculator.computeRemainingMillis(deadline, 1_700_000_000_000L))
        assertEquals(0L, TimerCalculator.computeRemainingMillis(deadline, 1_700_000_060_000L))
        assertEquals(0L, TimerCalculator.computeRemainingMillis(deadline, 1_700_000_090_000L))
        assertEquals(0L, TimerCalculator.computeRemainingMillis(0L, 1_700_000_000_000L))
    }

    @Test
    fun `formatCountdown formats MM_SS and HH_MM_SS accurately`() {
        assertEquals("00:00", TimerCalculator.formatCountdown(0L))
        assertEquals("00:01", TimerCalculator.formatCountdown(250L))
        assertEquals("29:59", TimerCalculator.formatCountdown(29 * 60_000L + 59_000L))
        assertEquals("30:00", TimerCalculator.formatCountdown(30 * 60_000L))
        assertEquals("01:00:00", TimerCalculator.formatCountdown(60 * 60_000L))
        assertEquals("01:05:09", TimerCalculator.formatCountdown(3_909_000L))
    }

    @Test
    fun `TimerPreset entries match exact required bottom sheet order`() {
        val labels = TimerPreset.entries.map { it.label }
        assertEquals(
            listOf(
                "5 minutes",
                "10 minutes",
                "15 minutes",
                "30 minutes",
                "45 minutes",
                "1 hour",
                "End of track",
                "Custom Time"
            ),
            labels
        )
    }

    // 2. Deadline Restoration After Process Restart
    @Test
    fun `deadline restoration reconstructs remaining countdown from persisted deadline`() {
        val startTime = 1_700_000_000_000L
        val thirtyMins = 30 * 60_000L
        val persisted = PersistedTimerState(
            timerId = startTime,
            status = TimerStatus.RUNNING,
            startTimestampMillis = startTime,
            deadlineEpochMillis = startTime + thirtyMins,
            selectedDurationMillis = thirtyMins,
            targetPackage = SupportedMediaPlayer.SPOTIFY.packageName,
            targetAppName = "Spotify"
        )

        // Simulate app reopening 12 minutes and 1 second later
        val reopenTime = startTime + (12 * 60_000L) + 1_000L
        val remaining = TimerCalculator.computeRemainingMillis(persisted.deadlineEpochMillis, reopenTime)
        assertEquals(17 * 60_000L + 59_000L, remaining)
        assertEquals("17:59", TimerCalculator.formatCountdown(remaining))
    }

    // 3. Timer Extension (+5 Mins)
    @Test
    fun `computeExtendedDeadline adds five minutes to active deadline without discarding remaining time`() {
        val now = 1_700_000_000_000L
        val currentDeadline = now + (18 * 60_000L) // 18 minutes left
        val extendedDeadline = TimerCalculator.computeExtendedDeadline(
            currentDeadlineEpochMillis = currentDeadline,
            nowEpochMillis = now
        )
        assertEquals(now + (23 * 60_000L), extendedDeadline)
    }

    // 4. Custom Time Validation & Cancellation
    @Test
    fun `validateCustomDuration rejects zero negative and oversized durations`() {
        assertNull(TimerCalculator.validateCustomDuration(0, 0))
        assertNull(TimerCalculator.validateCustomDuration(-1, 10))
        assertNull(TimerCalculator.validateCustomDuration(0, -5))
        assertNull(TimerCalculator.validateCustomDuration(25, 0))
        assertEquals(25 * 60_000L, TimerCalculator.validateCustomDuration(0, 25))
        assertEquals(90 * 60_000L, TimerCalculator.validateCustomDuration(1, 30))
    }

    // 5. Alarm Scheduling Decisions
    @Test
    fun `buildAlarmSchedulePlan respects exact alarm permission and computes fade pre-alarm`() {
        val now = 1_700_000_000_000L
        val deadline = now + (10 * 60_000L)

        val exactWithFade = TimerCalculator.buildAlarmSchedulePlan(
            timerId = 42L,
            nowEpochMillis = now,
            deadlineEpochMillis = deadline,
            canScheduleExactAlarms = true,
            fadeEnabled = true,
            fadeDurationSeconds = 10
        )
        assertTrue(exactWithFade.useExactAlarm)
        assertTrue(exactWithFade.scheduleFadeAlarm)
        assertEquals(deadline - 10_000L, exactWithFade.fadeTriggerEpochMillis)

        val inexactWithoutFade = TimerCalculator.buildAlarmSchedulePlan(
            timerId = 42L,
            nowEpochMillis = now,
            deadlineEpochMillis = deadline,
            canScheduleExactAlarms = false,
            fadeEnabled = false,
            fadeDurationSeconds = 10
        )
        assertFalse(inexactWithoutFade.useExactAlarm)
        assertFalse(inexactWithoutFade.scheduleFadeAlarm)
        assertEquals(0L, inexactWithoutFade.fadeTriggerEpochMillis)
    }

    // 6 & 7. Target-Package Selection & Ignoring Unrelated Media Sessions
    @Test
    fun `filterEligibleSessions ignores unrelated apps and selects active Spotify or YouTube Music`() {
        val unrelatedBrowserSession = DetectedMediaSession(
            packageName = "com.android.chrome",
            appName = "Chrome",
            isSupportedPlayer = false,
            isPlaying = true,
            playbackStateCode = PlaybackState.STATE_PLAYING,
            trackTitle = "Web Video"
        )
        val pausedSpotifySession = DetectedMediaSession(
            packageName = "com.spotify.music",
            appName = "Spotify",
            isSupportedPlayer = true,
            isPlaying = false,
            playbackStateCode = PlaybackState.STATE_PAUSED,
            trackTitle = "Night Owl"
        )
        val playingYouTubeMusicSession = DetectedMediaSession(
            packageName = "com.google.android.apps.youtube.music",
            appName = "YouTube Music",
            isSupportedPlayer = true,
            isPlaying = true,
            playbackStateCode = PlaybackState.STATE_PLAYING,
            trackTitle = "Ambient Drift"
        )

        val allSessions = listOf(
            unrelatedBrowserSession,
            pausedSpotifySession,
            playingYouTubeMusicSession
        )

        val eligible = TimerCalculator.filterEligibleSessions(allSessions, allowOtherMediaApps = false)
        assertEquals(2, eligible.size)
        assertFalse(eligible.any { it.packageName == "com.android.chrome" })

        // Automatically prioritizes the playing YouTube Music session over paused Spotify
        val autoSelected = TimerCalculator.selectTargetSession(allSessions, preferredPackage = null)
        assertNotNull(autoSelected)
        assertEquals("com.google.android.apps.youtube.music", autoSelected?.packageName)

        // Respects explicit user selection when preferredPackage is provided
        val userSelected = TimerCalculator.selectTargetSession(
            allSessions = allSessions,
            preferredPackage = "com.spotify.music"
        )
        assertEquals("com.spotify.music", userSelected?.packageName)
    }

    // 8. Duplicate-Completion Protection
    @Test
    fun `shouldExecuteCompletion prevents duplicate delivery and stale cancelled timer alarms`() {
        val runningState = PersistedTimerState(
            timerId = 1001L,
            status = TimerStatus.RUNNING,
            deadlineEpochMillis = 1_700_000_060_000L
        )
        assertTrue(TimerCalculator.shouldExecuteCompletion(runningState, 1001L))
        assertFalse(TimerCalculator.shouldExecuteCompletion(runningState, 999L)) // Stale replacement timer ID

        val alreadyCompletedState = runningState.copy(status = TimerStatus.COMPLETED)
        assertFalse(TimerCalculator.shouldExecuteCompletion(alreadyCompletedState, 1001L))

        val cancelledState = runningState.copy(status = TimerStatus.CANCELLED)
        assertFalse(TimerCalculator.shouldExecuteCompletion(cancelledState, 1001L))
    }

    // 9. Reboot Recovery
    @Test
    fun `evaluateRebootRecovery reschedules future deadline and safely marks past deadline expired`() {
        val bootTime = 1_700_000_500_000L

        val futureTimer = PersistedTimerState(
            timerId = 1L,
            status = TimerStatus.RUNNING,
            deadlineEpochMillis = bootTime + 300_000L
        )
        assertEquals(
            RebootDecision.RESCHEDULE_ACTIVE_TIMER,
            TimerCalculator.evaluateRebootRecovery(futureTimer, bootTime)
        )

        val pastTimer = PersistedTimerState(
            timerId = 2L,
            status = TimerStatus.RUNNING,
            deadlineEpochMillis = bootTime - 10_000L
        )
        assertEquals(
            RebootDecision.MARK_EXPIRED_DURING_REBOOT,
            TimerCalculator.evaluateRebootRecovery(pastTimer, bootTime)
        )

        val idleTimer = PersistedTimerState(status = TimerStatus.IDLE)
        assertEquals(
            RebootDecision.NO_OP,
            TimerCalculator.evaluateRebootRecovery(idleTimer, bootTime)
        )
    }

    // 10. Volume Restoration Safeguards
    @Test
    fun `shouldRestoreVolume restores only when untouched and skips when user changed volume or fixed`() {
        // Normal fade completion: preFade=10, faded down to 0, device is still at 0 -> restore!
        assertTrue(
            TimerCalculator.shouldRestoreVolume(
                preFadeVolume = 10,
                lastFadeSetVolume = 0,
                currentDeviceVolume = 0,
                isVolumeFixed = false
            )
        )

        // User manually raised or changed volume to 6 after fade set it to 2 -> do NOT overwrite user's choice!
        assertFalse(
            TimerCalculator.shouldRestoreVolume(
                preFadeVolume = 10,
                lastFadeSetVolume = 2,
                currentDeviceVolume = 6,
                isVolumeFixed = false
            )
        )

        // Device reports fixed volume -> do NOT attempt restore
        assertFalse(
            TimerCalculator.shouldRestoreVolume(
                preFadeVolume = 10,
                lastFadeSetVolume = 0,
                currentDeviceVolume = 0,
                isVolumeFixed = true
            )
        )
    }

    // 11. End of Track Calculation
    @Test
    fun `calculateEndOfTrackRemainingMillis computes remaining track time and rejects invalid metadata`() {
        val remaining = TimerCalculator.calculateEndOfTrackRemainingMillis(
            durationMillis = 240_000L, // 4:00 song
            positionMillis = 60_000L,  // at 1:00 when last updated
            lastPositionUpdateElapsedMillis = 10_000L,
            currentElapsedRealtimeMillis = 20_000L, // 10 seconds elapsed since last position update
            playbackSpeed = 1.0f,
            isPlaying = true
        )
        assertEquals(170_000L, remaining)

        // Rejects paused session or missing duration
        assertNull(
            TimerCalculator.calculateEndOfTrackRemainingMillis(
                durationMillis = -1L,
                positionMillis = 10_000L,
                lastPositionUpdateElapsedMillis = 10_000L,
                currentElapsedRealtimeMillis = 12_000L,
                playbackSpeed = 1.0f,
                isPlaying = true
            )
        )
        assertNull(
            TimerCalculator.calculateEndOfTrackRemainingMillis(
                durationMillis = 200_000L,
                positionMillis = 50_000L,
                lastPositionUpdateElapsedMillis = 10_000L,
                currentElapsedRealtimeMillis = 12_000L,
                playbackSpeed = 1.0f,
                isPlaying = false
            )
        )
    }
}
