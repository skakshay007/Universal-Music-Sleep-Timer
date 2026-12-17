package com.universalsleeptimer.domain.model

/**
 * Exact ordered options required for the "Sleep timer" bottom sheet.
 */
enum class TimerPreset(
    val label: String,
    val durationMillis: Long?
) {
    FIVE_MINUTES("5 minutes", 5 * 60_000L),
    TEN_MINUTES("10 minutes", 10 * 60_000L),
    FIFTEEN_MINUTES("15 minutes", 15 * 60_000L),
    THIRTY_MINUTES("30 minutes", 30 * 60_000L),
    FORTY_FIVE_MINUTES("45 minutes", 45 * 60_000L),
    ONE_HOUR("1 hour", 60 * 60_000L),
    END_OF_TRACK("End of track", null),
    CUSTOM_TIME("Custom Time", null);
}
