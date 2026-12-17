package com.universalsleeptimer.media

import android.content.ComponentName
import android.content.Context
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import com.universalsleeptimer.domain.logic.TimerCalculator
import com.universalsleeptimer.domain.model.DetectedMediaSession
import com.universalsleeptimer.domain.model.PauseResult
import com.universalsleeptimer.domain.model.SupportedMediaPlayer
import com.universalsleeptimer.service.MusicNotificationListenerService
import com.universalsleeptimer.system.PermissionHelper
import kotlinx.coroutines.delay

data class PauseExecutionOutcome(
    val result: PauseResult,
    val message: String,
    val verifiedPaused: Boolean
)

/**
 * Integrates with Android's MediaSessionManager and MediaController.TransportControls
 * to detect and pause active playback in Spotify, YouTube Music, and other eligible players.
 */
class MediaSessionController(
    private val context: Context
) {

    private val mediaSessionManager: MediaSessionManager? by lazy {
        context.getSystemService(Context.MEDIA_SESSION_SERVICE) as? MediaSessionManager
    }

    private val listenerComponent: ComponentName by lazy {
        ComponentName(context, MusicNotificationListenerService::class.java)
    }

    /**
     * Queries MediaSessionManager for all active media sessions and filters them to eligible players.
     * Returns empty list if Notification Listener access is not enabled.
     */
    fun getEligibleMediaSessions(allowOtherMediaApps: Boolean = false): List<DetectedMediaSession> {
        if (!PermissionHelper.isNotificationListenerEnabled(context)) {
            return emptyList()
        }
        val controllers = getRawActiveControllers()
        val snapshots = controllers.map { controller ->
            mapControllerToSession(controller, allowOtherMediaApps)
        }
        return TimerCalculator.filterEligibleSessions(snapshots, allowOtherMediaApps)
    }

    /**
     * Returns all raw active MediaControllers when Notification Access is granted.
     */
    fun getRawActiveControllers(): List<MediaController> {
        if (!PermissionHelper.isNotificationListenerEnabled(context)) {
            return emptyList()
        }
        return try {
            mediaSessionManager?.getActiveSessions(listenerComponent).orEmpty()
        } catch (_: SecurityException) {
            emptyList()
        } catch (_: Exception) {
            emptyList()
        }
    }

    /**
     * Attempts to pause playback strictly for [targetPackage].
     * Never pauses unrelated applications.
     * Verifies resulting PlaybackState before reporting PAUSED_VERIFIED.
     */
    suspend fun pauseTargetSession(
        targetPackage: String,
        targetAppName: String
    ): PauseExecutionOutcome {
        val displayApp = targetAppName.ifBlank {
            SupportedMediaPlayer.resolveDisplayName(targetPackage)
        }

        if (targetPackage.isBlank()) {
            return PauseExecutionOutcome(
                result = PauseResult.SESSION_UNAVAILABLE,
                message = "No target media player package was stored with the timer.",
                verifiedPaused = false
            )
        }

        if (!PermissionHelper.isNotificationListenerEnabled(context)) {
            return PauseExecutionOutcome(
                result = PauseResult.PERMISSION_MISSING,
                message = "Could not pause $displayApp: Notification Access permission is disabled.",
                verifiedPaused = false
            )
        }

        val matchingControllers = getRawActiveControllers().filter {
            it.packageName == targetPackage
        }

        if (matchingControllers.isEmpty()) {
            return PauseExecutionOutcome(
                result = PauseResult.SESSION_UNAVAILABLE,
                message = "Could not pause $displayApp: its media session was no longer active or accessible.",
                verifiedPaused = false
            )
        }

        val playingControllers = matchingControllers.filter { controller ->
            isActivelyPlayingState(controller.playbackState?.state)
        }

        if (playingControllers.isEmpty()) {
            return PauseExecutionOutcome(
                result = PauseResult.ALREADY_PAUSED,
                message = "$displayApp playback was already paused before the timer expired.",
                verifiedPaused = true
            )
        }

        return try {
            playingControllers.forEach { controller ->
                controller.transportControls.pause()
            }

            // Poll playback state over up to 750ms to verify whether the player transitioned to PAUSED/STOPPED
            var verified = false
            repeat(5) {
                delay(150L)
                val refreshedMatching = getRawActiveControllers().filter {
                    it.packageName == targetPackage
                }
                val stillPlaying = refreshedMatching.any { controller ->
                    isActivelyPlayingState(controller.playbackState?.state)
                }
                if (!stillPlaying) {
                    verified = true
                    return@repeat
                }
            }

            if (verified) {
                PauseExecutionOutcome(
                    result = PauseResult.PAUSED_VERIFIED,
                    message = "Successfully paused $displayApp playback.",
                    verifiedPaused = true
                )
            } else {
                PauseExecutionOutcome(
                    result = PauseResult.PAUSE_REQUESTED_UNVERIFIED,
                    message = "Sent pause request to $displayApp, but playback state remained active or could not be verified.",
                    verifiedPaused = false
                )
            }
        } catch (e: Exception) {
            PauseExecutionOutcome(
                result = PauseResult.PAUSE_FAILED,
                message = "Failed to pause $displayApp (${e.javaClass.simpleName}).",
                verifiedPaused = false
            )
        }
    }

    private fun mapControllerToSession(
        controller: MediaController,
        allowOtherMediaApps: Boolean
    ): DetectedMediaSession {
        val pkg = controller.packageName
        val playbackState = controller.playbackState
        val metadata = controller.metadata
        val stateCode = playbackState?.state ?: PlaybackState.STATE_NONE
        val isPlaying = isActivelyPlayingState(stateCode)

        val title = metadata?.getString(MediaMetadata.METADATA_KEY_TITLE)
            ?: metadata?.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE)
        val artist = metadata?.getString(MediaMetadata.METADATA_KEY_ARTIST)
            ?: metadata?.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST)
        val album = metadata?.getString(MediaMetadata.METADATA_KEY_ALBUM)
        val duration = metadata?.getLong(MediaMetadata.METADATA_KEY_DURATION) ?: -1L

        val actions = playbackState?.actions ?: 0L
        val canPause = actions == 0L ||
            (actions and PlaybackState.ACTION_PAUSE) != 0L ||
            (actions and PlaybackState.ACTION_PLAY_PAUSE) != 0L ||
            (actions and PlaybackState.ACTION_STOP) != 0L

        return DetectedMediaSession(
            packageName = pkg,
            appName = PermissionHelper.resolveAppLabel(context, pkg),
            isSupportedPlayer = SupportedMediaPlayer.isSupportedPackage(pkg, allowOtherMediaApps),
            isPlaying = isPlaying,
            playbackStateCode = stateCode,
            trackTitle = title,
            artistName = artist,
            albumName = album,
            durationMillis = duration,
            positionMillis = playbackState?.position ?: -1L,
            lastPositionUpdateTimeElapsedMillis = playbackState?.lastPositionUpdateTime ?: 0L,
            playbackSpeed = playbackState?.playbackSpeed ?: 1.0f,
            canPause = canPause
        )
    }

    companion object {
        fun isActivelyPlayingState(stateCode: Int?): Boolean {
            return when (stateCode) {
                PlaybackState.STATE_PLAYING,
                PlaybackState.STATE_BUFFERING,
                PlaybackState.STATE_FAST_FORWARDING,
                PlaybackState.STATE_REWINDING,
                PlaybackState.STATE_SKIPPING_TO_NEXT,
                PlaybackState.STATE_SKIPPING_TO_PREVIOUS,
                PlaybackState.STATE_SKIPPING_TO_QUEUE_ITEM -> true
                else -> false
            }
        }
    }
}
