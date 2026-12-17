package com.universalsleeptimer.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.universalsleeptimer.SleepTimerApplication
import com.universalsleeptimer.domain.model.AppSettings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Handles background AlarmManager broadcasts (timer expiration and volume fade-out start)
 * as well as ongoing notification action buttons (+5 Mins and Cancel Timer).
 */
class TimerCompletionReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        if (action !in SUPPORTED_ACTIONS) return

        // Require an explicit positive timerId so unauthenticated/malformed broadcasts without
        // a valid timer identifier can never trigger wildcard timer actions.
        val timerId = intent.getLongExtra(EXTRA_TIMER_ID, 0L)
        if (timerId <= 0L) return

        val app = context.applicationContext as? SleepTimerApplication ?: return
        val coordinator = app.timerCoordinator

        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                when (action) {
                    ACTION_TIMER_EXPIRED -> {
                        coordinator.handleTimerExpiration(incomingTimerId = timerId)
                    }
                    ACTION_TIMER_FADE_START -> {
                        val fadeSeconds = intent.getIntExtra(
                            EXTRA_FADE_DURATION_SECONDS,
                            AppSettings.DEFAULT_FADE_DURATION_SECONDS
                        ).coerceIn(2, 60)
                        coordinator.handleVolumeFadeStart(
                            incomingTimerId = timerId,
                            fadeDurationSeconds = fadeSeconds
                        )
                    }
                    ACTION_ADD_FIVE_MINUTES -> {
                        coordinator.extendActiveTimerByFiveMinutes(incomingTimerId = timerId)
                    }
                    ACTION_CANCEL_TIMER -> {
                        coordinator.cancelActiveTimer(incomingTimerId = timerId)
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val ACTION_TIMER_EXPIRED = "com.universalsleeptimer.ACTION_TIMER_EXPIRED"
        const val ACTION_TIMER_FADE_START = "com.universalsleeptimer.ACTION_TIMER_FADE_START"
        const val ACTION_ADD_FIVE_MINUTES = "com.universalsleeptimer.ACTION_ADD_FIVE_MINUTES"
        const val ACTION_CANCEL_TIMER = "com.universalsleeptimer.ACTION_CANCEL_TIMER"

        private val SUPPORTED_ACTIONS = setOf(
            ACTION_TIMER_EXPIRED,
            ACTION_TIMER_FADE_START,
            ACTION_ADD_FIVE_MINUTES,
            ACTION_CANCEL_TIMER
        )

        const val EXTRA_TIMER_ID = "extra_timer_id"
        const val EXTRA_FADE_DURATION_SECONDS = "extra_fade_duration_seconds"
    }
}
