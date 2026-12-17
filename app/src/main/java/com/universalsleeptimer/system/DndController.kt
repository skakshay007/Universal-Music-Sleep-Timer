package com.universalsleeptimer.system

import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.provider.Settings

/**
 * Safely enables Do Not Disturb (Priority / Alarms-only interruption filter)
 * when a sleep timer completes, if enabled by the user and policy access is granted.
 */
class DndController(
    private val context: Context
) {
    private val notificationManager: NotificationManager? by lazy {
        context.applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
    }

    fun isNotificationPolicyAccessGranted(): Boolean {
        return notificationManager?.isNotificationPolicyAccessGranted ?: false
    }

    /**
     * Switches device interruption filter to Priority Only (alarms & priority calls allowed)
     * so morning alarms still work while notifications stay silent overnight.
     */
    fun enablePriorityDndIfPermitted(): Boolean {
        val manager = notificationManager ?: return false
        if (!manager.isNotificationPolicyAccessGranted) return false
        return try {
            manager.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_PRIORITY)
            true
        } catch (_: SecurityException) {
            false
        } catch (_: Exception) {
            false
        }
    }

    companion object {
        fun createDndPolicySettingsIntent(): Intent {
            return Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }
    }
}
