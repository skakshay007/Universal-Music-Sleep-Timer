package com.universalsleeptimer.system

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.universalsleeptimer.MainActivity
import com.universalsleeptimer.R
import com.universalsleeptimer.domain.model.PersistedTimerState
import com.universalsleeptimer.domain.model.TimerMode
import com.universalsleeptimer.receiver.TimerCompletionReceiver
import java.text.DateFormat
import java.util.Date

/**
 * Manages efficient ongoing and completion notifications for Universal Music Sleep Timer.
 *
 * Efficiency design:
 * Uses NotificationCompat.Builder.setUsesChronometer(true).setChronometerCountDown(true)
 * with the deadline timestamp so Android SystemUI renders the live countdown without requiring
 * the app to wake up and repost the notification every second.
 */
class NotificationHelper(
    private val context: Context
) {

    init {
        ensureChannelsCreated()
    }

    fun ensureChannelsCreated() {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return

        val activeChannel = NotificationChannel(
            CHANNEL_ACTIVE_TIMER,
            context.getString(R.string.notification_channel_active_name),
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = context.getString(R.string.notification_channel_active_desc)
            setShowBadge(false)
        }

        val completionChannel = NotificationChannel(
            CHANNEL_COMPLETION_TIMER,
            context.getString(R.string.notification_channel_complete_name),
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = context.getString(R.string.notification_channel_complete_desc)
            enableVibration(false)
            setSound(null, null)
        }

        manager.createNotificationChannel(activeChannel)
        manager.createNotificationChannel(completionChannel)
    }

    /**
     * Posts or updates the ongoing sleep timer notification.
     * Safe no-op if POST_NOTIFICATIONS is denied on Android 13+.
     */
    fun showActiveTimerNotification(state: PersistedTimerState) {
        if (!state.isActive) {
            cancelActiveTimerNotification()
            return
        }
        if (!PermissionHelper.isPostNotificationsGranted(context)) {
            return
        }

        ensureChannelsCreated()

        val formattedEndTime = DateFormat.getTimeInstance(DateFormat.SHORT)
            .format(Date(state.deadlineEpochMillis))
        val targetName = state.targetAppName.ifBlank { "Selected music player" }
        val modeSuffix = if (state.mode == TimerMode.END_OF_TRACK) " • End of track" else ""
        val exactSuffix = if (!state.isExactAlarmScheduled) " (Inexact alarm)" else ""

        val contentTitle = "Universal Music Sleep Timer • $targetName"
        val contentText = "Pauses $targetName at $formattedEndTime$modeSuffix$exactSuffix"

        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openAppPendingIntent = PendingIntent.getActivity(
            context,
            REQUEST_OPEN_APP,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val addFiveIntent = Intent(context, TimerCompletionReceiver::class.java).apply {
            action = TimerCompletionReceiver.ACTION_ADD_FIVE_MINUTES
            putExtra(TimerCompletionReceiver.EXTRA_TIMER_ID, state.timerId)
        }
        val addFivePendingIntent = PendingIntent.getBroadcast(
            context,
            REQUEST_ADD_FIVE_MINS,
            addFiveIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val cancelIntent = Intent(context, TimerCompletionReceiver::class.java).apply {
            action = TimerCompletionReceiver.ACTION_CANCEL_TIMER
            putExtra(TimerCompletionReceiver.EXTRA_TIMER_ID, state.timerId)
        }
        val cancelPendingIntent = PendingIntent.getBroadcast(
            context,
            REQUEST_CANCEL_TIMER,
            cancelIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ACTIVE_TIMER)
            .setSmallIcon(R.drawable.ic_notification_timer)
            .setContentTitle(contentTitle)
            .setContentText(contentText)
            .setSubText(targetName)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setWhen(state.deadlineEpochMillis)
            .setShowWhen(true)
            .setUsesChronometer(true)
            .setChronometerCountDown(true)
            .setContentIntent(openAppPendingIntent)
            .addAction(
                0,
                "Add +5 Mins",
                addFivePendingIntent
            )
            .addAction(
                0,
                "Cancel Timer",
                cancelPendingIntent
            )
            .build()

        try {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID_ACTIVE_TIMER, notification)
        } catch (_: SecurityException) {
            // Notification permission not granted
        }
    }

    fun cancelActiveTimerNotification() {
        try {
            NotificationManagerCompat.from(context).cancel(NOTIFICATION_ID_ACTIVE_TIMER)
        } catch (_: Exception) {
        }
    }

    /**
     * Removes the ongoing timer notification and posts a completion status notification
     * reporting whether playback was paused or could not be controlled.
     */
    fun showCompletionNotification(
        title: String,
        message: String
    ) {
        cancelActiveTimerNotification()
        if (!PermissionHelper.isPostNotificationsGranted(context)) {
            return
        }

        ensureChannelsCreated()

        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openAppPendingIntent = PendingIntent.getActivity(
            context,
            REQUEST_OPEN_APP,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_COMPLETION_TIMER)
            .setSmallIcon(R.drawable.ic_notification_timer)
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setAutoCancel(true)
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setContentIntent(openAppPendingIntent)
            .build()

        try {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID_COMPLETION, notification)
        } catch (_: SecurityException) {
        }
    }

    fun cancelCompletionNotification() {
        try {
            NotificationManagerCompat.from(context).cancel(NOTIFICATION_ID_COMPLETION)
        } catch (_: Exception) {
        }
    }

    companion object {
        const val CHANNEL_ACTIVE_TIMER = "channel_active_sleep_timer"
        const val CHANNEL_COMPLETION_TIMER = "channel_sleep_timer_completion"

        const val NOTIFICATION_ID_ACTIVE_TIMER = 2001
        const val NOTIFICATION_ID_COMPLETION = 2002

        private const val REQUEST_OPEN_APP = 3001
        private const val REQUEST_ADD_FIVE_MINS = 3002
        private const val REQUEST_CANCEL_TIMER = 3003
    }
}
