package com.universalsleeptimer.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.universalsleeptimer.ui.theme.AuroraCyan
import com.universalsleeptimer.ui.theme.AuroraIndigo
import com.universalsleeptimer.ui.theme.AuroraViolet
import com.universalsleeptimer.ui.theme.GlassBorderBottom
import com.universalsleeptimer.ui.theme.GlassBorderMid
import com.universalsleeptimer.ui.theme.GlassBorderTop
import com.universalsleeptimer.ui.theme.GlassFillBottom
import com.universalsleeptimer.ui.theme.GlassFillTop
import com.universalsleeptimer.ui.theme.GlassNestedFill
import com.universalsleeptimer.ui.theme.MidnightBackgroundBottom
import com.universalsleeptimer.ui.theme.MidnightBackgroundMid
import com.universalsleeptimer.ui.theme.MidnightBackgroundTop
import com.universalsleeptimer.ui.theme.StatusSuccessGreen

internal val IosEaseOut = androidx.compose.animation.core.CubicBezierEasing(0.22f, 1f, 0.36f, 1f)

@Composable
internal fun Modifier.iosPressScale(
    interactionSource: InteractionSource,
    pressedScale: Float = 0.96f
): Modifier {
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) pressedScale else 1f,
        animationSpec = if (isPressed) {
            tween(durationMillis = 100, easing = IosEaseOut)
        } else {
            spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = Spring.StiffnessMedium
            )
        },
        label = "ios_press_scale"
    )
    return this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

/**
 * Full-bleed iOS-inspired midnight aurora backdrop with layered radial glow orbs
 * so translucent Liquid Glass cards have rich depth and luminance behind them.
 */
@Composable
fun LiquidGlassBackground(
    isTimerActive: Boolean = false,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val glowBoost by animateFloatAsState(
        targetValue = if (isTimerActive) 1.35f else 1.0f,
        animationSpec = tween(durationMillis = 500, easing = IosEaseOut),
        label = "aurora_glow_boost"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        MidnightBackgroundTop,
                        MidnightBackgroundMid,
                        MidnightBackgroundBottom
                    )
                )
            )
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // Top-left electric indigo nebula
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        AuroraIndigo.copy(alpha = (0.34f * glowBoost).coerceAtMost(0.48f)),
                        AuroraIndigo.copy(alpha = 0.08f),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.14f, h * 0.12f),
                    radius = w * 0.78f
                ),
                center = Offset(w * 0.14f, h * 0.12f),
                radius = w * 0.78f
            )

            // Center-right violet aurora behind hero dial
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        AuroraViolet.copy(alpha = (0.24f * glowBoost).coerceAtMost(0.36f)),
                        AuroraViolet.copy(alpha = 0.06f),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.88f, h * 0.28f),
                    radius = w * 0.72f
                ),
                center = Offset(w * 0.88f, h * 0.28f),
                radius = w * 0.72f
            )

            // Bottom-left luminous cyan aura
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        AuroraCyan.copy(alpha = (0.18f * glowBoost).coerceAtMost(0.28f)),
                        AuroraCyan.copy(alpha = 0.04f),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.22f, h * 0.82f),
                    radius = w * 0.68f
                ),
                center = Offset(w * 0.22f, h * 0.82f),
                radius = w * 0.68f
            )
        }

        content()
    }
}

/**
 * Translucent iOS Liquid Glass card with multi-stop frosted gradient fill
 * and a specular top-lit border highlight.
 */
@Composable
fun LiquidGlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 26.dp,
    borderHighlightColor: Color? = null,
    isNested: Boolean = false,
    content: @Composable BoxScope.() -> Unit
) {
    val shape: Shape = RoundedCornerShape(cornerRadius)
    val fillBrush = if (isNested) {
        Brush.verticalGradient(
            colors = listOf(
                GlassNestedFill,
                Color(0x0AFFFFFF)
            )
        )
    } else {
        Brush.verticalGradient(
            colors = listOf(
                GlassFillTop,
                Color(0x14FFFFFF),
                GlassFillBottom
            )
        )
    }

    val borderBrush = if (borderHighlightColor != null) {
        Brush.verticalGradient(
            colors = listOf(
                borderHighlightColor.copy(alpha = 0.65f),
                borderHighlightColor.copy(alpha = 0.20f)
            )
        )
    } else {
        Brush.verticalGradient(
            colors = listOf(
                GlassBorderTop,
                GlassBorderMid,
                GlassBorderBottom
            )
        )
    }

    Box(
        modifier = modifier
            .clip(shape)
            .background(brush = fillBrush, shape = shape)
            .border(width = 1.dp, brush = borderBrush, shape = shape),
        content = content
    )
}

@Composable
fun LiquidGlassCircleButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 42.dp,
    isHighlighted: Boolean = false,
    highlightColor: Color = AuroraCyan,
    content: @Composable BoxScope.() -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val fillBrush = if (isHighlighted) {
        Brush.verticalGradient(
            colors = listOf(
                highlightColor.copy(alpha = 0.32f),
                highlightColor.copy(alpha = 0.14f)
            )
        )
    } else {
        Brush.verticalGradient(
            colors = listOf(
                Color(0x28FFFFFF),
                Color(0x10FFFFFF)
            )
        )
    }
    val borderBrush = if (isHighlighted) {
        Brush.verticalGradient(
            colors = listOf(
                highlightColor.copy(alpha = 0.85f),
                highlightColor.copy(alpha = 0.30f)
            )
        )
    } else {
        Brush.verticalGradient(
            colors = listOf(
                GlassBorderTop,
                GlassBorderBottom
            )
        )
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .iosPressScale(interactionSource, pressedScale = 0.92f)
            .size(size)
            .clip(CircleShape)
            .background(brush = fillBrush, shape = CircleShape)
            .border(width = 1.dp, brush = borderBrush, shape = CircleShape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick
            ),
        content = content
    )
}

/**
 * Authentic iPhone-style spring-animated pill toggle switch.
 */
@Composable
fun IosGlassSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    enabled: Boolean = true,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val trackColor by animateColorAsState(
        targetValue = when {
            !enabled -> Color(0x1AFFFFFF)
            checked -> StatusSuccessGreen
            else -> Color(0x2EFFFFFF)
        },
        animationSpec = tween(durationMillis = 200, easing = IosEaseOut),
        label = "ios_switch_track"
    )
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 21.dp else 0.dp,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "ios_switch_thumb"
    )

    Box(
        contentAlignment = Alignment.CenterStart,
        modifier = modifier
            .iosPressScale(interactionSource, pressedScale = 0.95f)
            .width(51.dp)
            .height(31.dp)
            .clip(CircleShape)
            .background(trackColor)
            .border(
                width = 0.75.dp,
                color = if (checked) StatusSuccessGreen.copy(alpha = 0.8f) else GlassBorderTop.copy(alpha = 0.55f),
                shape = CircleShape
            )
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = null,
                role = Role.Switch,
                onClick = { onCheckedChange(!checked) }
            )
            .padding(horizontal = 3.dp)
    ) {
        Box(
            modifier = Modifier
                .offset(x = thumbOffset)
                .size(25.dp)
                .shadow(elevation = 4.dp, shape = CircleShape)
                .clip(CircleShape)
                .background(if (enabled) Color.White else Color(0xAAFFFFFF))
        )
    }
}
