package com.universalsleeptimer.ui.theme

import android.app.Activity
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

private val LiquidGlassDarkScheme = darkColorScheme(
    primary = IosCyan,
    onPrimary = MidnightBackgroundTop,
    primaryContainer = IosAccentDim,
    onPrimaryContainer = TextPrimaryWhite,
    secondary = IosIndigo,
    onSecondary = TextPrimaryWhite,
    tertiary = IosPurple,
    background = MidnightBackgroundTop,
    onBackground = TextPrimaryWhite,
    surface = SheetGlassSurface,
    onSurface = TextPrimaryWhite,
    surfaceVariant = Color(0xFF1B2142),
    onSurfaceVariant = TextSecondaryGrey,
    error = StatusErrorRed,
    onError = TextPrimaryWhite
)

@Composable
fun UniversalMusicSleepTimerTheme(
    content: @Composable () -> Unit
) {
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            window.statusBarColor = Color.Transparent.toArgb()
            window.navigationBarColor = Color.Transparent.toArgb()
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = false
            controller.isAppearanceLightNavigationBars = false
        }
    }

    MaterialTheme(
        colorScheme = LiquidGlassDarkScheme,
        content = content
    )
}
