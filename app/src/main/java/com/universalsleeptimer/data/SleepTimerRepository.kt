package com.universalsleeptimer.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.universalsleeptimer.domain.model.AppSettings
import com.universalsleeptimer.domain.model.PauseResult
import com.universalsleeptimer.domain.model.PersistedTimerState
import com.universalsleeptimer.domain.model.TimerMode
import com.universalsleeptimer.domain.model.TimerStatus
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.sleepTimerDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "universal_sleep_timer_prefs"
)

interface TimerStateStore {
    val timerStateFlow: Flow<PersistedTimerState>
    val appSettingsFlow: Flow<AppSettings>
    suspend fun getTimerStateSnapshot(): PersistedTimerState
    suspend fun getAppSettingsSnapshot(): AppSettings
    suspend fun saveTimerState(state: PersistedTimerState)
    suspend fun updateTimerState(transform: (PersistedTimerState) -> PersistedTimerState): PersistedTimerState
    suspend fun updateAppSettings(transform: (AppSettings) -> AppSettings): AppSettings
}

class SleepTimerRepository(
    private val context: Context
) : TimerStateStore {

    private object Keys {
        val TIMER_ID = longPreferencesKey("timer_id")
        val STATUS = stringPreferencesKey("status")
        val MODE = stringPreferencesKey("mode")
        val START_TIMESTAMP = longPreferencesKey("start_timestamp_millis")
        val DEADLINE_EPOCH = longPreferencesKey("deadline_epoch_millis")
        val SELECTED_DURATION = longPreferencesKey("selected_duration_millis")
        val TARGET_PACKAGE = stringPreferencesKey("target_package")
        val TARGET_APP_NAME = stringPreferencesKey("target_app_name")
        val TARGET_TRACK_TITLE = stringPreferencesKey("target_track_title")
        val IS_EXACT_ALARM = booleanPreferencesKey("is_exact_alarm_scheduled")
        val FADE_ENABLED_SNAPSHOT = booleanPreferencesKey("fade_enabled_snapshot")
        val FADE_DURATION_SNAPSHOT = intPreferencesKey("fade_duration_seconds_snapshot")
        val IS_FADING = booleanPreferencesKey("is_fading")
        val PRE_FADE_VOLUME = intPreferencesKey("pre_fade_volume")
        val LAST_FADE_SET_VOLUME = intPreferencesKey("last_fade_set_volume")
        val LAST_PAUSE_RESULT = stringPreferencesKey("last_pause_result")
        val LAST_COMPLETION_MESSAGE = stringPreferencesKey("last_completion_message")
        val COMPLETED_AT_MILLIS = longPreferencesKey("completed_at_millis")

        // App settings
        val SETTING_FADE_ENABLED = booleanPreferencesKey("setting_volume_fade_enabled")
        val SETTING_FADE_DURATION_SEC = intPreferencesKey("setting_volume_fade_duration_sec")
        val SETTING_ALLOW_OTHER_APPS = booleanPreferencesKey("setting_allow_other_media_apps")
        val SETTING_DND_ON_EXPIRE = booleanPreferencesKey("setting_dnd_on_expire")
        val SETTING_SHAKE_TO_EXTEND = booleanPreferencesKey("setting_shake_to_extend")
        val SETTING_QUICK_TILE_DURATION_MIN = intPreferencesKey("setting_quick_tile_duration_min")
    }

    override val timerStateFlow: Flow<PersistedTimerState> =
        context.sleepTimerDataStore.data
            .catch { exception ->
                if (exception is IOException) emit(emptyPreferences()) else throw exception
            }
            .map { prefs -> mapPreferencesToTimerState(prefs) }

    override val appSettingsFlow: Flow<AppSettings> =
        context.sleepTimerDataStore.data
            .catch { exception ->
                if (exception is IOException) emit(emptyPreferences()) else throw exception
            }
            .map { prefs -> mapPreferencesToAppSettings(prefs) }

    override suspend fun getTimerStateSnapshot(): PersistedTimerState {
        return timerStateFlow.first()
    }

    override suspend fun getAppSettingsSnapshot(): AppSettings {
        return appSettingsFlow.first()
    }

    override suspend fun saveTimerState(state: PersistedTimerState) {
        context.sleepTimerDataStore.edit { prefs ->
            writeTimerStateToPreferences(prefs, state)
        }
    }

    override suspend fun updateTimerState(
        transform: (PersistedTimerState) -> PersistedTimerState
    ): PersistedTimerState {
        var updatedState = PersistedTimerState()
        context.sleepTimerDataStore.edit { prefs ->
            val current = mapPreferencesToTimerState(prefs)
            updatedState = transform(current)
            writeTimerStateToPreferences(prefs, updatedState)
        }
        return updatedState
    }

    override suspend fun updateAppSettings(
        transform: (AppSettings) -> AppSettings
    ): AppSettings {
        var updatedSettings = AppSettings()
        context.sleepTimerDataStore.edit { prefs ->
            val current = mapPreferencesToAppSettings(prefs)
            updatedSettings = transform(current)
            prefs[Keys.SETTING_FADE_ENABLED] = updatedSettings.volumeFadeEnabled
            prefs[Keys.SETTING_FADE_DURATION_SEC] = updatedSettings.volumeFadeDurationSeconds
            prefs[Keys.SETTING_ALLOW_OTHER_APPS] = updatedSettings.allowOtherMediaApps
            prefs[Keys.SETTING_DND_ON_EXPIRE] = updatedSettings.enableDndOnExpire
            prefs[Keys.SETTING_SHAKE_TO_EXTEND] = updatedSettings.shakeToExtendEnabled
            prefs[Keys.SETTING_QUICK_TILE_DURATION_MIN] = updatedSettings.quickTileDurationMinutes
        }
        return updatedSettings
    }

    private fun mapPreferencesToTimerState(prefs: Preferences): PersistedTimerState {
        val statusStr = prefs[Keys.STATUS] ?: TimerStatus.IDLE.name
        val modeStr = prefs[Keys.MODE] ?: TimerMode.COUNTDOWN.name
        val pauseResultStr = prefs[Keys.LAST_PAUSE_RESULT] ?: PauseResult.NONE.name

        val status = runCatching { TimerStatus.valueOf(statusStr) }.getOrDefault(TimerStatus.IDLE)
        val mode = runCatching { TimerMode.valueOf(modeStr) }.getOrDefault(TimerMode.COUNTDOWN)
        val pauseResult = runCatching { PauseResult.valueOf(pauseResultStr) }.getOrDefault(PauseResult.NONE)

        return PersistedTimerState(
            timerId = prefs[Keys.TIMER_ID] ?: 0L,
            status = status,
            mode = mode,
            startTimestampMillis = prefs[Keys.START_TIMESTAMP] ?: 0L,
            deadlineEpochMillis = prefs[Keys.DEADLINE_EPOCH] ?: 0L,
            selectedDurationMillis = prefs[Keys.SELECTED_DURATION] ?: 0L,
            targetPackage = prefs[Keys.TARGET_PACKAGE] ?: "",
            targetAppName = prefs[Keys.TARGET_APP_NAME] ?: "",
            targetTrackTitle = "",
            isExactAlarmScheduled = prefs[Keys.IS_EXACT_ALARM] ?: true,
            fadeEnabledSnapshot = prefs[Keys.FADE_ENABLED_SNAPSHOT] ?: false,
            fadeDurationSecondsSnapshot = prefs[Keys.FADE_DURATION_SNAPSHOT]
                ?: AppSettings.DEFAULT_FADE_DURATION_SECONDS,
            isFading = prefs[Keys.IS_FADING] ?: false,
            preFadeVolume = prefs[Keys.PRE_FADE_VOLUME] ?: -1,
            lastFadeSetVolume = prefs[Keys.LAST_FADE_SET_VOLUME] ?: -1,
            lastPauseResult = pauseResult,
            lastCompletionMessage = prefs[Keys.LAST_COMPLETION_MESSAGE] ?: "",
            completedAtMillis = prefs[Keys.COMPLETED_AT_MILLIS] ?: 0L
        )
    }

    private fun writeTimerStateToPreferences(
        prefs: androidx.datastore.preferences.core.MutablePreferences,
        state: PersistedTimerState
    ) {
        prefs[Keys.TIMER_ID] = state.timerId
        prefs[Keys.STATUS] = state.status.name
        prefs[Keys.MODE] = state.mode.name
        prefs[Keys.START_TIMESTAMP] = state.startTimestampMillis
        prefs[Keys.DEADLINE_EPOCH] = state.deadlineEpochMillis
        prefs[Keys.SELECTED_DURATION] = state.selectedDurationMillis
        prefs[Keys.TARGET_PACKAGE] = state.targetPackage
        prefs[Keys.TARGET_APP_NAME] = state.targetAppName
        // Do not persist track/artist titles to disk (data minimization)
        prefs.remove(Keys.TARGET_TRACK_TITLE)
        prefs[Keys.IS_EXACT_ALARM] = state.isExactAlarmScheduled
        prefs[Keys.FADE_ENABLED_SNAPSHOT] = state.fadeEnabledSnapshot
        prefs[Keys.FADE_DURATION_SNAPSHOT] = state.fadeDurationSecondsSnapshot
        prefs[Keys.IS_FADING] = state.isFading
        prefs[Keys.PRE_FADE_VOLUME] = state.preFadeVolume
        prefs[Keys.LAST_FADE_SET_VOLUME] = state.lastFadeSetVolume
        prefs[Keys.LAST_PAUSE_RESULT] = state.lastPauseResult.name
        prefs[Keys.LAST_COMPLETION_MESSAGE] = state.lastCompletionMessage
        prefs[Keys.COMPLETED_AT_MILLIS] = state.completedAtMillis
    }

    private fun mapPreferencesToAppSettings(prefs: Preferences): AppSettings {
        return AppSettings(
            volumeFadeEnabled = prefs[Keys.SETTING_FADE_ENABLED] ?: false,
            volumeFadeDurationSeconds = prefs[Keys.SETTING_FADE_DURATION_SEC]
                ?: AppSettings.DEFAULT_FADE_DURATION_SECONDS,
            allowOtherMediaApps = prefs[Keys.SETTING_ALLOW_OTHER_APPS] ?: false,
            enableDndOnExpire = prefs[Keys.SETTING_DND_ON_EXPIRE] ?: false,
            shakeToExtendEnabled = prefs[Keys.SETTING_SHAKE_TO_EXTEND] ?: false,
            quickTileDurationMinutes = prefs[Keys.SETTING_QUICK_TILE_DURATION_MIN]
                ?: AppSettings.DEFAULT_QUICK_TILE_DURATION_MINUTES
        )
    }
}
