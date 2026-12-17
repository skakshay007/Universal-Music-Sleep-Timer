package com.universalsleeptimer.domain.model

import android.media.session.PlaybackState

/**
 * Represents a snapshot of an active Android MediaSession inspected via MediaSessionManager.
 */
data class DetectedMediaSession(
    val packageName: String,
    val appName: String,
    val isSupportedPlayer: Boolean,
    val isPlaying: Boolean,
    val playbackStateCode: Int,
    val trackTitle: String? = null,
    val artistName: String? = null,
    val albumName: String? = null,
    val durationMillis: Long = -1L,
    val positionMillis: Long = -1L,
    val lastPositionUpdateTimeElapsedMillis: Long = 0L,
    val playbackSpeed: Float = 1.0f,
    val canPause: Boolean = true
) {
    /**
     * Whether this media session exposes enough accurate duration and playback position metadata
     * to schedule an "End of track" sleep timer.
     */
    val supportsEndOfTrack: Boolean
        get() = isPlaying && durationMillis > 1_000L && positionMillis in 0L until durationMillis

    val playbackStatusLabel: String
        get() = when (playbackStateCode) {
            PlaybackState.STATE_PLAYING -> "Playing"
            PlaybackState.STATE_PAUSED -> "Paused"
            PlaybackState.STATE_BUFFERING -> "Buffering"
            PlaybackState.STATE_STOPPED -> "Stopped"
            PlaybackState.STATE_CONNECTING -> "Connecting"
            else -> if (isPlaying) "Playing" else "Idle"
        }

    val displayTrackSummary: String
        get() {
            val title = trackTitle?.takeIf { it.isNotBlank() }
            val artist = artistName?.takeIf { it.isNotBlank() }
            return when {
                title != null && artist != null -> "$title • $artist"
                title != null -> title
                else -> "Active media session ($playbackStatusLabel)"
            }
        }
}
