package com.universalsleeptimer.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBackIos
import androidx.compose.material.icons.automirrored.outlined.VolumeDown
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.Vibration
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.universalsleeptimer.domain.model.AppSettings
import com.universalsleeptimer.domain.model.SupportedMediaPlayer
import com.universalsleeptimer.ui.components.IosGlassSwitch
import com.universalsleeptimer.ui.components.LiquidGlassBackground
import com.universalsleeptimer.ui.components.LiquidGlassCard
import com.universalsleeptimer.ui.components.LiquidGlassCircleButton
import com.universalsleeptimer.ui.theme.GlassBorderMid
import com.universalsleeptimer.ui.theme.IosCyan
import com.universalsleeptimer.ui.theme.IosPurple
import com.universalsleeptimer.ui.theme.StatusSuccessGreen
import com.universalsleeptimer.ui.theme.StatusWarningAmber
import com.universalsleeptimer.ui.theme.TextMutedGrey
import com.universalsleeptimer.ui.theme.TextPrimaryWhite
import com.universalsleeptimer.ui.theme.TextSecondaryGrey

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    settings: AppSettings,
    isVolumeFixed: Boolean,
    isDndPolicyAccessGranted: Boolean,
    installedPlayers: List<SupportedMediaPlayer>,
    onVolumeFadeToggled: (Boolean) -> Unit,
    onFadeDurationSelected: (Int) -> Unit,
    onAllowOtherMediaAppsToggled: (Boolean) -> Unit,
    onDndOnExpireToggled: (Boolean) -> Unit,
    onOpenDndPolicySettings: () -> Unit,
    onShakeToExtendToggled: (Boolean) -> Unit,
    onQuickTileDurationSelected: (Int) -> Unit,
    onBack: () -> Unit
) {
    LiquidGlassBackground(isTimerActive = false) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            // iOS Navigation Bar
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp)
            ) {
                LiquidGlassCircleButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.ArrowBackIos,
                        contentDescription = "Back",
                        tint = TextPrimaryWhite,
                        modifier = Modifier
                            .size(18.dp)
                            .padding(start = 4.dp)
                    )
                }
                Spacer(modifier = Modifier.width(14.dp))
                Column {
                    Text(
                        text = "Settings",
                        color = TextPrimaryWhite,
                        fontSize = 26.sp,
                        lineHeight = 30.sp,
                        letterSpacing = (-0.6).sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Audio fade, smart actions & players",
                        color = TextSecondaryGrey,
                        fontSize = 12.sp
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 8.dp)
            ) {
                IosSectionLabel("AUDIO & FADE")

                LiquidGlassCard(
                    cornerRadius = 24.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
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
                                    imageVector = Icons.AutoMirrored.Outlined.VolumeDown,
                                    contentDescription = null,
                                    tint = IosCyan,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = "Volume Fade-Out",
                                        color = TextPrimaryWhite,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = "Gently lowers media volume before pausing",
                                        color = TextSecondaryGrey,
                                        fontSize = 12.sp,
                                        lineHeight = 16.sp
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.width(12.dp))

                            IosGlassSwitch(
                                checked = settings.volumeFadeEnabled && !isVolumeFixed,
                                onCheckedChange = onVolumeFadeToggled,
                                enabled = !isVolumeFixed
                            )
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        if (isVolumeFixed) {
                            Text(
                                text = "Unavailable on this device: Android reports a fixed volume stream, so reliable restoration cannot be guaranteed.",
                                color = StatusWarningAmber,
                                fontSize = 12.sp,
                                lineHeight = 17.sp
                            )
                        } else {
                            Text(
                                text = "Fade duration",
                                color = TextSecondaryGrey,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                AppSettings.AVAILABLE_FADE_DURATIONS_SECONDS.forEach { seconds ->
                                    val isSelected = settings.volumeFadeDurationSeconds == seconds
                                    GlassDurationPill(
                                        label = if (seconds == 10) "10s (Default)" else "${seconds}s",
                                        selected = isSelected,
                                        enabled = settings.volumeFadeEnabled,
                                        onClick = { onFadeDurationSelected(seconds) }
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "Your starting volume is restored after pausing unless you adjust the volume buttons manually during fade-out.",
                                color = TextMutedGrey,
                                fontSize = 11.sp,
                                lineHeight = 16.sp
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))
                IosSectionLabel("SMART SLEEP AUTOMATIONS")

                LiquidGlassCard(
                    cornerRadius = 24.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        // Do Not Disturb on Completion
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
                                    imageVector = Icons.Outlined.Bedtime,
                                    contentDescription = null,
                                    tint = IosPurple,
                                    modifier = Modifier.size(21.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = "Do Not Disturb on Finish",
                                        color = TextPrimaryWhite,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = "Enables Priority DND (keeps morning alarms active) when timer ends",
                                        color = TextSecondaryGrey,
                                        fontSize = 12.sp,
                                        lineHeight = 16.sp
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.width(12.dp))

                            IosGlassSwitch(
                                checked = settings.enableDndOnExpire && isDndPolicyAccessGranted,
                                onCheckedChange = { wantEnable ->
                                    if (wantEnable && !isDndPolicyAccessGranted) {
                                        onOpenDndPolicySettings()
                                    } else {
                                        onDndOnExpireToggled(wantEnable)
                                    }
                                }
                            )
                        }

                        if (!isDndPolicyAccessGranted) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "Requires Do Not Disturb Access permission",
                                    color = StatusWarningAmber,
                                    fontSize = 11.sp,
                                    modifier = Modifier.weight(1f)
                                )
                                TextButton(
                                    onClick = onOpenDndPolicySettings,
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                    colors = ButtonDefaults.textButtonColors(contentColor = IosCyan)
                                ) {
                                    Text(
                                        text = "Allow",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }

                        HorizontalDivider(
                            color = GlassBorderMid.copy(alpha = 0.5f),
                            thickness = 0.75.dp,
                            modifier = Modifier.padding(vertical = 14.dp)
                        )

                        // Shake to Extend (+5m)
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
                                    imageVector = Icons.Outlined.Vibration,
                                    contentDescription = null,
                                    tint = IosCyan,
                                    modifier = Modifier.size(21.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = "Shake to Add +5 Mins",
                                        color = TextPrimaryWhite,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = "Gently shake your phone while the timer screen is open to extend by 5m",
                                        color = TextSecondaryGrey,
                                        fontSize = 12.sp,
                                        lineHeight = 16.sp
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.width(12.dp))

                            IosGlassSwitch(
                                checked = settings.shakeToExtendEnabled,
                                onCheckedChange = onShakeToExtendToggled
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))
                IosSectionLabel("CONTROL CENTER / QUICK TILE")

                LiquidGlassCard(
                    cornerRadius = 24.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Outlined.GridView,
                                contentDescription = null,
                                tint = IosCyan,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Quick Settings Tile Duration",
                                color = TextPrimaryWhite,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Add the \"Sleep Timer\" tile to your Android Quick Settings shade for 1-tap start & cancel.",
                            color = TextSecondaryGrey,
                            fontSize = 12.sp,
                            lineHeight = 16.sp
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            AppSettings.AVAILABLE_QUICK_TILE_DURATIONS_MINUTES.forEach { mins ->
                                GlassDurationPill(
                                    label = "${mins}m",
                                    selected = settings.quickTileDurationMinutes == mins,
                                    enabled = true,
                                    onClick = { onQuickTileDurationSelected(mins) }
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))
                IosSectionLabel("SUPPORTED MUSIC PLAYERS")

                LiquidGlassCard(
                    cornerRadius = 24.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Outlined.LibraryMusic,
                                contentDescription = null,
                                tint = IosCyan,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Registered Players",
                                color = TextPrimaryWhite,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        SupportedMediaPlayer.entries.forEach { player ->
                            val isInstalled = installedPlayers.contains(player)
                            LiquidGlassCard(
                                cornerRadius = 16.dp,
                                isNested = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 11.dp)
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = player.displayName,
                                            color = TextPrimaryWhite,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = player.packageName,
                                            color = TextMutedGrey,
                                            fontSize = 11.sp
                                        )
                                    }

                                    Box(
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(
                                                if (isInstalled) {
                                                    StatusSuccessGreen.copy(alpha = 0.18f)
                                                } else {
                                                    Color(0x18FFFFFF)
                                                }
                                            )
                                            .padding(horizontal = 10.dp, vertical = 4.dp)
                                    ) {
                                        Text(
                                            text = if (isInstalled) "Installed" else "Not Installed",
                                            color = if (isInstalled) StatusSuccessGreen else TextSecondaryGrey,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }
                        }

                        HorizontalDivider(
                            color = GlassBorderMid.copy(alpha = 0.5f),
                            thickness = 0.75.dp,
                            modifier = Modifier.padding(vertical = 12.dp)
                        )

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "All Compatible Media Apps",
                                    color = TextPrimaryWhite,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "Allow any Android MediaSession app (podcasts, browsers, audiobooks)",
                                    color = TextSecondaryGrey,
                                    fontSize = 12.sp,
                                    lineHeight = 16.sp
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            IosGlassSwitch(
                                checked = settings.allowOtherMediaApps,
                                onCheckedChange = onAllowOtherMediaAppsToggled
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))
                IosSectionLabel("SYSTEM & RELIABILITY")

                LiquidGlassCard(
                    cornerRadius = 24.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Outlined.Info,
                                contentDescription = null,
                                tint = IosCyan,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Background Guarantees",
                                color = TextPrimaryWhite,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Text(
                            text = "• AlarmManager Scheduling: Timers persist in DataStore and fire reliably when your screen is locked.\n" +
                                "• Reboot Recovery: Pending future timers automatically reschedule after device restart.\n" +
                                "• Force-Stop Note: Swiping away from Recent Apps works normally, while Force Stop in System Settings halts alarms until reopened.",
                            color = TextSecondaryGrey,
                            fontSize = 12.sp,
                            lineHeight = 18.sp
                        )
                    }
                }

                Spacer(modifier = Modifier.height(32.dp))
            }
        }
    }
}

@Composable
private fun IosSectionLabel(title: String) {
    Text(
        text = title,
        color = TextMutedGrey,
        fontSize = 11.sp,
        letterSpacing = 0.8.sp,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(start = 6.dp, bottom = 8.dp)
    )
}

@Composable
private fun GlassDurationPill(
    label: String,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(CircleShape)
            .background(
                when {
                    !enabled -> Color(0x0EFFFFFF)
                    selected -> IosCyan.copy(alpha = 0.24f)
                    else -> Color(0x18FFFFFF)
                }
            )
            .border(
                width = 1.dp,
                color = when {
                    !enabled -> GlassBorderMid.copy(alpha = 0.3f)
                    selected -> IosCyan.copy(alpha = 0.70f)
                    else -> GlassBorderMid
                },
                shape = CircleShape
            )
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 13.dp, vertical = 7.dp)
    ) {
        Text(
            text = label,
            color = when {
                !enabled -> TextMutedGrey
                selected -> IosCyan
                else -> TextSecondaryGrey
            },
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            style = TextStyle(fontFeatureSettings = "tnum")
        )
    }
}
