package com.universalsleeptimer.service

import android.content.ComponentName
import android.content.Context
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.service.notification.NotificationListenerService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Required by Android so MediaSessionManager.getActiveSessions(ComponentName) can access
 * active third-party media controllers (Spotify, YouTube Music).
 *
 * Privacy & security design:
 * - Does not override onNotificationPosted or onNotificationRemoved, and never accesses
 *   StatusBarNotification objects or notification content.
 * - Observes only MediaSessionManager active session list changes and MediaController
 *   playback/metadata state changes so the UI and End-of-Track observer stay in sync.
 */
class MusicNotificationListenerService : NotificationListenerService() {

    private var mediaSessionManager: MediaSessionManager? = null
    private val registeredControllers = mutableListOf<MediaController>()

    private val controllerCallback = object : MediaController.Callback() {
        override fun onPlaybackStateChanged(state: PlaybackState?) {
            notifySessionsUpdated()
        }

        override fun onMetadataChanged(metadata: MediaMetadata?) {
            notifySessionsUpdated()
        }

        override fun onSessionDestroyed() {
            notifySessionsUpdated()
        }
    }

    private val activeSessionsListener =
        MediaSessionManager.OnActiveSessionsChangedListener { controllers ->
            updateControllerCallbacks(controllers.orEmpty())
            notifySessionsUpdated()
        }

    override fun onCreate() {
        super.onCreate()
        mediaSessionManager = getSystemService(Context.MEDIA_SESSION_SERVICE) as? MediaSessionManager
    }

    override fun onListenerConnected() {
        super.onListenerConnected()
        _isConnected.value = true
        registerSessionObserver()
        notifySessionsUpdated()
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
        _isConnected.value = false
        unregisterSessionObserver()
        notifySessionsUpdated()
    }

    override fun onDestroy() {
        unregisterSessionObserver()
        _isConnected.value = false
        super.onDestroy()
    }

    private fun registerSessionObserver() {
        try {
            val component = ComponentName(this, MusicNotificationListenerService::class.java)
            val manager = mediaSessionManager ?: return
            manager.addOnActiveSessionsChangedListener(activeSessionsListener, component)
            updateControllerCallbacks(manager.getActiveSessions(component))
        } catch (_: SecurityException) {
            // Permission not yet enabled
        } catch (_: Exception) {
        }
    }

    private fun unregisterSessionObserver() {
        clearControllerCallbacks()
        try {
            mediaSessionManager?.removeOnActiveSessionsChangedListener(activeSessionsListener)
        } catch (_: Exception) {
        }
    }

    private fun updateControllerCallbacks(controllers: List<MediaController>) {
        clearControllerCallbacks()
        controllers.forEach { controller ->
            try {
                controller.registerCallback(controllerCallback)
                registeredControllers.add(controller)
            } catch (_: Exception) {
            }
        }
    }

    private fun clearControllerCallbacks() {
        registeredControllers.forEach { controller ->
            try {
                controller.unregisterCallback(controllerCallback)
            } catch (_: Exception) {
            }
        }
        registeredControllers.clear()
    }

    companion object {
        private val _isConnected = MutableStateFlow(false)
        val isConnected: StateFlow<Boolean> = _isConnected.asStateFlow()

        private val _sessionChangeTick = MutableStateFlow(0L)
        val sessionChangeTick: StateFlow<Long> = _sessionChangeTick.asStateFlow()

        fun notifySessionsUpdated() {
            _sessionChangeTick.value = System.currentTimeMillis()
        }
    }
}
