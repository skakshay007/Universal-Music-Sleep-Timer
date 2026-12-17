package com.universalsleeptimer.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.universalsleeptimer.SleepTimerApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Restores active future alarms or safely expires past timers when the device finishes booting
 * or when the application package is updated.
 */
class BootCompletedReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        if (action != Intent.ACTION_BOOT_COMPLETED && action != Intent.ACTION_MY_PACKAGE_REPLACED) {
            return
        }

        val app = context.applicationContext as? SleepTimerApplication ?: return
        val pendingResult = goAsync()

        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                app.timerCoordinator.handleDeviceBootCompleted()
            } finally {
                pendingResult.finish()
            }
        }
    }
}
