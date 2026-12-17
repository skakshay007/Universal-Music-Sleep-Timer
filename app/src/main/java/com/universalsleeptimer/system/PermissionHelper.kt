package com.universalsleeptimer.system

import android.Manifest
import android.app.AlarmManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.universalsleeptimer.domain.model.SupportedMediaPlayer
import com.universalsleeptimer.service.MusicNotificationListenerService

data class PermissionStatusSnapshot(
    val isNotificationListenerEnabled: Boolean = false,
    val canScheduleExactAlarms: Boolean = true,
    val isPostNotificationsGranted: Boolean = true,
    val installedSupportedPlayers: List<SupportedMediaPlayer> = emptyList()
)

object PermissionHelper {

    fun inspectPermissions(context: Context): PermissionStatusSnapshot {
        return PermissionStatusSnapshot(
            isNotificationListenerEnabled = isNotificationListenerEnabled(context),
            canScheduleExactAlarms = canScheduleExactAlarms(context),
            isPostNotificationsGranted = isPostNotificationsGranted(context),
            installedSupportedPlayers = getInstalledSupportedPlayers(context)
        )
    }

    /**
     * Checks whether MusicNotificationListenerService is enabled in Android's Notification Access settings.
     */
    fun isNotificationListenerEnabled(context: Context): Boolean {
        val packageName = context.packageName
        val enabledPackages = NotificationManagerCompat.getEnabledListenerPackages(context)
        if (enabledPackages.contains(packageName)) {
            return true
        }
        val flat = Settings.Secure.getString(
            context.contentResolver,
            "enabled_notification_listeners"
        ) ?: return false
        val expectedComponent = ComponentName(context, MusicNotificationListenerService::class.java)
        return flat.split(":").any { componentStr ->
            ComponentName.unflattenFromString(componentStr) == expectedComponent
        }
    }

    /**
     * Checks whether AlarmManager allows exact alarm scheduling (API 31+).
     */
    fun canScheduleExactAlarms(context: Context): Boolean {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager
            ?: return false
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }
    }

    /**
     * Checks whether POST_NOTIFICATIONS is granted on Android 13+ (API 33+) and system notifications are enabled.
     */
    fun isPostNotificationsGranted(context: Context): Boolean {
        val runtimeGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
        return runtimeGranted && NotificationManagerCompat.from(context).areNotificationsEnabled()
    }

    /**
     * Returns which officially supported music players (Spotify, YouTube Music) are installed on the device.
     */
    fun getInstalledSupportedPlayers(context: Context): List<SupportedMediaPlayer> {
        val pm = context.packageManager
        return SupportedMediaPlayer.entries.filter { player ->
            isPackageInstalled(pm, player.packageName)
        }
    }

    fun isPackageInstalled(packageManager: PackageManager, packageName: String): Boolean {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                packageManager.getPackageInfo(packageName, PackageManager.PackageInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                packageManager.getPackageInfo(packageName, 0)
            }
            true
        } catch (_: PackageManager.NameNotFoundException) {
            false
        } catch (_: Exception) {
            false
        }
    }

    fun resolveAppLabel(context: Context, packageName: String): String {
        SupportedMediaPlayer.fromPackage(packageName)?.let { return it.displayName }
        return try {
            val pm = context.packageManager
            val appInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getApplicationInfo(packageName, PackageManager.ApplicationInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                pm.getApplicationInfo(packageName, 0)
            }
            pm.getApplicationLabel(appInfo).toString()
        } catch (_: Exception) {
            SupportedMediaPlayer.resolveDisplayName(packageName)
        }
    }

    @Suppress("UNUSED_PARAMETER")
    fun createNotificationListenerSettingsIntent(context: Context): Intent {
        return Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    fun createExactAlarmSettingsIntent(context: Context): Intent {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                data = Uri.parse("package:${context.packageName}")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        } else {
            createAppDetailsSettingsIntent(context)
        }
    }

    fun createAppNotificationSettingsIntent(context: Context): Intent {
        return Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
            putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    fun createAppDetailsSettingsIntent(context: Context): Intent {
        return Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.parse("package:${context.packageName}")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }
}
