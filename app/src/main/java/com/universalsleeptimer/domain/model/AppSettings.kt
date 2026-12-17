package com.universalsleeptimer.domain.model

/**
 * User-configurable settings persisted in DataStore.
 * Volume fade-out, DND on expire, and shake-to-extend are disabled by default.
 */
data class AppSettings(
    val volumeFadeEnabled: Boolean = false,
    val volumeFadeDurationSeconds: Int = DEFAULT_FADE_DURATION_SECONDS,
    val allowOtherMediaApps: Boolean = false,
    val enableDndOnExpire: Boolean = false,
    val shakeToExtendEnabled: Boolean = false,
    val quickTileDurationMinutes: Int = DEFAULT_QUICK_TILE_DURATION_MINUTES
) {
    companion object {
        const val DEFAULT_FADE_DURATION_SECONDS = 10
        const val DEFAULT_QUICK_TILE_DURATION_MINUTES = 30
        val AVAILABLE_FADE_DURATIONS_SECONDS = listOf(5, 10, 15, 20, 30)
        val AVAILABLE_QUICK_TILE_DURATIONS_MINUTES = listOf(15, 30, 45, 60)
    }
}
