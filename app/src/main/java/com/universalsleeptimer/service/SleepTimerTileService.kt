package com.universalsleeptimer.service

import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.drawable.Icon
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.universalsleeptimer.MainActivity
import com.universalsleeptimer.R
import com.universalsleeptimer.SleepTimerApplication
import com.universalsleeptimer.domain.logic.TimerCalculator
import com.universalsleeptimer.system.StartTimerResult
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import java.text.DateFormat
import java.util.Date

/**
 * Android Quick Settings Tile (Control Center style) allowing users to toggle a quick sleep timer
 * directly from the system shade without opening the app.
 */
class SleepTimerTileService : TileService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    override fun onStartListening() {
        super.onStartListening()
        refreshTileState()
    }

    override fun onClick() {
        super.onClick()
        val app = applicationContext as? SleepTimerApplication ?: return

        serviceScope.launch {
            val current = app.repository.getTimerStateSnapshot()
            val settings = app.repository.getAppSettingsSnapshot()

            if (current.isActive) {
                app.timerCoordinator.cancelActiveTimer()
                refreshTileState()
                return@launch
            }

            val sessions = app.mediaSessionController.getEligibleMediaSessions(settings.allowOtherMediaApps)
            val targetSession = TimerCalculator.selectTargetSession(
                allSessions = sessions,
                allowOtherMediaApps = settings.allowOtherMediaApps
            )

            if (targetSession == null) {
                openAppFromTile()
                return@launch
            }

            val durationMillis = settings.quickTileDurationMinutes * 60_000L
            when (app.timerCoordinator.startCountdownTimer(durationMillis, targetSession)) {
                is StartTimerResult.Started -> refreshTileState()
                is StartTimerResult.Error -> openAppFromTile()
            }
        }
    }

    private fun refreshTileState() {
        val app = applicationContext as? SleepTimerApplication ?: return
        serviceScope.launch {
            val state = app.repository.getTimerStateSnapshot()
            val settings = app.repository.getAppSettingsSnapshot()
            val tile = qsTile ?: return@launch

            tile.icon = Icon.createWithResource(this@SleepTimerTileService, R.drawable.ic_notification_timer)
            tile.label = "Sleep Timer"

            val remaining = if (state.isActive) {
                TimerCalculator.computeRemainingMillis(state.deadlineEpochMillis, System.currentTimeMillis())
            } else {
                0L
            }

            if (state.isActive && remaining > 0L) {
                val endTime = DateFormat.getTimeInstance(DateFormat.SHORT)
                    .format(Date(state.deadlineEpochMillis))
                tile.state = Tile.STATE_ACTIVE
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    tile.subtitle = "Ends $endTime"
                }
            } else {
                tile.state = Tile.STATE_INACTIVE
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    tile.subtitle = "${settings.quickTileDurationMinutes}m quick start"
                }
            }
            tile.updateTile()
        }
    }

    @Suppress("DEPRECATION")
    private fun openAppFromTile() {
        val intent = Intent(this, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val pendingIntent = PendingIntent.getActivity(
                this,
                REQUEST_TILE_OPEN_APP,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            startActivityAndCollapse(pendingIntent)
        } else {
            startActivityAndCollapse(intent)
        }
    }

    override fun onDestroy() {
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        private const val REQUEST_TILE_OPEN_APP = 5001

        fun requestTileUpdate(context: Context) {
            try {
                requestListeningState(
                    context.applicationContext,
                    ComponentName(context.applicationContext, SleepTimerTileService::class.java)
                )
            } catch (_: Exception) {
            }
        }
    }
}
