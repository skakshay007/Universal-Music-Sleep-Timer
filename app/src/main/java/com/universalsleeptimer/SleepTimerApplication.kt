package com.universalsleeptimer

import android.app.Application
import com.universalsleeptimer.data.SleepTimerRepository
import com.universalsleeptimer.media.MediaSessionController
import com.universalsleeptimer.system.AlarmScheduler
import com.universalsleeptimer.system.DndController
import com.universalsleeptimer.system.NotificationHelper
import com.universalsleeptimer.system.TimerCoordinator
import com.universalsleeptimer.system.VolumeFadeController

class SleepTimerApplication : Application() {

    val repository: SleepTimerRepository by lazy {
        SleepTimerRepository(applicationContext)
    }

    val mediaSessionController: MediaSessionController by lazy {
        MediaSessionController(applicationContext)
    }

    val alarmScheduler: AlarmScheduler by lazy {
        AlarmScheduler(applicationContext)
    }

    val notificationHelper: NotificationHelper by lazy {
        NotificationHelper(applicationContext)
    }

    val volumeFadeController: VolumeFadeController by lazy {
        VolumeFadeController(applicationContext, repository)
    }

    val dndController: DndController by lazy {
        DndController(applicationContext)
    }

    val timerCoordinator: TimerCoordinator by lazy {
        TimerCoordinator(
            context = applicationContext,
            repository = repository,
            mediaSessionController = mediaSessionController,
            alarmScheduler = alarmScheduler,
            notificationHelper = notificationHelper,
            volumeFadeController = volumeFadeController,
            dndController = dndController
        )
    }
}
