package com.universalsleeptimer.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.universalsleeptimer.domain.logic.TimerCalculator
import com.universalsleeptimer.domain.model.DetectedMediaSession
import com.universalsleeptimer.domain.model.TimerPreset
import com.universalsleeptimer.ui.theme.AuroraIndigo
import com.universalsleeptimer.ui.theme.GlassBorderMid
import com.universalsleeptimer.ui.theme.IosCyan
import com.universalsleeptimer.ui.theme.SheetGlassSurface
import com.universalsleeptimer.ui.theme.SheetHandleColor
import com.universalsleeptimer.ui.theme.StatusErrorRed
import com.universalsleeptimer.ui.theme.TextMutedGrey
import com.universalsleeptimer.ui.theme.TextPrimaryWhite
import com.universalsleeptimer.ui.theme.TextSecondaryGrey

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimerBottomSheet(
    isTimerRunning: Boolean,
    formattedCountdown: String,
    targetPlayerName: String,
    selectedSession: DetectedMediaSession?,
    endOfTrackRemainingMillis: Long?,
    onPresetSelected: (TimerPreset) -> Unit,
    onAddFiveMinutes: () -> Unit,
    onCancelTimer: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = SheetGlassSurface,
        contentColor = TextPrimaryWhite,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 12.dp, bottom = 6.dp)
                    .width(38.dp)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(SheetHandleColor)
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 22.dp)
        ) {
            Text(
                text = "Sleep Timer",
                color = TextPrimaryWhite,
                fontSize = 21.sp,
                letterSpacing = (-0.4).sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 6.dp)
            )

            val playerContextLabel = when {
                selectedSession != null -> "Target: ${selectedSession.appName} (${selectedSession.playbackStatusLabel})"
                targetPlayerName.isNotBlank() && isTimerRunning -> "Active target: $targetPlayerName"
                else -> "Play a supported music app to control playback"
            }

            Text(
                text = playerContextLabel,
                color = TextSecondaryGrey,
                fontSize = 13.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .padding(bottom = 14.dp)
            )

            if (isTimerRunning) {
                LiquidGlassCard(
                    cornerRadius = 20.dp,
                    borderHighlightColor = IosCyan,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp)
                        .padding(bottom = 14.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column {
                                Text(
                                    text = "ACTIVE COUNTDOWN",
                                    color = IosCyan,
                                    fontSize = 11.sp,
                                    letterSpacing = 0.6.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = formattedCountdown,
                                    color = TextPrimaryWhite,
                                    fontSize = 28.sp,
                                    fontWeight = FontWeight.Light,
                                    style = TextStyle(fontFeatureSettings = "tnum")
                                )
                            }
                            if (targetPlayerName.isNotBlank()) {
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(IosCyan.copy(alpha = 0.16f))
                                        .padding(horizontal = 12.dp, vertical = 5.dp)
                                ) {
                                    Text(
                                        text = targetPlayerName,
                                        color = IosCyan,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp)
                                    .clip(CircleShape)
                                    .background(
                                        Brush.horizontalGradient(listOf(AuroraIndigo, IosCyan))
                                    )
                                    .clickable(role = Role.Button, onClick = onAddFiveMinutes)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Outlined.Add,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(17.dp)
                                    )
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text(
                                        text = "Add +5 Mins",
                                        color = Color.White,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }

                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp)
                                    .clip(CircleShape)
                                    .background(StatusErrorRed.copy(alpha = 0.16f))
                                    .border(1.dp, StatusErrorRed.copy(alpha = 0.45f), CircleShape)
                                    .clickable(role = Role.Button, onClick = onCancelTimer)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Outlined.Close,
                                        contentDescription = null,
                                        tint = StatusErrorRed,
                                        modifier = Modifier.size(17.dp)
                                    )
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text(
                                        text = "Cancel",
                                        color = StatusErrorRed,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // iOS Grouped Inset Glass Preset List
            LiquidGlassCard(
                cornerRadius = 22.dp,
                isNested = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp)
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    TimerPreset.entries.forEachIndexed { index, preset ->
                        val isEndOfTrack = preset == TimerPreset.END_OF_TRACK
                        val isCustom = preset == TimerPreset.CUSTOM_TIME
                        val endOfTrackAvailable = endOfTrackRemainingMillis != null && endOfTrackRemainingMillis > 0L

                        val supportingText = when {
                            isEndOfTrack && endOfTrackAvailable -> {
                                "Remaining: ${TimerCalculator.formatCountdown(endOfTrackRemainingMillis ?: 0L)}"
                            }
                            isEndOfTrack && !endOfTrackAvailable -> {
                                "Requires active track with duration metadata"
                            }
                            isCustom -> {
                                "Choose custom hours and minutes"
                            }
                            else -> null
                        }

                        val isEnabled = !isEndOfTrack || endOfTrackAvailable

                        PresetOptionRow(
                            label = preset.label,
                            supportingText = supportingText,
                            isEnabled = isEnabled,
                            isSpecialRow = isEndOfTrack || isCustom,
                            onClick = { onPresetSelected(preset) }
                        )

                        if (index < TimerPreset.entries.lastIndex) {
                            HorizontalDivider(
                                color = GlassBorderMid.copy(alpha = 0.45f),
                                thickness = 0.65.dp,
                                modifier = Modifier.padding(start = 18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PresetOptionRow(
    label: String,
    supportingText: String?,
    isEnabled: Boolean,
    isSpecialRow: Boolean,
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(
                role = Role.Button,
                onClick = onClick
            )
            .padding(horizontal = 18.dp, vertical = 14.dp)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                color = if (isEnabled) TextPrimaryWhite else TextMutedGrey,
                fontSize = 16.sp,
                fontWeight = if (isSpecialRow) FontWeight.SemiBold else FontWeight.Medium
            )
            if (supportingText != null) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = supportingText,
                    color = if (isEnabled) TextSecondaryGrey else TextMutedGrey,
                    fontSize = 12.sp
                )
            }
        }

        if (isSpecialRow) {
            Icon(
                imageVector = if (label == "End of track") {
                    Icons.Outlined.MusicNote
                } else {
                    Icons.Outlined.Schedule
                },
                contentDescription = null,
                tint = if (isEnabled) IosCyan else TextMutedGrey,
                modifier = Modifier.size(20.dp)
            )
        } else {
            Icon(
                imageVector = Icons.Outlined.ChevronRight,
                contentDescription = null,
                tint = TextMutedGrey,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}
