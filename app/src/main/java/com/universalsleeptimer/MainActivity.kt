package com.universalsleeptimer

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.universalsleeptimer.system.DndController
import com.universalsleeptimer.system.PermissionHelper
import com.universalsleeptimer.system.ShakeDetector
import com.universalsleeptimer.ui.TimerViewModel
import com.universalsleeptimer.ui.components.CustomTimeDialog
import com.universalsleeptimer.ui.components.TimerBottomSheet
import com.universalsleeptimer.ui.screens.HomeScreen
import com.universalsleeptimer.ui.screens.SettingsScreen
import com.universalsleeptimer.ui.theme.UniversalMusicSleepTimerTheme

class MainActivity : ComponentActivity() {

    private val viewModel: TimerViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            UniversalMusicSleepTimerTheme {
                val uiState by viewModel.uiState.collectAsStateWithLifecycle()
                val context = LocalContext.current
                val lifecycleOwner = LocalLifecycleOwner.current
                val hapticFeedback = LocalHapticFeedback.current
                var isForegroundResumed by remember { mutableStateOf(false) }

                val shakeDetector = remember(context) {
                    ShakeDetector(context) {
                        hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
                        viewModel.addFiveMinutesFromShake()
                    }
                }

                // Re-verify permissions and active media sessions whenever user returns from Settings or another app
                DisposableEffect(lifecycleOwner) {
                    val observer = LifecycleEventObserver { _, event ->
                        when (event) {
                            Lifecycle.Event.ON_RESUME -> {
                                isForegroundResumed = true
                                viewModel.refreshEnvironmentAndSessions()
                            }
                            Lifecycle.Event.ON_PAUSE -> {
                                isForegroundResumed = false
                                shakeDetector.stop()
                            }
                            else -> Unit
                        }
                    }
                    lifecycleOwner.lifecycle.addObserver(observer)
                    onDispose {
                        shakeDetector.stop()
                        lifecycleOwner.lifecycle.removeObserver(observer)
                    }
                }

                LaunchedEffect(
                    isForegroundResumed,
                    uiState.isTimerRunning,
                    uiState.settings.shakeToExtendEnabled
                ) {
                    if (isForegroundResumed && uiState.isTimerRunning && uiState.settings.shakeToExtendEnabled) {
                        shakeDetector.start()
                    } else {
                        shakeDetector.stop()
                    }
                }

                val notificationPermissionLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.RequestPermission()
                ) { _ ->
                    viewModel.refreshEnvironmentAndSessions()
                }

                if (uiState.isSettingsScreenOpen) {
                    BackHandler {
                        viewModel.closeSettingsScreen()
                    }
                    SettingsScreen(
                        settings = uiState.settings,
                        isVolumeFixed = uiState.isVolumeFixed,
                        isDndPolicyAccessGranted = uiState.isDndPolicyAccessGranted,
                        installedPlayers = uiState.permissions.installedSupportedPlayers,
                        onVolumeFadeToggled = viewModel::setVolumeFadeEnabled,
                        onFadeDurationSelected = viewModel::setVolumeFadeDurationSeconds,
                        onAllowOtherMediaAppsToggled = viewModel::setAllowOtherMediaApps,
                        onDndOnExpireToggled = viewModel::setEnableDndOnExpire,
                        onOpenDndPolicySettings = {
                            runCatching {
                                context.startActivity(DndController.createDndPolicySettingsIntent())
                            }.onFailure {
                                context.startActivity(
                                    PermissionHelper.createAppDetailsSettingsIntent(context)
                                )
                            }
                        },
                        onShakeToExtendToggled = viewModel::setShakeToExtendEnabled,
                        onQuickTileDurationSelected = viewModel::setQuickTileDurationMinutes,
                        onBack = viewModel::closeSettingsScreen
                    )
                } else {
                    HomeScreen(
                        uiState = uiState,
                        onOpenSleepTimerSheet = viewModel::openSleepTimerBottomSheet,
                        onQuickStartPreset = viewModel::onPresetSelected,
                        onOpenSettings = viewModel::openSettingsScreen,
                        onSelectPlayerPackage = viewModel::selectMediaPlayerPackage,
                        onRefreshSessions = viewModel::refreshEnvironmentAndSessions,
                        onAddFiveMinutes = viewModel::addFiveMinutes,
                        onCancelTimer = viewModel::cancelTimer,
                        onOpenNotificationAccessSettings = {
                            runCatching {
                                context.startActivity(
                                    PermissionHelper.createNotificationListenerSettingsIntent(context)
                                )
                            }.onFailure {
                                context.startActivity(
                                    PermissionHelper.createAppDetailsSettingsIntent(context)
                                )
                            }
                        },
                        onOpenExactAlarmSettings = {
                            runCatching {
                                context.startActivity(
                                    PermissionHelper.createExactAlarmSettingsIntent(context)
                                )
                            }.onFailure {
                                context.startActivity(
                                    PermissionHelper.createAppDetailsSettingsIntent(context)
                                )
                            }
                        },
                        onRequestPostNotificationPermission = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                runCatching {
                                    context.startActivity(
                                        PermissionHelper.createAppNotificationSettingsIntent(context)
                                    )
                                }
                            }
                        },
                        onDismissBanner = viewModel::dismissBanner
                    )
                }

                if (uiState.isBottomSheetOpen) {
                    TimerBottomSheet(
                        isTimerRunning = uiState.isTimerRunning,
                        formattedCountdown = uiState.formattedCountdown,
                        targetPlayerName = uiState.persistedTimer.targetAppName,
                        selectedSession = uiState.selectedSession,
                        endOfTrackRemainingMillis = uiState.endOfTrackPreviewMillis,
                        onPresetSelected = viewModel::onPresetSelected,
                        onAddFiveMinutes = viewModel::addFiveMinutes,
                        onCancelTimer = viewModel::cancelTimer,
                        onDismiss = viewModel::closeSleepTimerBottomSheet
                    )
                }

                if (uiState.isCustomTimeDialogOpen) {
                    CustomTimeDialog(
                        onConfirm = viewModel::onCustomTimeConfirmed,
                        onDismiss = viewModel::closeCustomTimeDialog
                    )
                }
            }
        }
    }
}
