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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import com.universalsleeptimer.ui.theme.AuroraIndigo
import com.universalsleeptimer.ui.theme.GlassBorderMid
import com.universalsleeptimer.ui.theme.GlassBorderTop
import com.universalsleeptimer.ui.theme.IosCyan
import com.universalsleeptimer.ui.theme.SheetGlassSurface
import com.universalsleeptimer.ui.theme.StatusErrorRed
import com.universalsleeptimer.ui.theme.TextPrimaryWhite
import com.universalsleeptimer.ui.theme.TextSecondaryGrey
import java.util.Locale

/**
 * iOS Liquid Glass Custom Time dialog allowing the user to select hours and minutes
 * and rejecting invalid durations (e.g. 0h 0m).
 */
@Composable
fun CustomTimeDialog(
    onConfirm: (hours: Int, minutes: Int) -> Unit,
    onDismiss: () -> Unit
) {
    var hours by remember { mutableIntStateOf(0) }
    var minutes by remember { mutableIntStateOf(20) }
    var validationError by remember { mutableStateOf<String?>(null) }

    val validDurationMillis = TimerCalculator.validateCustomDuration(hours, minutes)
    val isValid = validDurationMillis != null

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SheetGlassSurface,
        titleContentColor = TextPrimaryWhite,
        textContentColor = TextSecondaryGrey,
        shape = RoundedCornerShape(28.dp),
        modifier = Modifier.border(
            width = 1.dp,
            brush = Brush.verticalGradient(listOf(GlassBorderTop, GlassBorderMid)),
            shape = RoundedCornerShape(28.dp)
        ),
        title = {
            Text(
                text = "Custom Sleep Timer",
                fontWeight = FontWeight.Bold,
                fontSize = 20.sp,
                letterSpacing = (-0.3).sp
            )
        },
        text = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Select hours and minutes for your sleep countdown.",
                    color = TextSecondaryGrey,
                    fontSize = 13.sp,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(18.dp))

                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    NumberStepperCard(
                        label = "Hours",
                        value = hours,
                        onDecrement = {
                            hours = if (hours > 0) hours - 1 else 23
                            validationError = null
                        },
                        onIncrement = {
                            hours = if (hours < 23) hours + 1 else 0
                            validationError = null
                        },
                        modifier = Modifier.weight(1f)
                    )

                    NumberStepperCard(
                        label = "Minutes",
                        value = minutes,
                        onDecrement = {
                            minutes = if (minutes >= 5) minutes - 5 else if (minutes > 0) 0 else 55
                            validationError = null
                        },
                        onIncrement = {
                            minutes = if (minutes < 59) minutes + 1 else 0
                            validationError = null
                        },
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    listOf(1, 20, 40, 50).forEach { quickMin ->
                        val selected = hours == 0 && minutes == quickMin
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .clip(CircleShape)
                                .background(
                                    if (selected) IosCyan.copy(alpha = 0.22f) else Color(0x16FFFFFF)
                                )
                                .border(
                                    1.dp,
                                    if (selected) IosCyan.copy(alpha = 0.70f) else GlassBorderMid,
                                    CircleShape
                                )
                                .clickable(role = Role.Button) {
                                    hours = 0
                                    minutes = quickMin
                                    validationError = null
                                }
                                .padding(vertical = 8.dp)
                        ) {
                            Text(
                                text = "${quickMin}m",
                                color = if (selected) IosCyan else TextSecondaryGrey,
                                fontSize = 12.sp,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                if (!isValid || validationError != null) {
                    Text(
                        text = validationError
                            ?: "Duration must be at least 1 minute and at most 24 hours.",
                        color = StatusErrorRed,
                        fontSize = 12.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    val totalMins = hours * 60 + minutes
                    Text(
                        text = "Timer will run for $totalMins minute${if (totalMins == 1) "" else "s"}",
                        color = IosCyan,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .clip(CircleShape)
                    .background(Brush.horizontalGradient(listOf(AuroraIndigo, IosCyan)))
                    .clickable(role = Role.Button) {
                        val checked = TimerCalculator.validateCustomDuration(hours, minutes)
                        if (checked == null) {
                            validationError = "Please select a duration greater than 0 minutes."
                        } else {
                            onConfirm(hours, minutes)
                        }
                    }
                    .padding(horizontal = 20.dp, vertical = 10.dp)
            ) {
                Text(
                    text = "Start Timer",
                    color = Color.White,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = "Cancel",
                    color = TextSecondaryGrey
                )
            }
        }
    )
}

@Composable
private fun NumberStepperCard(
    label: String,
    value: Int,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
    modifier: Modifier = Modifier
) {
    LiquidGlassCard(
        cornerRadius = 20.dp,
        isNested = true,
        modifier = modifier
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp, horizontal = 8.dp)
        ) {
            Text(
                text = label,
                color = TextSecondaryGrey,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = String.format(Locale.US, "%02d", value),
                color = TextPrimaryWhite,
                fontSize = 30.sp,
                fontWeight = FontWeight.Light,
                style = TextStyle(fontFeatureSettings = "tnum")
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onDecrement,
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(Color(0x1EFFFFFF))
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Remove,
                        contentDescription = "Decrease $label",
                        tint = TextPrimaryWhite,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                IconButton(
                    onClick = onIncrement,
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(IosCyan.copy(alpha = 0.20f))
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Add,
                        contentDescription = "Increase $label",
                        tint = IosCyan,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}
