package com.universalsleeptimer.system

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.universalsleeptimer.domain.logic.AlarmSchedulePlan
import com.universalsleeptimer.domain.logic.TimerCalculator
import com.universalsleeptimer.receiver.TimerCompletionReceiver

/**
 * Schedules and cancels background timer completion and optional pre-expiration fade-out alarms
 * using Android's AlarmManager.
 *
 * Uses RTC_WAKEUP + setExactAndAllowWhileIdle when exact alarm access is available,
 * and falls back gracefully to setAndAllowWhileIdle when exact alarm permission is denied.
 */
class AlarmScheduler(
    private val context: Context
) {

    private val alarmManager: AlarmManager? by lazy {
        context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager
    }

    /**
     * Schedules the timer completion alarm (and optional fade-out start alarm).
     * Returns the resulting [AlarmSchedulePlan] so the caller knows whether exact scheduling was used.
     */
    fun scheduleTimerAlarms(
        timerId: Long,
        deadlineEpochMillis: Long,
        fadeEnabled: Boolean,
        fadeDurationSeconds: Int
    ): AlarmSchedulePlan {
        cancelAllAlarms()

        val canScheduleExact = PermissionHelper.canScheduleExactAlarms(context)
        val nowMillis = System.currentTimeMillis()
        val plan = TimerCalculator.buildAlarmSchedulePlan(
            timerId = timerId,
            nowEpochMillis = nowMillis,
            deadlineEpochMillis = deadlineEpochMillis,
            canScheduleExactAlarms = canScheduleExact,
            fadeEnabled = fadeEnabled,
            fadeDurationSeconds = fadeDurationSeconds
        )

        val manager = alarmManager ?: return plan

        // 1. Schedule primary timer expiration alarm
        val expirationPendingIntent = buildExpirationPendingIntent(
            timerId = timerId,
            flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        scheduleSingleWakeupAlarm(
            manager = manager,
            triggerAtEpochMillis = plan.deadlineEpochMillis,
            pendingIntent = expirationPendingIntent,
            useExact = plan.useExactAlarm
        )

        // 2. Schedule optional volume fade-out pre-alarm if enabled and duration permits
        if (plan.scheduleFadeAlarm && plan.fadeTriggerEpochMillis > nowMillis) {
            val fadePendingIntent = buildFadeStartPendingIntent(
                timerId = timerId,
                fadeDurationSeconds = fadeDurationSeconds,
                flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            scheduleSingleWakeupAlarm(
                manager = manager,
                triggerAtEpochMillis = plan.fadeTriggerEpochMillis,
                pendingIntent = fadePendingIntent,
                useExact = plan.useExactAlarm
            )
        }

        return plan
    }

    /**
     * Cancels both the expiration alarm and any scheduled fade-out pre-alarm.
     */
    fun cancelAllAlarms() {
        val manager = alarmManager ?: return

        val existingExpirationPi = buildExpirationPendingIntent(
            timerId = 0L,
            flags = PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (existingExpirationPi != null) {
            manager.cancel(existingExpirationPi)
            existingExpirationPi.cancel()
        }

        val existingFadePi = buildFadeStartPendingIntent(
            timerId = 0L,
            fadeDurationSeconds = 10,
            flags = PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (existingFadePi != null) {
            manager.cancel(existingFadePi)
            existingFadePi.cancel()
        }
    }

    private fun scheduleSingleWakeupAlarm(
        manager: AlarmManager,
        triggerAtEpochMillis: Long,
        pendingIntent: PendingIntent?,
        useExact: Boolean
    ) {
        if (pendingIntent == null) return
        try {
            if (useExact) {
                manager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtEpochMillis,
                    pendingIntent
                )
            } else {
                manager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtEpochMillis,
                    pendingIntent
                )
            }
        } catch (_: SecurityException) {
            // Fallback to inexact Doze-aware alarm if exact alarm permission was revoked mid-flight
            manager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerAtEpochMillis,
                pendingIntent
            )
        }
    }

    private fun buildExpirationPendingIntent(timerId: Long, flags: Int): PendingIntent? {
        val intent = Intent(context, TimerCompletionReceiver::class.java).apply {
            action = TimerCompletionReceiver.ACTION_TIMER_EXPIRED
            putExtra(TimerCompletionReceiver.EXTRA_TIMER_ID, timerId)
        }
        return PendingIntent.getBroadcast(
            context,
            REQUEST_CODE_TIMER_EXPIRED,
            intent,
            flags
        )
    }

    private fun buildFadeStartPendingIntent(
        timerId: Long,
        fadeDurationSeconds: Int,
        flags: Int
    ): PendingIntent? {
        val intent = Intent(context, TimerCompletionReceiver::class.java).apply {
            action = TimerCompletionReceiver.ACTION_TIMER_FADE_START
            putExtra(TimerCompletionReceiver.EXTRA_TIMER_ID, timerId)
            putExtra(TimerCompletionReceiver.EXTRA_FADE_DURATION_SECONDS, fadeDurationSeconds)
        }
        return PendingIntent.getBroadcast(
            context,
            REQUEST_CODE_TIMER_FADE_START,
            intent,
            flags
        )
    }

    companion object {
        private const val REQUEST_CODE_TIMER_EXPIRED = 4001
        private const val REQUEST_CODE_TIMER_FADE_START = 4002
    }
}
