package com.universalsleeptimer.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Headphones
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.Vibration
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.universalsleeptimer.domain.model.DetectedMediaSession
import com.universalsleeptimer.domain.model.PauseResult
import com.universalsleeptimer.domain.model.PersistedTimerState
import com.universalsleeptimer.domain.model.TimerMode
import com.universalsleeptimer.domain.model.TimerPreset
import com.universalsleeptimer.domain.model.TimerStatus
import com.universalsleeptimer.system.PermissionStatusSnapshot
import com.universalsleeptimer.ui.TimerUiState
import com.universalsleeptimer.ui.components.IosEaseOut
import com.universalsleeptimer.ui.components.LiquidGlassBackground
import com.universalsleeptimer.ui.components.LiquidGlassCard
import com.universalsleeptimer.ui.components.LiquidGlassCircleButton
import com.universalsleeptimer.ui.components.iosPressScale
import com.universalsleeptimer.ui.theme.AuroraCyan
import com.universalsleeptimer.ui.theme.AuroraIndigo
import com.universalsleeptimer.ui.theme.AuroraViolet
import com.universalsleeptimer.ui.theme.GlassBorderMid
import com.universalsleeptimer.ui.theme.GlassBorderTop
import com.universalsleeptimer.ui.theme.IosCyan
import com.universalsleeptimer.ui.theme.IosIndigo
import com.universalsleeptimer.ui.theme.IosPurple
import com.universalsleeptimer.ui.theme.StatusErrorRed
import com.universalsleeptimer.ui.theme.StatusSuccessGreen
import com.universalsleeptimer.ui.theme.StatusWarningAmber
import com.universalsleeptimer.ui.theme.TextMutedGrey
import com.universalsleeptimer.ui.theme.TextPrimaryWhite
import com.universalsleeptimer.ui.theme.TextSecondaryGrey
import java.text.DateFormat
import java.util.Date

@Composable
fun HomeScreen(
    uiState: TimerUiState,
    onOpenSleepTimerSheet: () -> Unit,
    onQuickStartPreset: (TimerPreset) -> Unit,
    onOpenSettings: () -> Unit,
    onSelectPlayerPackage: (String) -> Unit,
    onRefreshSessions: () -> Unit,
    onAddFiveMinutes: () -> Unit,
    onCancelTimer: () -> Unit,
    onOpenNotificationAccessSettings: () -> Unit,
    onOpenExactAlarmSettings: () -> Unit,
    onRequestPostNotificationPermission: () -> Unit,
    onDismissBanner: () -> Unit
) {
    LiquidGlassBackground(isTimerActive = uiState.isTimerRunning) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            HomeTopBar(
                isTimerRunning = uiState.isTimerRunning,
                onStopwatchClick = onOpenSleepTimerSheet,
                onSettingsClick = onOpenSettings
            )

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 10.dp)
            ) {
                AnimatedVisibility(
                    visible = !uiState.bannerMessage.isNullOrBlank(),
                    enter = fadeIn(animationSpec = tween(durationMillis = 180, easing = IosEaseOut)) +
                        scaleIn(
                            initialScale = 0.95f,
                            animationSpec = tween(durationMillis = 180, easing = IosEaseOut)
                        ),
                    exit = fadeOut(animationSpec = tween(durationMillis = 130, easing = FastOutLinearInEasing)) +
                        scaleOut(
                            targetScale = 0.97f,
                            animationSpec = tween(durationMillis = 130, easing = FastOutLinearInEasing)
                        )
                ) {
                    BannerFeedbackCard(
                        message = uiState.bannerMessage.orEmpty(),
                        isError = uiState.isBannerError,
                        onDismiss = onDismissBanner
                    )
                }

                // Dynamic Island-style Glass Status Pill
                TimerStatusPill(
                    timerState = uiState.persistedTimer,
                    isTimerRunning = uiState.isTimerRunning
                )

                Spacer(modifier = Modifier.height(18.dp))

                // Hero iOS Liquid Glass Countdown Sphere
                CircularCountdownDial(
                    isTimerRunning = uiState.isTimerRunning,
                    formattedCountdown = uiState.formattedCountdown,
                    progressFraction = uiState.progressFraction,
                    persistedTimer = uiState.persistedTimer,
                    onDialClick = onOpenSleepTimerSheet
                )

                Spacer(modifier = Modifier.height(18.dp))

                // Active Smart Features Pill Strip (Fade / DND / Shake)
                if (uiState.settings.volumeFadeEnabled ||
                    uiState.settings.enableDndOnExpire ||
                    uiState.settings.shakeToExtendEnabled
                ) {
                    ActiveAutomationsStrip(
                        fadeEnabled = uiState.settings.volumeFadeEnabled && !uiState.isVolumeFixed,
                        fadeSeconds = uiState.settings.volumeFadeDurationSeconds,
                        dndEnabled = uiState.settings.enableDndOnExpire && uiState.isDndPolicyAccessGranted,
                        shakeEnabled = uiState.settings.shakeToExtendEnabled
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                }

                // 1-Tap iOS Control Center Quick-Start Pills when idle
                if (!uiState.isTimerRunning) {
                    QuickPresetsBar(
                        endOfTrackAvailable = uiState.endOfTrackPreviewMillis != null &&
                            uiState.endOfTrackPreviewMillis!! > 0L,
                        onQuickPresetClick = onQuickStartPreset
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                }

                // Primary Liquid Glass Controls
                PrimaryTimerControlsSection(
                    isTimerRunning = uiState.isTimerRunning,
                    onStartTimerClick = onOpenSleepTimerSheet,
                    onAddFiveMinutes = onAddFiveMinutes,
                    onCancelTimer = onCancelTimer
                )

                if (!uiState.isTimerRunning && uiState.persistedTimer.lastCompletionMessage.isNotBlank()) {
                    Spacer(modifier = Modifier.height(16.dp))
                    CompletionReportCard(persistedTimer = uiState.persistedTimer)
                }

                Spacer(modifier = Modifier.height(24.dp))

                // Detected Music-Player Glass Card
                DetectedPlayerSection(
                    isNotificationListenerEnabled = uiState.permissions.isNotificationListenerEnabled,
                    allowOtherMediaApps = uiState.settings.allowOtherMediaApps,
                    eligibleSessions = uiState.eligibleSessions,
                    selectedSession = uiState.selectedSession,
                    onSelectPlayerPackage = onSelectPlayerPackage,
                    onRefreshSessions = onRefreshSessions,
                    onOpenNotificationAccessSettings = onOpenNotificationAccessSettings
                )

                Spacer(modifier = Modifier.height(16.dp))

                // Permission / Setup Status Glass Card
                PermissionStatusSection(
                    permissions = uiState.permissions,
                    onOpenNotificationAccessSettings = onOpenNotificationAccessSettings,
                    onOpenExactAlarmSettings = onOpenExactAlarmSettings,
                    onRequestPostNotificationPermission = onRequestPostNotificationPermission
                )

                Spacer(modifier = Modifier.height(28.dp))
            }
        }
    }
}

@Composable
private fun HomeTopBar(
    isTimerRunning: Boolean,
    onStopwatchClick: () -> Unit,
    onSettingsClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 12.dp)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "Sleep Timer",
                color = TextPrimaryWhite,
                fontSize = 28.sp,
                lineHeight = 32.sp,
                letterSpacing = (-0.7).sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "Universal audio & playback control",
                color = TextSecondaryGrey,
                fontSize = 13.sp,
                lineHeight = 16.sp,
                letterSpacing = 0.sp
            )
        }

        Spacer(modifier = Modifier.width(12.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            LiquidGlassCircleButton(
                onClick = onStopwatchClick,
                isHighlighted = isTimerRunning,
                highlightColor = IosCyan
            ) {
                Icon(
                    imageVector = Icons.Outlined.Timer,
                    contentDescription = "Open Sleep timer",
                    tint = if (isTimerRunning) IosCyan else TextPrimaryWhite,
                    modifier = Modifier.size(20.dp)
                )
            }

            LiquidGlassCircleButton(onClick = onSettingsClick) {
                Icon(
                    imageVector = Icons.Outlined.Settings,
                    contentDescription = "Open Settings",
                    tint = TextPrimaryWhite,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun TimerStatusPill(
    timerState: PersistedTimerState,
    isTimerRunning: Boolean
) {
    val (statusLabel, targetBadgeColor) = when {
        isTimerRunning && timerState.isFading ->
            "Fading Volume • ${timerState.targetAppName}" to IosPurple
        isTimerRunning && timerState.mode == TimerMode.END_OF_TRACK ->
            "End of Track • ${timerState.targetAppName}" to IosCyan
        isTimerRunning ->
            "Active • ${timerState.targetAppName}" to IosCyan
        timerState.status == TimerStatus.COMPLETED && timerState.lastPauseResult.isSuccess ->
            "Completed • Playback Paused" to StatusSuccessGreen
        timerState.status == TimerStatus.COMPLETED ->
            "Completed • Pause Unverified" to StatusWarningAmber
        timerState.status == TimerStatus.CANCELLED ->
            "Cancelled • Standby" to TextSecondaryGrey
        timerState.status == TimerStatus.EXPIRED_AFTER_REBOOT ->
            "Expired During Reboot" to StatusWarningAmber
        else ->
            "Standby • Ready to Sleep" to TextSecondaryGrey
    }

    val badgeColor by animateColorAsState(
        targetValue = targetBadgeColor,
        animationSpec = tween(durationMillis = 220, easing = IosEaseOut),
        label = "status_pill_color"
    )

    Box(
        modifier = Modifier
            .clip(CircleShape)
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        badgeColor.copy(alpha = 0.22f),
                        badgeColor.copy(alpha = 0.10f)
                    )
                )
            )
            .border(
                width = 1.dp,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        badgeColor.copy(alpha = 0.55f),
                        badgeColor.copy(alpha = 0.18f)
                    )
                ),
                shape = CircleShape
            )
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(badgeColor)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = statusLabel,
                color = if (isTimerRunning) TextPrimaryWhite else badgeColor,
                fontSize = 12.sp,
                lineHeight = 16.sp,
                letterSpacing = 0.2.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
private fun CircularCountdownDial(
    isTimerRunning: Boolean,
    formattedCountdown: String,
    progressFraction: Float,
    persistedTimer: PersistedTimerState,
    onDialClick: () -> Unit
) {
    val dialInteraction = remember { MutableInteractionSource() }

    val animatedProgress by animateFloatAsState(
        targetValue = if (isTimerRunning) progressFraction else 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "countdown_arc"
    )

    val countdownTextColor by animateColorAsState(
        targetValue = if (isTimerRunning) TextPrimaryWhite else TextSecondaryGrey,
        animationSpec = tween(durationMillis = 200, easing = IosEaseOut),
        label = "countdown_text_color"
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .iosPressScale(dialInteraction, pressedScale = 0.97f)
            .size(268.dp)
            .clip(CircleShape)
            .background(
                Brush.radialGradient(
                    colors = listOf(
                        if (isTimerRunning) AuroraIndigo.copy(alpha = 0.22f) else Color(0x1CFFFFFF),
                        Color(0x0DFFFFFF),
                        Color(0x08FFFFFF)
                    )
                )
            )
            .border(
                width = 1.2.dp,
                brush = Brush.verticalGradient(
                    colors = if (isTimerRunning) {
                        listOf(IosCyan.copy(alpha = 0.60f), IosIndigo.copy(alpha = 0.22f))
                    } else {
                        listOf(GlassBorderTop, GlassBorderMid)
                    }
                ),
                shape = CircleShape
            )
            .clickable(
                interactionSource = dialInteraction,
                indication = null,
                role = Role.Button,
                onClick = onDialClick
            )
            .padding(18.dp)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokeWidthPx = 11.dp.toPx()

            // Frosted glass track ring
            drawArc(
                color = Color(0x20FFFFFF),
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                style = Stroke(width = strokeWidthPx, cap = StrokeCap.Round)
            )

            // Luminous iOS Liquid Glass gradient arc
            if (isTimerRunning && animatedProgress > 0f) {
                val sweepBrush = Brush.sweepGradient(
                    colors = listOf(
                        AuroraCyan,
                        AuroraIndigo,
                        AuroraViolet,
                        AuroraCyan
                    )
                )
                // Soft outer bloom behind active arc
                drawArc(
                    color = AuroraCyan.copy(alpha = 0.18f),
                    startAngle = -90f,
                    sweepAngle = 360f * animatedProgress,
                    useCenter = false,
                    style = Stroke(width = strokeWidthPx + 8.dp.toPx(), cap = StrokeCap.Round)
                )
                drawArc(
                    brush = sweepBrush,
                    startAngle = -90f,
                    sweepAngle = 360f * animatedProgress,
                    useCenter = false,
                    style = Stroke(width = strokeWidthPx, cap = StrokeCap.Round)
                )
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(horizontal = 20.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.Bedtime,
                contentDescription = null,
                tint = if (isTimerRunning) IosCyan else TextMutedGrey,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = if (isTimerRunning) formattedCountdown else "00:00",
                color = countdownTextColor,
                fontSize = 52.sp,
                lineHeight = 54.sp,
                letterSpacing = (-1.8).sp,
                fontWeight = FontWeight.Light,
                style = TextStyle(fontFeatureSettings = "tnum")
            )
            Spacer(modifier = Modifier.height(8.dp))
            if (isTimerRunning && persistedTimer.deadlineEpochMillis > 0L) {
                val endTimeFormatted = DateFormat.getTimeInstance(DateFormat.SHORT)
                    .format(Date(persistedTimer.deadlineEpochMillis))
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(IosCyan.copy(alpha = 0.16f))
                        .border(0.75.dp, IosCyan.copy(alpha = 0.40f), CircleShape)
                        .padding(horizontal = 12.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "Ends at $endTimeFormatted",
                        color = IosCyan,
                        fontSize = 12.sp,
                        lineHeight = 16.sp,
                        letterSpacing = 0.15.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            } else {
                Text(
                    text = "Tap dial for presets",
                    color = TextMutedGrey,
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    letterSpacing = 0.1.sp,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ActiveAutomationsStrip(
    fadeEnabled: Boolean,
    fadeSeconds: Int,
    dndEnabled: Boolean,
    shakeEnabled: Boolean
) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        if (fadeEnabled) {
            MiniGlassBadge(label = "Fade ${fadeSeconds}s")
        }
        if (dndEnabled) {
            MiniGlassBadge(label = "DND Auto")
        }
        if (shakeEnabled) {
            MiniGlassBadge(label = "Shake +5m", icon = Icons.Outlined.Vibration)
        }
    }
}

@Composable
private fun MiniGlassBadge(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .clip(CircleShape)
            .background(Color(0x18FFFFFF))
            .border(0.75.dp, GlassBorderMid, CircleShape)
            .padding(horizontal = 11.dp, vertical = 5.dp)
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = IosCyan,
                modifier = Modifier.size(13.dp)
            )
            Spacer(modifier = Modifier.width(5.dp))
        }
        Text(
            text = label,
            color = TextSecondaryGrey,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
private fun QuickPresetsBar(
    endOfTrackAvailable: Boolean,
    onQuickPresetClick: (TimerPreset) -> Unit
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        val quickItems = listOf(
            TimerPreset.FIFTEEN_MINUTES to "15m",
            TimerPreset.THIRTY_MINUTES to "30m",
            TimerPreset.FORTY_FIVE_MINUTES to "45m",
            TimerPreset.END_OF_TRACK to "Track End"
        )
        quickItems.forEach { (preset, label) ->
            val isTrackEnd = preset == TimerPreset.END_OF_TRACK
            val enabled = !isTrackEnd || endOfTrackAvailable
            val interaction = remember(preset) { MutableInteractionSource() }

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .iosPressScale(interaction, pressedScale = 0.94f)
                    .weight(1f)
                    .clip(CircleShape)
                    .background(
                        Brush.verticalGradient(
                            colors = if (enabled) {
                                listOf(Color(0x26FFFFFF), Color(0x10FFFFFF))
                            } else {
                                listOf(Color(0x10FFFFFF), Color(0x08FFFFFF))
                            }
                        )
                    )
                    .border(
                        width = 0.9.dp,
                        color = if (enabled) GlassBorderTop.copy(alpha = 0.55f) else GlassBorderMid.copy(alpha = 0.35f),
                        shape = CircleShape
                    )
                    .clickable(
                        enabled = enabled,
                        interactionSource = interaction,
                        indication = null,
                        role = Role.Button,
                        onClick = { onQuickPresetClick(preset) }
                    )
                    .padding(vertical = 10.dp, horizontal = 6.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    if (isTrackEnd) {
                        Icon(
                            imageVector = Icons.Outlined.MusicNote,
                            contentDescription = null,
                            tint = if (enabled) IosCyan else TextMutedGrey,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                    }
                    Text(
                        text = label,
                        color = if (enabled) TextPrimaryWhite else TextMutedGrey,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun PrimaryTimerControlsSection(
    isTimerRunning: Boolean,
    onStartTimerClick: () -> Unit,
    onAddFiveMinutes: () -> Unit,
    onCancelTimer: () -> Unit
) {
    val startInteraction = remember { MutableInteractionSource() }
    val addFiveInteraction = remember { MutableInteractionSource() }
    val cancelInteraction = remember { MutableInteractionSource() }

    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        if (!isTimerRunning) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .iosPressScale(startInteraction, pressedScale = 0.97f)
                    .fillMaxWidth()
                    .height(56.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(AuroraIndigo, IosCyan)
                        )
                    )
                    .border(
                        width = 1.dp,
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.65f),
                                Color.White.copy(alpha = 0.15f)
                            )
                        ),
                        shape = CircleShape
                    )
                    .clickable(
                        interactionSource = startInteraction,
                        indication = null,
                        role = Role.Button,
                        onClick = onStartTimerClick
                    )
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Outlined.Timer,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Start Sleep Timer",
                        color = Color.White,
                        fontSize = 16.sp,
                        letterSpacing = (-0.2).sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        } else {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .iosPressScale(addFiveInteraction, pressedScale = 0.96f)
                        .weight(1f)
                        .height(52.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(AuroraIndigo, IosCyan)
                            )
                        )
                        .border(
                            width = 1.dp,
                            color = Color.White.copy(alpha = 0.45f),
                            shape = CircleShape
                        )
                        .clickable(
                            interactionSource = addFiveInteraction,
                            indication = null,
                            role = Role.Button,
                            onClick = onAddFiveMinutes
                        )
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Outlined.Add,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Add +5 Mins",
                            color = Color.White,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .iosPressScale(cancelInteraction, pressedScale = 0.96f)
                        .weight(1f)
                        .height(52.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    StatusErrorRed.copy(alpha = 0.24f),
                                    StatusErrorRed.copy(alpha = 0.12f)
                                )
                            )
                        )
                        .border(
                            width = 1.dp,
                            color = StatusErrorRed.copy(alpha = 0.50f),
                            shape = CircleShape
                        )
                        .clickable(
                            interactionSource = cancelInteraction,
                            indication = null,
                            role = Role.Button,
                            onClick = onCancelTimer
                        )
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = null,
                            tint = StatusErrorRed,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Cancel",
                            color = StatusErrorRed,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            TextButton(
                onClick = onStartTimerClick,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            ) {
                Text(
                    text = "Change Duration or End of Track",
                    color = IosCyan,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

@Composable
private fun CompletionReportCard(
    persistedTimer: PersistedTimerState
) {
    val isSuccess = persistedTimer.lastPauseResult == PauseResult.PAUSED_VERIFIED ||
        persistedTimer.lastPauseResult == PauseResult.ALREADY_PAUSED
    val isCancel = persistedTimer.status == TimerStatus.CANCELLED
    val borderColor = when {
        isCancel -> null
        isSuccess -> StatusSuccessGreen
        else -> StatusWarningAmber
    }

    LiquidGlassCard(
        cornerRadius = 22.dp,
        borderHighlightColor = borderColor,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(16.dp)
        ) {
            Icon(
                imageVector = when {
                    isCancel -> Icons.Outlined.Timer
                    isSuccess -> Icons.Outlined.CheckCircle
                    else -> Icons.Outlined.WarningAmber
                },
                contentDescription = null,
                tint = when {
                    isCancel -> TextSecondaryGrey
                    isSuccess -> StatusSuccessGreen
                    else -> StatusWarningAmber
                },
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = when {
                        isCancel -> "Last Timer Cancelled"
                        isSuccess -> "Playback Pause Verified"
                        else -> "Timer Completion Report"
                    },
                    color = TextPrimaryWhite,
                    fontSize = 14.sp,
                    lineHeight = 18.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = persistedTimer.lastCompletionMessage,
                    color = TextSecondaryGrey,
                    fontSize = 13.sp,
                    lineHeight = 18.sp
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DetectedPlayerSection(
    isNotificationListenerEnabled: Boolean,
    allowOtherMediaApps: Boolean,
    eligibleSessions: List<DetectedMediaSession>,
    selectedSession: DetectedMediaSession?,
    onSelectPlayerPackage: (String) -> Unit,
    onRefreshSessions: () -> Unit,
    onOpenNotificationAccessSettings: () -> Unit
) {
    LiquidGlassCard(
        cornerRadius = 24.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Outlined.Headphones,
                        contentDescription = null,
                        tint = IosCyan,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Now Playing",
                        color = TextPrimaryWhite,
                        fontSize = 16.sp,
                        letterSpacing = (-0.2).sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                IconButton(
                    onClick = onRefreshSessions,
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Refresh,
                        contentDescription = "Refresh active media sessions",
                        tint = TextSecondaryGrey,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            when {
                !isNotificationListenerEnabled -> {
                    Text(
                        text = "Notification Access is disabled. Android requires this permission to detect and pause active music players.",
                        color = StatusWarningAmber,
                        fontSize = 13.sp,
                        lineHeight = 18.sp
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = onOpenNotificationAccessSettings,
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = IosCyan.copy(alpha = 0.20f),
                            contentColor = IosCyan
                        ),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = "Grant Notification Access",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                selectedSession == null -> {
                    Text(
                        text = "No active music session detected",
                        color = TextPrimaryWhite,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = if (allowOtherMediaApps) {
                            "Start playing any music or media app, then tap Refresh."
                        } else {
                            "Play Spotify, YouTube Music, Apple Music, SoundCloud, or VLC — or allow all media apps in Settings."
                        },
                        color = TextSecondaryGrey,
                        fontSize = 12.sp,
                        lineHeight = 17.sp
                    )
                }

                else -> {
                    LiquidGlassCard(
                        cornerRadius = 18.dp,
                        isNested = true,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = selectedSession.appName,
                                    color = TextPrimaryWhite,
                                    fontSize = 16.sp,
                                    letterSpacing = (-0.2).sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = selectedSession.displayTrackSummary,
                                    color = TextSecondaryGrey,
                                    fontSize = 13.sp,
                                    lineHeight = 18.sp,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Spacer(modifier = Modifier.width(10.dp))

                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(
                                        if (selectedSession.isPlaying) {
                                            StatusSuccessGreen.copy(alpha = 0.20f)
                                        } else {
                                            Color(0x20FFFFFF)
                                        }
                                    )
                                    .padding(horizontal = 12.dp, vertical = 5.dp)
                            ) {
                                Text(
                                    text = selectedSession.playbackStatusLabel,
                                    color = if (selectedSession.isPlaying) StatusSuccessGreen else TextSecondaryGrey,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }

                    if (eligibleSessions.size > 1) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "Multiple active players — choose target:",
                            color = TextSecondaryGrey,
                            fontSize = 12.sp
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            eligibleSessions.forEach { session ->
                                val isSelected = session.packageName == selectedSession.packageName
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(
                                            if (isSelected) IosCyan.copy(alpha = 0.24f) else Color(0x16FFFFFF)
                                        )
                                        .border(
                                            1.dp,
                                            if (isSelected) IosCyan.copy(alpha = 0.65f) else GlassBorderMid,
                                            CircleShape
                                        )
                                        .clickable(role = Role.Button) {
                                            onSelectPlayerPackage(session.packageName)
                                        }
                                        .padding(horizontal = 12.dp, vertical = 7.dp)
                                ) {
                                    Text(
                                        text = "${session.appName} (${session.playbackStatusLabel})",
                                        color = if (isSelected) IosCyan else TextSecondaryGrey,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PermissionStatusSection(
    permissions: PermissionStatusSnapshot,
    onOpenNotificationAccessSettings: () -> Unit,
    onOpenExactAlarmSettings: () -> Unit,
    onRequestPostNotificationPermission: () -> Unit
) {
    val grantedCount = listOf(
        permissions.isNotificationListenerEnabled,
        permissions.canScheduleExactAlarms,
        permissions.isPostNotificationsGranted
    ).count { it }
    val allGranted = grantedCount == 3

    LiquidGlassCard(
        cornerRadius = 24.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Outlined.Security,
                        contentDescription = null,
                        tint = IosCyan,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "System Access",
                        color = TextPrimaryWhite,
                        fontSize = 16.sp,
                        letterSpacing = (-0.2).sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(
                            if (allGranted) {
                                StatusSuccessGreen.copy(alpha = 0.18f)
                            } else {
                                StatusWarningAmber.copy(alpha = 0.18f)
                            }
                        )
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "$grantedCount/3 Ready",
                        color = if (allGranted) StatusSuccessGreen else StatusWarningAmber,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        style = TextStyle(fontFeatureSettings = "tnum")
                    )
                }
            }

            PermissionItemRow(
                icon = Icons.Outlined.Headphones,
                title = "Notification Access",
                isGranted = permissions.isNotificationListenerEnabled,
                description = if (permissions.isNotificationListenerEnabled) {
                    "Enabled. Active media sessions can be detected and paused."
                } else {
                    "Required so the app can detect active players and send pause commands."
                },
                actionLabel = if (permissions.isNotificationListenerEnabled) "Manage" else "Enable",
                onActionClick = onOpenNotificationAccessSettings
            )

            PermissionItemRow(
                icon = Icons.Outlined.Alarm,
                title = "Exact Alarms",
                isGranted = permissions.canScheduleExactAlarms,
                description = if (permissions.canScheduleExactAlarms) {
                    "Enabled. Fires at the exact deadline even while screen is off."
                } else {
                    "Restricted. Falls back to inexact alarms under battery saver."
                },
                actionLabel = if (permissions.canScheduleExactAlarms) null else "Allow",
                onActionClick = onOpenExactAlarmSettings
            )

            PermissionItemRow(
                icon = Icons.Outlined.NotificationsActive,
                title = "Timer Notifications",
                isGranted = permissions.isPostNotificationsGranted,
                description = if (permissions.isPostNotificationsGranted) {
                    "Enabled. Live countdown notification with +5m & Cancel."
                } else {
                    "Disabled. Background pausing still works without notification UI."
                },
                actionLabel = if (permissions.isPostNotificationsGranted) null else "Allow",
                onActionClick = onRequestPostNotificationPermission
            )
        }
    }
}

@Composable
private fun PermissionItemRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    isGranted: Boolean,
    description: String,
    actionLabel: String?,
    onActionClick: () -> Unit
) {
    LiquidGlassCard(
        cornerRadius = 18.dp,
        isNested = true,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(13.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (isGranted) StatusSuccessGreen else StatusWarningAmber,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = title,
                        color = TextPrimaryWhite,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Text(
                    text = if (isGranted) "Active" else "Needed",
                    color = if (isGranted) StatusSuccessGreen else StatusWarningAmber,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Spacer(modifier = Modifier.height(5.dp))

            Text(
                text = description,
                color = TextSecondaryGrey,
                fontSize = 12.sp,
                lineHeight = 17.sp
            )

            if (actionLabel != null) {
                Spacer(modifier = Modifier.height(6.dp))
                TextButton(
                    onClick = onActionClick,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                    modifier = Modifier.align(Alignment.End)
                ) {
                    Text(
                        text = actionLabel,
                        color = IosCyan,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@Composable
private fun BannerFeedbackCard(
    message: String,
    isError: Boolean,
    onDismiss: () -> Unit
) {
    val accent = if (isError) StatusErrorRed else IosCyan
    LiquidGlassCard(
        cornerRadius = 18.dp,
        borderHighlightColor = accent,
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 14.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp)
        ) {
            Icon(
                imageVector = if (isError) Icons.Outlined.ErrorOutline else Icons.Outlined.CheckCircle,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = message,
                color = TextPrimaryWhite,
                fontSize = 13.sp,
                lineHeight = 18.sp,
                modifier = Modifier.weight(1f)
            )
            IconButton(
                onClick = onDismiss,
                modifier = Modifier.size(28.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Close,
                    contentDescription = "Dismiss message",
                    tint = TextSecondaryGrey,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}
